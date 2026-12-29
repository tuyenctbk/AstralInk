package com.example.domain.reminder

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
import com.example.data.locale.AppLocaleManager
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class DailyReminderConfig(
    val enabled: Boolean = false,
    val hour: Int = 8,
    val minute: Int = 0
) {
    fun formattedTime(): String = String.format(Locale.US, "%02d:%02d", hour, minute)
}

data class ReminderTimePreset(
    val hour: Int,
    val minute: Int,
    val label: String
)

/**
 * Play-Policy-compliant daily ritual briefing reminder powered by inexact AlarmManager repeating
 * notifications (requires zero exact-alarm permissions and uses runtime POST_NOTIFICATIONS on API 33+).
 */
object DailyBriefingReminderManager {
    const val ACTION_DAILY_BRIEFING_REMINDER = "com.soloprono.astralink.ACTION_DAILY_BRIEFING_REMINDER"
    const val CHANNEL_ID = "astral_daily_briefing"
    private const val NOTIFICATION_ID = 4108
    private const val REQUEST_CODE = 4108

    private const val PREFS_NAME = "astral_daily_reminder_prefs"
    private const val KEY_ENABLED = "reminder_enabled"
    private const val KEY_HOUR = "reminder_hour"
    private const val KEY_MINUTE = "reminder_minute"

    val timePresets: List<ReminderTimePreset> = listOf(
        ReminderTimePreset(7, 30, "07:30"),
        ReminderTimePreset(8, 0, "08:00"),
        ReminderTimePreset(9, 0, "09:00"),
        ReminderTimePreset(20, 0, "20:00")
    )

    fun getConfig(context: Context): DailyReminderConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DailyReminderConfig(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            hour = prefs.getInt(KEY_HOUR, 8).coerceIn(0, 23),
            minute = prefs.getInt(KEY_MINUTE, 0).coerceIn(0, 59)
        )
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

    fun enableReminder(context: Context, hour: Int, minute: Int): DailyReminderConfig {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val config = DailyReminderConfig(enabled = true, hour = safeHour, minute = safeMinute)
        saveConfig(context, config)
        scheduleInexactDailyAlarm(context, safeHour, safeMinute)
        return config
    }

    fun disableReminder(context: Context): DailyReminderConfig {
        val current = getConfig(context)
        val config = current.copy(enabled = false)
        saveConfig(context, config)
        cancelAlarm(context)
        return config
    }

    fun rescheduleIfEnabled(context: Context) {
        val config = getConfig(context)
        if (config.enabled) {
            scheduleInexactDailyAlarm(context, config.hour, config.minute)
        }
    }

    fun clearAll(context: Context) {
        cancelAlarm(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun computeNextTriggerMillis(
        nowMillis: Long,
        hour: Int,
        minute: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.reminder_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun postDailyBriefingNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val localizedContext = AppLocaleManager.wrapContext(context)
        ensureNotificationChannel(localizedContext)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(localizedContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(localizedContext.getString(R.string.reminder_notif_title))
            .setContentText(localizedContext.getString(R.string.reminder_notif_body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(localizedContext).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun saveConfig(context: Context, config: DailyReminderConfig) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putInt(KEY_HOUR, config.hour)
            .putInt(KEY_MINUTE, config.minute)
            .apply()
    }

    private fun scheduleInexactDailyAlarm(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAtMillis = computeNextTriggerMillis(System.currentTimeMillis(), hour, minute)
        val pendingIntent = buildReceiverPendingIntent(context)
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    private fun cancelAlarm(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(buildReceiverPendingIntent(context))
    }

    private fun buildReceiverPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, DailyBriefingReminderReceiver::class.java).apply {
            action = ACTION_DAILY_BRIEFING_REMINDER
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
