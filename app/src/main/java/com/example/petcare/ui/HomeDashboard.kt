package com.example.petcare.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.petcare.data.AppDatabase
import com.example.petcare.worker.CareReminders
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.*

@Composable
fun NotificationAccess(enabled: Boolean) {
    if (!enabled) return
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var granted by remember { mutableStateOf(CareReminders.allowed(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = CareReminders.allowed(context)
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) granted = CareReminders.allowed(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    if (!granted) {
        Text("Notifications are off on this device.")
        Row {
            if (Build.VERSION.SDK_INT >= 33) TextButton(onClick = {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }) { Text("Allow reminders") }
            TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:${context.packageName}")))
            }) { Text("Open settings") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboard(model: PetViewModel, navigate: (String) -> Unit) {
    val pets by model.pets.collectAsState()
    val context = LocalContext.current
    val dao = remember(context) { AppDatabase.getDatabase(context).careTaskDao() }
    val tasks by remember(dao) { dao.observeAllTasks() }.collectAsState(initial = emptyList())
    val history by remember(dao) { dao.observeHistory() }.collectAsState(initial = emptyList())
    val names = pets.associate { it.id to it.name }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(60000 - now % 60000) } }
    val today = requireNotNull(parseCalendarDay(calendarDateKey(Calendar.getInstance().apply { timeInMillis = now })))
    val scheduled = tasks.filter { t -> parseCalendarDay(t.dueDate)?.let { taskOccursOn(t, it, today) } == true }
    val done = history.filter { it.scheduledDate == calendarDateKey(today) }
    val completedIds = done.map { it.taskId }.toSet() + scheduled.filter { it.isCompleted }.map { it.id }
    val late = tasks.filter { t -> !t.isCompleted && parseCalendarDay(t.dueDate)?.let {
        calendarStatus(t, it, now) == "Overdue" } == true }.sortedBy { it.dueDate }
    val upcoming = tasks.mapNotNull { t -> CareReminders.nextTime(t, now)?.let { t to it } }.sortedBy { it.second }
    var pickPet by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    if (pickPet) AlertDialog(onDismissRequest = { pickPet = false }, title = { Text("Choose a pet") },
        text = { LazyColumn { items(pets.size) { i -> TextButton(onClick = {
            pickPet = false; navigate("add_care_task/${pets[i].id}")
        }) { Text(pets[i].name) } } } }, confirmButton = { TextButton(onClick = { pickPet = false }) { Text("Close") } })
    Scaffold(topBar = { TopAppBar(title = { Text("Home dashboard") }, actions = {
        Box {
            TextButton(onClick = { menu = true }) { Text("Menu") }
            DropdownMenu(menu, { menu = false }) {
                for ((label, route) in listOf("My pets" to "pet_list", "Care history" to "care_history",
                    "Calendar" to "care_calendar", "Statistics" to "care_statistics", "Family & backup" to "family")) {
                    DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; navigate(route) })
                }
            }
        }
    }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row { Button(onClick = { navigate("add_pet") }) { Text("Add pet") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = {
                        when (pets.size) { 0 -> navigate("add_pet"); 1 -> navigate("add_care_task/${pets.first().id}"); else -> pickPet = true }
                    }) { Text("Add task") }
                }
                if (pets.isEmpty()) Text("Add your first pet to schedule care.")
            }
            item { Text("Today", style = MaterialTheme.typography.titleLarge)
                Text("${completedIds.size} completed · ${scheduled.count { it.id !in completedIds }} pending")
                scheduled.forEach { t -> Text("${t.dueTime}  ${t.title} · ${names[t.petId].orEmpty()} · ${calendarStatus(t, today, now)}") }
                done.filter { h -> scheduled.none { it.id == h.taskId } }.forEach { Text("${it.taskTitle} · ${names[it.petId].orEmpty()} · Completed") }
                if (scheduled.isEmpty() && done.isEmpty()) Text("No care scheduled today.")
            }
            item { Text("Overdue tasks", style = MaterialTheme.typography.titleMedium)
                if (late.isEmpty()) Text("No overdue tasks.")
                late.forEach { t -> TextButton(onClick = { navigate("care_tasks/${t.petId}") }) { Text("${t.dueDate} · ${t.title} · ${names[t.petId].orEmpty()}") } }
            }
            item { Text("Upcoming reminders", style = MaterialTheme.typography.titleMedium)
                if (upcoming.isEmpty()) Text("No upcoming reminders.")
                upcoming.take(5).forEach { (t, time) -> Text("${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(time))} · ${t.title} · ${names[t.petId].orEmpty()}") }
                NotificationAccess(tasks.any { it.reminderEnabled && !it.isCompleted })
            }
            item { Text("My pets", style = MaterialTheme.typography.titleMedium) }
            items(pets.size) { i ->
                val pet = pets[i]
                val overdue = late.count { it.petId == pet.id }
                val pending = tasks.filter { it.petId == pet.id && !it.isCompleted }
                Card(onClick = { navigate("pet_details/${pet.id}") }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) { Text(pet.name, style = MaterialTheme.typography.titleMedium)
                        Text(when {
                            overdue > 0 -> "Review $overdue overdue care item(s) for ${pet.name}."
                            pending.isEmpty() -> "Plan ${pet.name}’s next routine."
                            pending.any { it.assignedTo.isBlank() } -> "Assign a family member to help with ${pet.name}’s routine."
                            else -> "Next planned care: ${pending.minBy { it.dueDate }.title}."
                        })
                    }
                }
            }
        }
    }
}
