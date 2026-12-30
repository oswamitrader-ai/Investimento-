package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.FormatUtils
import java.util.Calendar

object DailyReminderScheduler {
    const val CHANNEL_ID = "meta10k_daily_reminders"
    private const val ALARM_REQUEST_CODE = 1027
    private const val NOTIFICATION_ID = 2027

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleDailyReminder(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val appContext = context.applicationContext
        ReminderPreferences.saveSchedule(appContext, enabled, hour, minute)
        ensureNotificationChannel(appContext)

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appContext, DailyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val now = Calendar.getInstance()
        val nextRun = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            nextRun.timeInMillis,
            pendingIntent
        )
    }

    fun showMotivationalNotification(context: Context, isTest: Boolean = false) {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return
        ensureNotificationChannel(appContext)

        val totalCents = ReminderPreferences.getCachedTotalCents(appContext)
        val phaseOneCents = ReminderPreferences.getCachedPhaseOneCents(appContext)
        val totalTargetCents = ReminderPreferences.getCachedTotalTargetCents(appContext)

        val (title, body) = buildMotivationalCopy(totalCents, phaseOneCents, totalTargetCents, isTest)

        val tapIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission was revoked between check and notify
        }
    }

    private fun buildMotivationalCopy(
        totalCents: Long,
        phaseOneCents: Long,
        totalTargetCents: Long,
        isTest: Boolean
    ): Pair<String, String> {
        val prefix = if (isTest) "Prévia • " else ""
        if (totalCents <= 0L) {
            return "${prefix}Hora de dar o primeiro passo!" to
                "Todo patrimônio começa no primeiro investimento. Que tal investir R$ 50 hoje rumo aos seus primeiros ${FormatUtils.formatBrlWhole(phaseOneCents)}?"
        }
        if (totalCents < phaseOneCents) {
            val remaining = phaseOneCents - totalCents
            val pct = ((totalCents.toDouble() / phaseOneCents.coerceAtLeast(1L)) * 100).toInt().coerceIn(0, 99)
            return "${prefix}Você já completou $pct% dos primeiros R$ 5 mil!" to
                "Patrimônio atual: ${FormatUtils.formatBrl(totalCents)}. Faltam ${FormatUtils.formatBrl(remaining)} para fechar a Fase 1 antes de 2027!"
        }
        if (totalCents < totalTargetCents) {
            val remaining = totalTargetCents - totalCents
            val pct = ((totalCents.toDouble() / totalTargetCents.coerceAtLeast(1L)) * 100).toInt().coerceIn(0, 99)
            return "${prefix}Fase 1 vencida! Avançando na Meta 2027 ($pct%)" to
                "Você já acumula ${FormatUtils.formatBrl(totalCents)}. Faltam ${FormatUtils.formatBrl(remaining)} para atingir ${FormatUtils.formatBrlWhole(totalTargetCents)}!"
        }
        return "${prefix}Meta de R$ 10 mil alcançada!" to
            "Parabéns! Você já soma ${FormatUtils.formatBrl(totalCents)}. Continue mantendo sua disciplina de investimentos!"
    }
}
