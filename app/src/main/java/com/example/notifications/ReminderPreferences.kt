package com.example.notifications

import android.content.Context

object ReminderPreferences {
    private const val PREFS_NAME = "meta10k_reminder_prefs"
    private const val KEY_ENABLED = "reminder_enabled"
    private const val KEY_HOUR = "reminder_hour"
    private const val KEY_MINUTE = "reminder_minute"
    private const val KEY_TOTAL_CENTS = "cached_total_cents"
    private const val KEY_PHASE_ONE_CENTS = "cached_phase_one_cents"
    private const val KEY_TOTAL_TARGET_CENTS = "cached_total_target_cents"

    fun saveSchedule(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    fun saveProgressSnapshot(
        context: Context,
        totalCents: Long,
        phaseOneCents: Long,
        totalTargetCents: Long
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_TOTAL_CENTS, totalCents)
            .putLong(KEY_PHASE_ONE_CENTS, phaseOneCents)
            .putLong(KEY_TOTAL_TARGET_CENTS, totalTargetCents)
            .apply()
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    fun getHour(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_HOUR, 20)

    fun getMinute(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_MINUTE, 0)

    fun getCachedTotalCents(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_TOTAL_CENTS, 0L)

    fun getCachedPhaseOneCents(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_PHASE_ONE_CENTS, 500_000L)

    fun getCachedTotalTargetCents(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_TOTAL_TARGET_CENTS, 1_000_000L)
}
