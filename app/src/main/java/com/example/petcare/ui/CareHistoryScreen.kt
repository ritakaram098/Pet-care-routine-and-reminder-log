package com.example.petcare.ui

import android.app.DatePickerDialog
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
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareHistoryScreen(petViewModel: PetViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val historyFlow = remember(context) { AppDatabase.getDatabase(context).careTaskDao().observeHistory() }
    val history by historyFlow.collectAsState(initial = emptyList())
    val pets by petViewModel.pets.collectAsState()
    var petId by rememberSaveable { mutableStateOf<Long?>(null) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var from by rememberSaveable { mutableStateOf("") }
    var until by rememberSaveable { mutableStateOf("") }
    val names = pets.associate { it.id to it.name }
    val entries = history.filter {
        val day = it.completedAt.take(10).map { c -> c.digitToIntOrNull()?.toString() ?: c.toString() }.joinToString("")
        (petId == null || it.petId == petId) && (category == null || it.category == category) &&
                (from.isEmpty() || day >= from) && (until.isEmpty() || day <= until)
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Care history") }, navigationIcon = {
            TextButton(onClick = onBack) { Text("Back") }
        })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                HistoryMenu(names[petId] ?: "All pets") { close ->
                    DropdownMenuItem(text = { Text("All pets") }, onClick = { petId = null; close() })
                    pets.forEach { pet ->
                        DropdownMenuItem(text = { Text(pet.name) }, onClick = { petId = pet.id; close() })
                    }
                }
                HistoryMenu(category ?: "All categories") { close ->
                    DropdownMenuItem(text = { Text("All categories") }, onClick = { category = null; close() })
                    history.map { it.category }.distinct().sorted().forEach { value ->
                        DropdownMenuItem(text = { Text(value) }, onClick = { category = value; close() })
                    }
                }
                HistoryDate("From", from) { from = it }
                HistoryDate("Through", until) { until = it }
                TextButton(onClick = { petId = null; category = null; from = ""; until = "" }) { Text("Clear filters") }
            }
            if (from.isNotEmpty() && until.isNotEmpty() && from > until) {
                item { Text("Choose an end date on or after the start date.") }
            } else if (entries.isEmpty()) {
                item { Text(if (history.isEmpty()) "Completed care will appear here." else "No activities match these filters.") }
            } else {
                items(entries, key = { it.id }) { entry ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(entry.taskTitle, style = MaterialTheme.typography.titleMedium)
                            Text("${names[entry.petId] ?: "Pet #${entry.petId}"} · ${entry.category}")
                            Text(entry.completedAt)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryMenu(label: String, options: @Composable (() -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text(label) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) { options { open = false } }
    }
}

@Composable
private fun HistoryDate(label: String, value: String, onDate: (String) -> Unit) {
    val context = LocalContext.current
    OutlinedButton(onClick = {
        val day = Calendar.getInstance()
        if (value.isNotEmpty()) {
            val parts = value.split("-").map { it.toInt() }
            day.set(parts[0], parts[1] - 1, parts[2])
        }
        DatePickerDialog(context, { _, year, month, date ->
            onDate(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, date))
        }, day.get(Calendar.YEAR), day.get(Calendar.MONTH), day.get(Calendar.DAY_OF_MONTH)).show()
    }) { Text("$label · ${value.ifEmpty { "Any date" }}") }
}
