package com.example.petcare.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.petcare.data.AppDatabase
import com.example.petcare.data.CareHistory
import com.example.petcare.data.CareTask
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

internal data class CareCounts(val completed: Int, val missed: Int, val pending: Int) {
    val total get() = completed + missed + pending
    val percent get() = if (total == 0) null else (100.0 * completed / total).roundToInt()
}

internal fun periodCounts(tasks: List<CareTask>, history: List<CareHistory>, firstDay: Calendar,
                          days: Int, now: Long): Map<Long, CareCounts> {
    val day = requireNotNull(parseCalendarDay(calendarDateKey(firstDay)))
    val starts = tasks.mapNotNull { task -> parseCalendarDay(task.dueDate)?.let { task to it } }
    val past = history.filter { !it.scheduledDate.isNullOrBlank() }.groupBy { it.scheduledDate }
    val result = mutableMapOf<Long, CareCounts>()
    repeat(days) {
        // A completion takes precedence when a task and its history refer to the same occurrence.
        val statuses = mutableMapOf<Pair<Long, Long>, String>()
        for ((task, start) in starts) {
            if (taskOccursOn(task, start, day)) statuses[task.petId to task.id] = calendarStatus(task, day, now)
        }
        for (entry in past[calendarDateKey(day)].orEmpty()) {
            statuses[entry.petId to entry.taskId] = "Completed"
        }
        for ((key, status) in statuses) {
            val counts = result[key.first] ?: CareCounts(0, 0, 0)
            result[key.first] = when (status) {
                "Completed" -> counts.copy(completed = counts.completed + 1)
                "Overdue" -> counts.copy(missed = counts.missed + 1)
                else -> counts.copy(pending = counts.pending + 1)
            }
        }
        day.add(Calendar.DATE, 1)
    }
    return result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareStatisticsScreen(petViewModel: PetViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(context) { AppDatabase.getDatabase(context).careTaskDao() }
    val tasks by remember(dao) { dao.observeAllTasks() }.collectAsState(initial = emptyList())
    val history by remember(dao) { dao.observeHistory() }.collectAsState(initial = emptyList())
    val pets by petViewModel.pets.collectAsState()
    var weekly by rememberSaveable { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60000L - now % 60000L)
        }
    }
    val start = Calendar.getInstance().apply {
        timeInMillis = now
        if (weekly) add(Calendar.DATE, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
    }
    val days = if (weekly) 7 else 1
    val end = (start.clone() as Calendar).apply { add(Calendar.DATE, days - 1) }
    val date = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH)
    val counts = remember(tasks, history, weekly, now) { periodCounts(tasks, history, start, days, now) }
    val total = CareCounts(counts.values.sumOf { it.completed }, counts.values.sumOf { it.missed },
        counts.values.sumOf { it.pending })

    Scaffold(topBar = { TopAppBar(title = { Text("Care statistics") }, navigationIcon = {
        TextButton(onClick = onBack) { Text("Back") }
    }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!weekly, { weekly = false }, { Text("Today") })
                    FilterChip(weekly, { weekly = true }, { Text("This week") })
                }
                Text(if (weekly) "${date.format(start.time)} – ${date.format(end.time)}" else date.format(start.time))
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (total.total == 0) Text("No care tasks scheduled for this period.")
                        else {
                            Text("${total.percent}% completed", style = MaterialTheme.typography.headlineMedium)
                            Text("${total.completed} of ${total.total} scheduled occurrences")
                            CountBar(total)
                        }
                    }
                }
            }
            if (total.total > 0) {
                item { Text("Activity by pet", style = MaterialTheme.typography.titleMedium) }
                items(pets, key = { it.id }) { pet ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(pet.name, style = MaterialTheme.typography.titleSmall)
                        val values = counts[pet.id]
                        if (values == null) Text("No scheduled tasks") else CountBar(values)
                    }
                }
            }
        }
    }
}

@Composable
private fun CountBar(counts: CareCounts) {
    Row(Modifier.fillMaxWidth().height(12.dp)) {
        if (counts.completed > 0) Spacer(Modifier.weight(counts.completed.toFloat()).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
        if (counts.missed > 0) Spacer(Modifier.weight(counts.missed.toFloat()).fillMaxHeight().background(MaterialTheme.colorScheme.error))
        if (counts.pending > 0) Spacer(Modifier.weight(counts.pending.toFloat()).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
    }
    Text("${counts.completed} completed  ·  ${counts.missed} missed  ·  ${counts.pending} pending")
}
