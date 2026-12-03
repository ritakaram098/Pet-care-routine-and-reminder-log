package com.example.petcare

import com.example.petcare.data.CareTask
import com.example.petcare.data.CareHistory
import com.example.petcare.ui.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class CareStatisticsTest {
    private val monday = parseCalendarDay("2026-12-07")!!
    private val noon = (monday.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 12) }.timeInMillis
    private val meal = CareTask(id = 1, petId = 8, title = "Meal", category = "Food",
        frequency = "Daily", dueDate = "2026-12-08", dueTime = "10:00 AM")
    private val done = CareHistory(taskId = 1, petId = 8, taskTitle = "Meal", category = "Food",
        scheduledDate = "2026-12-07", completedAt = "2026-12-08 09:00")
    private val walk = meal.copy(id = 2, petId = 9, frequency = "Does not repeat", dueDate = "2026-12-07")
    @Test fun weeklyCountsOccurrencesAcrossTwoPets() {
        val result = periodCounts(listOf(meal, walk), listOf(done), monday, 7, noon)
        assertEquals(CareCounts(1, 0, 6), result[8L])
        assertEquals(14, result[8L]?.percent)
        assertEquals(CareCounts(0, 1, 0), result[9L])
    }
    @Test fun dailySeparatesMissedAndPendingAndCountsCompletionOnce() {
        val future = walk.copy(id = 3, dueTime = "11:00 PM")
        val result = periodCounts(listOf(meal, walk, future), listOf(done, done), monday, 1, noon)
        assertEquals(CareCounts(1, 0, 0), result[8L])
        assertEquals(CareCounts(0, 1, 1), result[9L])
    }
    @Test fun emptyPeriodHasNoRate() {
        assertTrue(periodCounts(listOf(meal), listOf(done.copy(scheduledDate = null)), monday, 1, noon).isEmpty())
        assertNull(CareCounts(0, 0, 0).percent)
    }
}
