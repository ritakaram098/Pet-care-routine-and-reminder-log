package com.example.petcare

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.*
import com.example.petcare.data.*
import com.example.petcare.ui.CareTaskViewModel
import com.example.petcare.worker.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.text.SimpleDateFormat
import java.util.*

@RunWith(AndroidJUnit4::class)
class CareDeliveryTest {
    @Test fun editedDeletedAndBackgroundDelivery() {
        val device = InstrumentationRegistry.getInstrumentation()
        val app = device.targetContext.applicationContext as Application
        val db = AppDatabase.getDatabase(app)
        val dao = db.careTaskDao()
        val petId = runBlocking { db.petDao().insertPet(Pet(name="Reminder fixture", type="Cat", birthDate="")) }
        val notification = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val work = WorkManager.getInstance(app)
        val hadPermission = Build.VERSION.SDK_INT < 33 || app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == 0
        if (!hadPermission) device.uiAutomation.grantRuntimePermission(app.packageName, Manifest.permission.POST_NOTIFICATIONS)
        val fmt = SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.US)
        val later = fmt.format(Date(System.currentTimeMillis()+3600000))
        val model = CareTaskViewModel(app, petId)
        val task = CareTask(petId=petId, title="Delivery fixture", category="Food", frequency="Daily",
            dueDate=later.take(10), dueTime=later.substring(11), reminderDateTime=later)
        val id = runBlocking { dao.insertTask(task) }
        try {
            val saved = task.copy(id=id)
            CareReminders.schedule(app,saved)
            val name = "task_reminder_$id"
            fun active() = work.getWorkInfosForUniqueWork(name).get().filter { !it.state.isFinished }
            fun awaitCheck(check: () -> Boolean) = runBlocking { withTimeout(30000) { while (!check()) delay(100) } }
            awaitCheck { active().isNotEmpty() }
            val first = active().single().id
            val edited = saved.copy(updatedAt=saved.updatedAt+1, title="Edited reminder")
            runBlocking { dao.updateTask(edited) }
            CareReminders.schedule(app, edited)
            awaitCheck { active().singleOrNull()?.id != null && active().single().id != first }
            val previous = work.getWorkInfoById(first).get()
            assertTrue(previous == null || previous.state == WorkInfo.State.CANCELLED)
            val ignored = OneTimeWorkRequestBuilder<ReminderWorker>().setInputData(
                workDataOf("taskId" to id,"version" to saved.updatedAt)).build()
            work.enqueue(ignored).result.get()
            awaitCheck { work.getWorkInfoById(ignored.id).get()?.state?.isFinished == true }
            assertFalse(notification.activeNotifications.any { it.id == id.toInt() })
            ActivityScenario.launch(MainActivity::class.java).close()
            CareReminders.enqueue(app, edited, System.currentTimeMillis()+2500, ExistingWorkPolicy.REPLACE).result.get()
            awaitCheck { notification.activeNotifications.any { it.id == id.toInt() } }
            awaitCheck { active().isNotEmpty() }
            device.runOnMainSync { model.deleteTask(edited) }
            awaitCheck { runBlocking { dao.getTaskById(id) } == null && active().isEmpty() &&
                notification.activeNotifications.none { it.id == id.toInt() } }
        } finally {
            CareReminders.cancel(app,id)
            runBlocking { db.petDao().deletePetAtomic(petId) }
        }
    }
}
