package com.example.petcare.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.petcare.data.AppDatabase
import com.example.petcare.data.CareTask
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareCalendarScreen(
    petViewModel: PetViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val taskFlow = remember(context) {
        AppDatabase.getDatabase(context).careTaskDao().observeAllTasks()
    }
    val tasks by taskFlow.collectAsState(initial = emptyList())
    val historyFlow = remember(context) { AppDatabase.getDatabase(context).careTaskDao().observeHistory() }
    val history by historyFlow.collectAsState(initial = emptyList())
    val completedByDate = remember(history) {
        history.filter { !it.scheduledDate.isNullOrBlank() }.groupBy { it.scheduledDate }
    }
    val pets by petViewModel.pets.collectAsState()
    val petNames = remember(pets) { pets.associate { it.id to it.name } }

    var selectedDate by rememberSaveable {
        mutableStateOf(calendarDateKey(Calendar.getInstance()))
    }
    val selectedDay = remember(selectedDate) {
        requireNotNull(parseCalendarDay(selectedDate))
    }
    val monthStart = remember(selectedDate) {
        (selectedDay.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }

    val year = monthStart.get(Calendar.YEAR)
    val month = monthStart.get(Calendar.MONTH)
    val daysInMonth = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH)

    // Monday is column 0 and Sunday is column 6.
    val firstColumn = (monthStart.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val weekCount = (firstColumn + daysInMonth + 6) / 7

    val tasksByDate = remember(tasks, year, month) {
        val starts = tasks.mapNotNull { task ->
            parseCalendarDay(task.dueDate)?.let { start -> task to start }
        }

        (1..daysInMonth).associate { number ->
            val day = (monthStart.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, number)
            }
            calendarDateKey(day) to starts
                .filter { (task, start) -> taskOccursOn(task, start, day) }
                .map { it.first }
                .sortedWith(compareBy({ dueMinutes(it.dueTime) ?: 1440 }, { it.title }))
        }
    }

    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L)
        }
    }

    fun changeMonth(amount: Int) {
        val next = monthStart.clone() as Calendar
        next.add(Calendar.MONTH, amount)
        selectedDate = calendarDateKey(next)
    }

    val dailyTasks = tasksByDate[selectedDate].orEmpty()
    val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)
        .format(monthStart.time)
    val dateLabel = SimpleDateFormat("EEEE, d MMMM", Locale.ENGLISH)
        .format(selectedDay.time)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Care calendar") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { changeMonth(-1) }) { Text("Prev") }
                    Text(monthLabel, style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { changeMonth(1) }) { Text("Next") }
                }

                Row(Modifier.fillMaxWidth()) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                        .forEach { label ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                }

                repeat(weekCount) { week ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { column ->
                            val number = week * 7 + column - firstColumn + 1

                            if (number !in 1..daysInMonth) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                val key = String.format(
                                    Locale.US, "%04d-%02d-%02d", year, month + 1, number
                                )
                                val selected = selectedDate == key

                                Surface(
                                    onClick = { selectedDate = key },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(number.toString())
                                        if (tasksByDate[key].orEmpty().isNotEmpty() || key in completedByDate) {
                                            Box(
                                                Modifier.size(5.dp).background(
                                                    MaterialTheme.colorScheme.primary,
                                                    CircleShape
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(dateLabel, style = MaterialTheme.typography.titleMedium)
            }

            if (dailyTasks.isEmpty() && completedByDate[selectedDate].isNullOrEmpty()) {
                item { Text("No care tasks scheduled for this day.") }
            }

            items(completedByDate[selectedDate].orEmpty(), key = { "history-${it.id}" }) { entry ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(entry.taskTitle, style = MaterialTheme.typography.titleMedium)
                        Text("${petNames[entry.petId] ?: "Pet #${entry.petId}"} · ${entry.category}")
                        Text(entry.scheduledTime.orEmpty().ifBlank { "Any time" })
                        Text("Completed · ${entry.completedAt}", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            items(dailyTasks, key = { it.id }) { task ->
                val status = calendarStatus(task, selectedDay, now)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium)
                        Text("${petNames[task.petId] ?: "Pet #${task.petId}"} · ${task.category}")
                        Text(task.dueTime.ifBlank { "Any time" })
                        Text(
                            status,
                            fontWeight = FontWeight.Bold,
                            color = when (status) {
                                "Overdue" -> MaterialTheme.colorScheme.error
                                "Completed" -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}

internal fun calendarDateKey(day: Calendar): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(day.time)

internal fun parseCalendarDay(value: String): Calendar? {
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
    }
    val parsed = runCatching { format.parse(value.trim()) }.getOrNull() ?: return null
    return Calendar.getInstance().apply { time = parsed }
}

internal fun taskOccursOn(task: CareTask, start: Calendar, day: Calendar): Boolean {
    if (day.before(start)) return false
    if (day.timeInMillis == start.timeInMillis) return true
    if (task.isCompleted) return false

    return when (task.frequency.trim().lowercase(Locale.ROOT)) {
        "daily" -> true
        "weekly" -> day.get(Calendar.DAY_OF_WEEK) == start.get(Calendar.DAY_OF_WEEK)
        "monthly" -> {
            // Match the app's recurring schedule, including shorter months.
            val next = start.clone() as Calendar
            while (next.get(Calendar.YEAR) < day.get(Calendar.YEAR) ||
                (next.get(Calendar.YEAR) == day.get(Calendar.YEAR) &&
                        next.get(Calendar.MONTH) < day.get(Calendar.MONTH))
            ) {
                next.add(Calendar.MONTH, 1)
            }
            next.get(Calendar.DAY_OF_MONTH) == day.get(Calendar.DAY_OF_MONTH)
        }
        else -> false
    }
}

private fun dueMinutes(value: String): Int? {
    for (locale in listOf(Locale.getDefault(), Locale.US)) {
        for (pattern in listOf("h:mm a", "HH:mm")) {
            val format = SimpleDateFormat(pattern, locale).apply { isLenient = false }
            val position = java.text.ParsePosition(0)
            val text = value.trim()
            val parsed = format.parse(text, position) ?: continue
            if (position.index == text.length) {
                val time = Calendar.getInstance().apply { this.time = parsed }
                return time.get(Calendar.HOUR_OF_DAY) * 60 + time.get(Calendar.MINUTE)
            }
        }
    }
    return null
}

internal fun calendarStatus(task: CareTask, day: Calendar, now: Long): String {
    if (task.isCompleted) return "Completed"

    val today = Calendar.getInstance().apply { time = Date(now) }
    val dayKey = calendarDateKey(day)
    val todayKey = calendarDateKey(today)
    if (dayKey < todayKey) return "Overdue"
    if (dayKey > todayKey) return "Pending"

    val due = dueMinutes(task.dueTime) ?: return "Pending"
    val current = today.get(Calendar.HOUR_OF_DAY) * 60 + today.get(Calendar.MINUTE)
    return if (current > due) "Overdue" else "Pending"
}