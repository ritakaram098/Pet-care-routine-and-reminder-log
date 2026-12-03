package com.example.petcare

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.*
import androidx.test.platform.app.InstrumentationRegistry
import com.example.petcare.data.*
import com.example.petcare.ui.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RecurringCareCalendarTest {
    @get:Rule val compose = createComposeRule()

    @Test fun lateCompletionKeepsOriginalDayAndAdvancesNextWeek() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as Application
        val db = AppDatabase.getDatabase(app)
        val petId = runBlocking {
            db.petDao().insertPet(Pet(name = "Calendar test", type = "Cat", birthDate = ""))
        }
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = Calendar.getInstance()
        val planned = (today.clone() as Calendar).apply { add(Calendar.DATE, -1) }
        val next = (planned.clone() as Calendar).apply { add(Calendar.DATE, 7) }
        val date = format.format(planned.time)
        val title = "Calendar check $petId"
        try {
            val draft = CareTask(petId = petId, title = title, category = "Feeding",
                frequency = "Weekly", dueDate = date, dueTime = "10:00 AM", reminderEnabled = false)
            val task = draft.copy(id = runBlocking { db.careTaskDao().insertTask(draft) })
            instrumentation.runOnMainSync {
                val model = CareTaskViewModel(app, petId)
                model.completeTask(task)
                model.completeTask(task)
            }
            runBlocking {
                val entry = withTimeout(10000) {
                    db.careTaskDao().getHistoryForPet(petId).first { it.isNotEmpty() }.single()
                }
                assertEquals(date, entry.scheduledDate)
                assertEquals(format.format(today.time), entry.completedAt.take(10))
                assertEquals(format.format(next.time), db.careTaskDao().getTaskById(task.id)?.dueDate)
            }
            val pets = PetViewModel(app)
            compose.setContent { CareCalendarScreen(pets) {} }
            if (planned.get(Calendar.MONTH) != today.get(Calendar.MONTH)) {
                compose.onNodeWithText("Prev").performClick()
            }
            compose.onNodeWithText(planned.get(Calendar.DATE).toString()).performClick()
            fun checkCard(status: String) {
                val card = hasAnyDescendant(hasText(title)) and
                    hasAnyDescendant(hasText(status, substring = true))
                compose.waitUntil(10000) { compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithText(title).assert(hasAnyAncestor(card))
            }
            checkCard("Completed")
            if (next.get(Calendar.MONTH) != planned.get(Calendar.MONTH)) {
                compose.onNodeWithText("Next").performClick()
            }
            compose.onNodeWithText(next.get(Calendar.DATE).toString()).performClick()
            checkCard("Pending")
        } finally {
            runBlocking { db.petDao().deletePetAtomic(petId) }
        }
    }
}
