package com.example.petcare

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.petcare.data.*
import com.example.petcare.ui.*
import kotlinx.coroutines.runBlocking
import java.util.Calendar
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals

class DashboardTest {
    @get:Rule val screen = createComposeRule()
    @Test fun dashboardShowsDueOverdueUpcomingAndQuickActions() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val db = AppDatabase.getDatabase(app)
        val pet = runBlocking { db.petDao().insertPet(Pet(name="Dashboard cat", type="Cat", birthDate="")) }
        val today = Calendar.getInstance()
        fun day(offset:Int) = calendarDateKey((today.clone() as Calendar).apply { add(Calendar.DATE,offset) })
        try {
            runBlocking {
                val task=CareTask(petId=pet,title="Today fixture",category="Routine",dueDate=day(0),reminderEnabled=false)
                db.careTaskDao().insertTask(task)
                db.careTaskDao().insertTask(task.copy(title="Late fixture",dueDate=day(-1)))
                db.careTaskDao().insertTask(task.copy(title="Next fixture",dueDate=day(1),dueTime="10:00 AM",reminderEnabled=true))
            }
            var route=""
            val vm=PetViewModel(app)
            screen.setContent { HomeDashboard(vm) { route=it } }
            screen.waitUntil(10000) { screen.onAllNodesWithText("0 completed · 1 pending").fetchSemanticsNodes().isNotEmpty() }
            screen.onNodeWithText("Today fixture",substring=true).assertExists()
            screen.onNodeWithText("Late fixture",substring=true).assertExists()
            screen.onNodeWithText("Next fixture",substring=true).assertExists()
            screen.onNodeWithText("Add pet").performClick()
            assertEquals("add_pet",route)
            screen.onNodeWithText("Add task").performClick()
            assertEquals("add_care_task/$pet",route)
        } finally { runBlocking { db.petDao().deletePetAtomic(pet) } }
    }
}
