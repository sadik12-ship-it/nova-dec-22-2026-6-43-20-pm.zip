package com.example.service

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.NovaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureNotificationChannel(context)
        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, System.currentTimeMillis())
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TITLE).orEmpty()
            .ifBlank { "NOVA Reminder" }
        val message = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_MESSAGE).orEmpty()
            .ifBlank { "It's time for your scheduled reminder." }
        val hour = intent.getIntExtra(ReminderScheduler.EXTRA_REMINDER_HOUR, 7)
        val minute = intent.getIntExtra(ReminderScheduler.EXTRA_REMINDER_MINUTE, 0)
        val isDaily = intent.getBooleanExtra(ReminderScheduler.EXTRA_REMINDER_DAILY, false)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_REMINDERS, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nova_tile)
            .setColor(0xFF8B5CF6.toInt())
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        val canPost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (canPost) {
            try {
                NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
            } catch (e: SecurityException) {
                Log.e("ReminderReceiver", "Unable to post notification", e)
            }
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = NovaDatabase.getInstance(context).novaDao()
                val existing = dao.getReminderById(reminderId)
                if (existing != null) {
                    if (isDaily && existing.isEnabled) {
                        val nextTrigger = ReminderScheduler.computeTriggerMillis(hour, minute, dayOffset = 1)
                        val updated = existing.copy(triggerAtMillis = nextTrigger)
                        dao.updateReminder(updated)
                        ReminderScheduler.schedule(context, updated)
                    } else if (!isDaily) {
                        dao.setReminderEnabled(reminderId, false)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
