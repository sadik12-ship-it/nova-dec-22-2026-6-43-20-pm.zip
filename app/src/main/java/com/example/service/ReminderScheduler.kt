package com.example.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.R
import com.example.data.ReminderEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ReminderScheduler {
    private const val TAG = "ReminderScheduler"
    const val CHANNEL_ID = "nova_reminders"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
    const val EXTRA_REMINDER_MESSAGE = "extra_reminder_message"
    const val EXTRA_REMINDER_HOUR = "extra_reminder_hour"
    const val EXTRA_REMINDER_MINUTE = "extra_reminder_minute"
    const val EXTRA_REMINDER_DAILY = "extra_reminder_daily"

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_reminders_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 220, 140, 220)
            enableLights(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun computeTriggerMillis(
        hour: Int,
        minute: Int,
        dayOffset: Int? = null,
    ): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (dayOffset != null && dayOffset > 0) {
            target.add(Calendar.DAY_OF_YEAR, dayOffset)
        } else if (dayOffset == null && target.timeInMillis <= now.timeInMillis + 15_000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    fun computeDelayMillis(delayMinutes: Int): Long {
        val safeMinutes = delayMinutes.coerceAtLeast(1)
        return System.currentTimeMillis() + safeMinutes * 60_000L
    }

    fun schedule(context: Context, reminder: ReminderEntity): Boolean {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        val pendingIntent = buildPendingIntent(context, reminder)
        val triggerAt = if (reminder.triggerAtMillis <= System.currentTimeMillis() && reminder.isRepeatingDaily) {
            computeTriggerMillis(reminder.hour, reminder.minute)
        } else {
            reminder.triggerAtMillis
        }

        return try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent,
                )
            }
            Log.d(TAG, "Scheduled reminder #${reminder.id} at ${formatDateTime(triggerAt)} (exact=$canExact)")
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm denied; falling back to inexact alarm", e)
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }.isSuccess
        }
    }

    fun cancel(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun buildPendingIntent(context: Context, reminder: ReminderEntity): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_REMINDER_TITLE, reminder.title)
            putExtra(EXTRA_REMINDER_MESSAGE, reminder.message)
            putExtra(EXTRA_REMINDER_HOUR, reminder.hour)
            putExtra(EXTRA_REMINDER_MINUTE, reminder.minute)
            putExtra(EXTRA_REMINDER_DAILY, reminder.isRepeatingDaily)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun formatDateTime(millis: Long): String {
        val fmt = SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatTime(hour: Int, minute: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
    }
}
