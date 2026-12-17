package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED && ReminderPreferences.isEnabled(context)) {
            DailyReminderScheduler.scheduleDailyReminder(
                context = context,
                enabled = true,
                hour = ReminderPreferences.getHour(context),
                minute = ReminderPreferences.getMinute(context)
            )
        }
    }
}
