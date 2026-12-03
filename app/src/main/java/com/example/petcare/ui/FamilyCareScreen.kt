package com.example.petcare.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.petcare.data.FamilySync
import com.example.petcare.data.WebDavStore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyCareScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("family_connection", 0) }
    var url by remember { mutableStateOf(prefs.getString("url", "").orEmpty()) }
    var user by remember { mutableStateOf(prefs.getString("user", "").orEmpty()) }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Scaffold(topBar = { TopAppBar(title = { Text("Family & backup") }, navigationIcon = {
        TextButton(onClick = onBack) { Text("Back") }
    }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Share a care routine", style = MaterialTheme.typography.titleMedium)
            Text("Assign a family member when adding or editing a task. Each member syncs with the same private WebDAV file using their own access.")
            OutlinedTextField(url, { url = it }, enabled = !busy, singleLine = true, label = { Text("HTTPS WebDAV file URL") },
                placeholder = { Text("https://…/family/petcare.json") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(user, { user = it }, enabled = !busy, singleLine = true, label = { Text("Username") })
            OutlinedTextField(password, { password = it }, enabled = !busy, singleLine = true, label = { Text("App password") },
                visualTransformation = PasswordVisualTransformation())
            Text("Sync saves pets, tasks, assignments, history, weights and health records. Photos stay on the device. On an empty device, sync restores the shared records.")
            Button(enabled = !busy && url.isNotBlank(), onClick = {
                busy = true
                scope.launch {
                    try {
                        val endpoint = url.trim()
                        message = FamilySync.sync(context, endpoint, WebDavStore(endpoint, user, password))
                        prefs.edit().putString("url", endpoint).putString("user", user).apply()
                    } catch (e: Exception) { message = e.localizedMessage ?: "Sync failed." }
                    finally { busy = false }
                }
            }) { Text(if (busy) "Syncing…" else "Back up & sync") }
            if (message.isNotBlank()) Text(message)
        }
    }
}
