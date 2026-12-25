package com.glasssky.weather.data.notifications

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
import com.glasssky.weather.MainActivity
import com.glasssky.weather.R

object WeatherNotificationHelper {
    const val CHANNEL_SEVERE = "glasssky_severe_alerts"
    const val CHANNEL_RAIN = "glasssky_rain_alerts"
    const val CHANNEL_DAILY = "glasssky_daily_digests"

    private const val PREFS_NAME = "glasssky_notif_state"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_SEVERE,
                    "Severe Weather Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Real-time warnings for storms, heavy wind, and extreme conditions"
                },
                NotificationChannel(
                    CHANNEL_RAIN,
                    "Rain & Weather Changes",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Timely alerts when rain or precipitation is expected soon"
                },
                NotificationChannel(
                    CHANNEL_DAILY,
                    "Daily Weather Digests",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Morning and afternoon sky condition summaries"
                }
            )
            channels.forEach { manager.createNotificationChannel(it) }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun sendNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        message: String,
        dedupKey: String? = null,
        cooldownMs: Long = 3 * 60 * 60 * 1000L
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        if (dedupKey != null) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastSent = prefs.getLong("last_$dedupKey", 0L)
            val now = System.currentTimeMillis()
            if ((now - lastSent) < cooldownMs) return false
            prefs.edit().putLong("last_$dedupKey", now).apply()
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(
                if (channelId == CHANNEL_SEVERE) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun sendTestNotification(context: Context, cityName: String?): Boolean {
        val label = cityName?.takeIf { it.isNotBlank() } ?: "your area"
        return sendNotification(
            context = context,
            channelId = CHANNEL_DAILY,
            notificationId = 9001,
            title = "☀️ Glass Sky Notifications Active",
            message = "Real-time weather alerts, rain warnings, and daily digests are ready for $label.",
            dedupKey = null
        )
    }

    fun schedulePeriodicChecks(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, WeatherAlertReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                7001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val intervalMs = AlarmManager.INTERVAL_HOUR
            val triggerAt = System.currentTimeMillis() + intervalMs
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                intervalMs,
                pi
            )
        } catch (e: Exception) {
            // Ignore restricted background scheduling errors on OEM ROMs
        }
    }
}
