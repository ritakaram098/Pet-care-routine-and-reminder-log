package com.example.petcare.worker

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import com.example.petcare.data.CareTask
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

object CareReminders {
    fun allowed(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return Build.VERSION.SDK_INT < 26 ||
            manager.getNotificationChannel("pet_care_reminders")?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun nextTime(task: CareTask, after: Long): Long? {
        if (!task.reminderEnabled || task.isCompleted) return null
        val text = task.reminderDateTime.ifBlank { "${task.dueDate} ${task.dueTime}" }.trim()
        var date: Date? = null
        for (locale in listOf(Locale.getDefault(), Locale.US)) {
            for (pattern in listOf("yyyy-MM-dd h:mm a", "yyyy-MM-dd HH:mm", "yyyy-MM-dd")) {
                val parser = SimpleDateFormat(pattern, locale).apply { isLenient = false }
                val pos = ParsePosition(0)
                val value = parser.parse(text, pos)
                if (value != null && pos.index == text.length) { date = value; break }
            }
            if (date != null) break
        }
        val due = Calendar.getInstance().apply { time = date ?: return null }
        val offset = when (task.reminderLeadTime) {
            "15 minutes before" -> 900000L
            "1 hour before" -> 3600000L
            "1 day before" -> 86400000L
            else -> 0L
        }
        while (due.timeInMillis - offset <= after) {
            when (task.frequency.lowercase(Locale.ROOT)) {
                "daily" -> due.add(Calendar.DATE, 1)
                "weekly" -> due.add(Calendar.DATE, 7)
                "monthly" -> due.add(Calendar.MONTH, 1)
                else -> return null
            }
        }
        return due.timeInMillis - offset
    }

    fun cancel(context: Context, id: Long) {
        WorkManager.getInstance(context).cancelUniqueWork("task_reminder_$id")
        NotificationManagerCompat.from(context).cancel(id.toInt())
    }

    fun schedule(context: Context, task: CareTask) {
        val time = nextTime(task, System.currentTimeMillis() - 60000)
        if (time == null) { cancel(context, task.id); return }
        NotificationManagerCompat.from(context).cancel(task.id.toInt())
        enqueue(context, task, time, ExistingWorkPolicy.REPLACE)
    }

    fun enqueue(context: Context, task: CareTask, time: Long, policy: ExistingWorkPolicy): Operation {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(workDataOf("taskId" to task.id, "version" to task.updatedAt, "trigger" to time))
            .setInitialDelay((time - System.currentTimeMillis()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .build()
        return WorkManager.getInstance(context).enqueueUniqueWork("task_reminder_${task.id}", policy, request)
    }
}
