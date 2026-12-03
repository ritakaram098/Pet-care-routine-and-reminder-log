package com.example.petcare.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Base64
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.petcare.worker.CareReminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.util.concurrent.Callable

internal interface FamilyStore {
    fun load(): Pair<String, String>?
    fun write(body: String, previous: String?)
}

internal class WebDavStore(url: String, private val user: String, private val password: String) : FamilyStore {
    private val endpoint = URL(url.trim()).also {
        require(it.protocol == "https" && it.userInfo == null && it.ref == null) { "Enter an HTTPS WebDAV file URL without embedded credentials." }
    }
    private fun open(method: String): HttpsURLConnection {
        return (endpoint.openConnection() as HttpsURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = 10000
            readTimeout = 20000
            useCaches = false
            if (user.isNotBlank()) setRequestProperty("Authorization", "Basic " +
                Base64.encodeToString("$user:$password".toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
        }
    }
    override fun load(): Pair<String, String>? {
        val connection = open("GET")
        try {
            if (connection.responseCode == 404) return null
            check(connection.responseCode == 200) { "Cloud read failed (HTTP ${connection.responseCode}). Check the file URL and access." }
            val tag = connection.getHeaderField("ETag")
            require(tag != null && tag.startsWith("\"")) { "Choose a WebDAV server with strong ETag support." }
            val body = connection.inputStream.bufferedReader().use { reader ->
                val out = StringBuilder()
                val buffer = CharArray(8192)
                while (true) {
                    val read = reader.read(buffer)
                    if (read < 0) break
                    require(out.length + read <= 8000000) { "Backup exceeds 8 MB." }
                    out.append(buffer, 0, read)
                }
                out.toString()
            }
            return tag to body
        } finally { connection.disconnect() }
    }
    override fun write(body: String, previous: String?) {
        require(body.length <= 8000000) { "Backup exceeds 8 MB." }
        val connection = open("PUT")
        try {
            connection.doOutput = true
            if (previous == null) connection.setRequestProperty("If-None-Match", "*")
            else connection.setRequestProperty("If-Match", previous)
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            check(connection.responseCode in 200..299) { "Cloud save failed (HTTP ${connection.responseCode}). Sync again if another member edited the file." }
        } finally { connection.disconnect() }
    }
}

internal object FamilySync {
    private val mutex = Mutex()
    private val tables = listOf("pets", "care_tasks", "care_history", "weight_records", "vaccinations", "health_records")
    private fun rows(doc: JSONObject, table: String): Map<Long, JSONObject> {
        val items = doc.getJSONArray(table)
        val result = linkedMapOf<Long, JSONObject>()
        for (i in 0 until items.length()) {
            val row = items.getJSONObject(i)
            val id = row.getLong("id")
            require(id > 0 && result.put(id, row) == null) { "Invalid or duplicate record ID in $table." }
        }
        return result
    }
    private fun empty() = JSONObject().apply { put("format", 1); tables.forEach { put(it, JSONArray()) } }
    private fun export(db: SupportSQLiteDatabase): JSONObject {
        val out = empty()
        for (table in tables) db.query("SELECT * FROM $table ORDER BY id").use { cursor ->
            while (cursor.moveToNext()) {
                val row = JSONObject()
                for ((i, key) in cursor.columnNames.withIndex()) {
                    val value: Any = when {
                        key == "photoUri" -> ""
                        cursor.isNull(i) -> JSONObject.NULL
                        cursor.getType(i) == Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i)
                        cursor.getType(i) == Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i)
                        else -> cursor.getString(i)
                    }
                    row.put(key, value)
                }
                out.getJSONArray(table).put(row)
            }
        }
        return out
    }
    private fun equal(left: JSONObject?, right: JSONObject?): Boolean {
        if (left == null || right == null) return left == right
        return left.keys().asSequence().toSet() == right.keys().asSequence().toSet() &&
            left.keys().asSequence().all { left.get(it).toString() == right.get(it).toString() && left.isNull(it) == right.isNull(it) }
    }
    private fun merge(base: JSONObject, local: JSONObject, remote: JSONObject): JSONObject {
        require(remote.getInt("format") == 1) { "Unsupported backup format." }
        val out = empty()
        for (table in tables) {
            val a = rows(base, table); val b = rows(local, table); val c = rows(remote, table)
            for (id in (a.keys + b.keys + c.keys).sorted()) {
                val row = when {
                    equal(b[id], c[id]) || equal(c[id], a[id]) -> b[id]
                    equal(b[id], a[id]) -> c[id]
                    else -> error("Two devices changed $table record $id. Save your local copy to a different file before resolving the conflict.")
                }
                if (row != null) out.getJSONArray(table).put(row)
            }
        }
        val pets = rows(out, "pets")
        for (table in tables.drop(1)) require(rows(out, table).values.all { it.getLong("petId") in pets }) {
            "A pet was removed while another device edited its care. Both copies were preserved."
        }
        return out
    }

    suspend fun sync(context: Context, key: String, store: FamilyStore): String = withContext(Dispatchers.IO) {
        mutex.withLock {
            val database = AppDatabase.getDatabase(context)
            val dao = database.careTaskDao()
            val db = database.openHelper.writableDatabase
            val prefs = context.getSharedPreferences("family_sync_v1", Context.MODE_PRIVATE)
            val local = database.runInTransaction(Callable { export(db) })
            val oldTasks = dao.observeAllTasks().first().associateBy { it.id }
            val loaded = store.load()
            val base = prefs.getString(key, null)?.let { JSONObject(it) } ?: empty()
            require(loaded != null || tables.all { base.getJSONArray(it).length() == 0 }) {
                "The shared file disappeared. Choose a new URL to create a separate backup."
            }
            val remote = loaded?.let { JSONObject(it.second) } ?: empty()
            val merged = merge(base, local, remote)
            database.runInTransaction {
                check(export(db).toString() == local.toString()) { "Local records changed during sync. Please try again." }
                for (table in tables) {
                    val before = rows(local, table)
                    val after = rows(merged, table)
                    val columns = db.query("SELECT * FROM $table LIMIT 0").use { it.columnNames.toSet() }
                    for ((id, row) in after) {
                        require(row.keys().asSequence().toSet() == columns) { "Backup schema differs for $table." }
                        if (equal(before[id], row)) continue
                        val values = ContentValues()
                        for (name in columns) {
                            if (name == "photoUri" && id in before) continue
                            when (val value = row.get(name)) {
                                JSONObject.NULL -> values.putNull(name)
                                is String -> values.put(name, if (name == "photoUri") "" else value)
                                is Double -> values.put(name, value)
                                is Number -> values.put(name, value.toLong())
                                else -> error("Invalid field in $table.")
                            }
                        }
                        if (id in before) db.update(table, SQLiteDatabase.CONFLICT_ABORT, values, "id=?", arrayOf(id))
                        else db.insert(table, SQLiteDatabase.CONFLICT_ABORT, values)
                    }
                    for (id in before.keys - after.keys) db.delete(table, "id=?", arrayOf(id))
                }
                if (loaded == null || tables.any { table ->
                    val a = rows(remote, table); val b = rows(merged, table)
                    a.keys != b.keys || b.any { !equal(a[it.key], it.value) }
                }) store.write(merged.toString(), loaded?.first)
            }
            check(prefs.edit().putString(key, merged.toString()).commit()) { "Synced, but the local sync checkpoint could not be saved." }
            database.invalidationTracker.refreshAsync()
            val current = dao.observeAllTasks().first().associateBy { it.id }
            for (id in oldTasks.keys - current.keys) CareReminders.cancel(context, id)
            for ((id, task) in current) if (oldTasks[id] != task) CareReminders.schedule(context, task)
            "Synced ${current.size} care tasks and ${merged.getJSONArray("pets").length()} pets."
        }
    }
}
