package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.NovaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = NovaDatabase.getInstance(context).novaDao()
                val active = dao.getEnabledRemindersOnce()
                val now = System.currentTimeMillis()
                active.forEach { reminder ->
                    if (reminder.triggerAtMillis > now) {
                        ReminderScheduler.schedule(context, reminder)
                    } else if (reminder.isRepeatingDaily) {
                        val next = reminder.copy(
                            triggerAtMillis = ReminderScheduler.computeTriggerMillis(
                                reminder.hour,
                                reminder.minute,
                            ),
                        )
                        dao.updateReminder(next)
                        ReminderScheduler.schedule(context, next)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
