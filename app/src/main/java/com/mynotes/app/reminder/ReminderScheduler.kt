package com.mynotes.app.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mynotes.app.MainActivity
import com.mynotes.app.R
import com.mynotes.app.data.db.AppDatabase
import com.mynotes.app.data.repository.NotesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_ID = "notes_reminders_channel"
    const val EXTRA_NOTE_ID = "extra_note_id"
    const val EXTRA_NOTE_TITLE = "extra_note_title"
    const val EXTRA_NOTE_BODY = "extra_note_body"
    const val EXTRA_REPEAT = "extra_repeat"

    const val REPEAT_NONE = "none"
    const val REPEAT_DAILY = "daily"
    const val REPEAT_WEEKLY = "weekly"
    const val REPEAT_MONTHLY = "monthly"

    fun computeNextOccurrence(currentTriggerMs: Long, repeat: String): Long {
        if (repeat == REPEAT_NONE) return 0L
        val cal = Calendar.getInstance().apply { timeInMillis = currentTriggerMs }
        val now = System.currentTimeMillis()
        var guard = 0
        do {
            when (repeat) {
                REPEAT_DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
                REPEAT_WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                REPEAT_MONTHLY -> cal.add(Calendar.MONTH, 1)
                else -> return 0L
            }
            guard++
        } while (cal.timeInMillis <= now && guard < 366)
        return cal.timeInMillis
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تذكيرات الملاحظات",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات التذكير الخاصة بملاحظاتك"
                enableVibration(true)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun scheduleReminder(
        context: Context,
        noteId: String,
        title: String,
        body: String,
        triggerAtMs: Long,
        repeat: String = REPEAT_NONE
    ) {
        if (triggerAtMs <= System.currentTimeMillis()) return
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_NOTE_TITLE, title.ifBlank { "ملاحظاتي" })
            putExtra(EXTRA_NOTE_BODY, body.take(180))
            putExtra(EXTRA_REPEAT, repeat)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        }
    }

    fun cancelReminder(context: Context, noteId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureNotificationChannel(context)
        val noteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID) ?: return
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_TITLE) ?: "ملاحظاتي"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_BODY).orEmpty()
            .ifBlank { "تذكير بملاحظة محفوظة" }
        val repeat = intent.getStringExtra(ReminderScheduler.EXTRA_REPEAT) ?: ReminderScheduler.REPEAT_NONE

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ReminderScheduler.EXTRA_NOTE_ID, noteId)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            noteId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(noteId.hashCode(), notification)
        }

        // Reschedule if this is a recurring reminder
        if (repeat != ReminderScheduler.REPEAT_NONE) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = NotesRepository(AppDatabase.getInstance(context))
                    val note = repo.getNoteById(noteId)
                    if (note != null && !note.isTrashed && note.reminderRepeat != ReminderScheduler.REPEAT_NONE) {
                        val nextTime = ReminderScheduler.computeNextOccurrence(
                            currentTriggerMs = note.reminderAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                            repeat = note.reminderRepeat
                        )
                        if (nextTime > System.currentTimeMillis()) {
                            repo.setReminder(note.id, nextTime, note.reminderRepeat)
                            ReminderScheduler.scheduleReminder(
                                context = context,
                                noteId = note.id,
                                title = note.title,
                                body = note.body,
                                triggerAtMs = nextTime,
                                repeat = note.reminderRepeat
                            )
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = NotesRepository(AppDatabase.getInstance(context))
                val upcoming = repo.getUpcomingReminders()
                upcoming.forEach { note ->
                    ReminderScheduler.scheduleReminder(
                        context = context,
                        noteId = note.id,
                        title = note.title,
                        body = note.body,
                        triggerAtMs = note.reminderAt,
                        repeat = note.reminderRepeat
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
