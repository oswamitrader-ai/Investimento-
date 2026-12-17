package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (ReminderPreferences.isEnabled(context)) {
            DailyReminderScheduler.showMotivationalNotification(context, isTest = false)
            DailyReminderScheduler.scheduleDailyReminder(
                context = context,
                enabled = true,
                hour = ReminderPreferences.getHour(context),
                minute = ReminderPreferences.getMinute(context)
            )
        }
    }
}
