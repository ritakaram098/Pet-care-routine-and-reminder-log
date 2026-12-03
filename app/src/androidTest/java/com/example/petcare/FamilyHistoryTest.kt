package com.example.petcare

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.petcare.data.*
import com.example.petcare.ui.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class FamilyHistoryTest {
    @get:Rule val screen = createComposeRule()
    val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
    @Test fun filtersAndPerPetChart() {
        val db = AppDatabase.getDatabase(app)
        val dao = db.careTaskDao()
        val id = runBlocking { db.petDao().insertPet(Pet(name="Demo cat",type="Cat",birthDate="")) }
        val today = calendarDateKey(java.util.Calendar.getInstance())
        try {
            runBlocking {
                dao.insertHistory(CareHistory(taskId=1,petId=id,taskTitle="Morning meal",category="Feeding",completedAt="$today 08:00", scheduledDate=today))
                dao.insertHistory(CareHistory(taskId=2,petId=id,taskTitle="Brushing",category="Grooming",completedAt="$today 09:00"))
                dao.insertHistory(CareHistory(taskId=3,petId=id,taskTitle="Old meal",category="Feeding",completedAt="2020-01-01 08:00"))
            }
            val stats = androidx.compose.runtime.mutableStateOf(false)
            val vm = PetViewModel(app)
            screen.setContent { if (stats.value) CareStatisticsScreen(vm) {} else CareHistoryScreen(vm) {} }
            screen.onNodeWithText("All pets").performClick()
            screen.onNodeWithText("Demo cat").performClick()
            screen.onNodeWithText("All categories").performClick()
            screen.onNodeWithText("Feeding").performClick()
            for (label in listOf("From","Through")) {
                screen.onNodeWithText("$label · Any date").performClick()
                androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withId(android.R.id.button1))
                    .perform(androidx.test.espresso.action.ViewActions.click())
            }
            screen.onNodeWithText("Morning meal").assertExists()
            screen.onNodeWithText("Brushing").assertDoesNotExist()
            screen.onNodeWithText("Old meal").assertDoesNotExist()
            screen.runOnIdle { stats.value=true }
            screen.onNodeWithText("Activity by pet").assertExists()
            screen.onNodeWithText("Demo cat").assertExists()
            screen.onNodeWithText("100% completed").assertExists()
        } finally { runBlocking { db.petDao().deletePetAtomic(id) } }
    }
    @Test fun sharedBackupRestoreAndConflict() = runBlocking {
        val db = AppDatabase.getDatabase(app)
        val key = "test-" + java.util.UUID.randomUUID()
        var doc: String? = null
        var rev = 0
        val server = object : FamilyStore {
            override fun load() = doc?.let { rev.toString() to it }
            override fun write(body:String, previous:String?) {
                assertEquals(if (doc==null) null else rev.toString(), previous)
                doc=body; rev++
            }
        }
        val id = db.petDao().insertPet(Pet(name="Shared pet",type="Cat",birthDate=""))
        try {
            val dao=db.careTaskDao()
            val tid=dao.insertTask(CareTask(petId=id,title="Walk",category="Exercise",assignedTo="Alex",reminderEnabled=false))
            FamilySync.sync(app,key,server)
            val backup = doc!!
            assertTrue(backup.contains("Alex"))
            db.petDao().deletePetAtomic(id)
            FamilySync.sync(app,key+"-new-device",server)
            assertEquals("Alex", dao.getTaskById(tid)?.assignedTo)
            val task=dao.getTaskById(tid)!!
            dao.updateTask(task.copy(assignedTo="Sam"))
            doc=backup.replace("Alex","Maya"); rev++
            assertTrue(runCatching { FamilySync.sync(app,key,server) }.isFailure)
            assertEquals("Sam",dao.getTaskById(tid)?.assignedTo)
            assertTrue(doc!!.contains("Maya"))
        } finally { db.petDao().deletePetAtomic(id) }
    }
}
