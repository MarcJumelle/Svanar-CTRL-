package com.svanar.control.bluetooth

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.svanar.control.MainActivity
import com.svanar.control.R
import com.svanar.control.data.ListeningMode
import com.svanar.control.ui.AppLocaleManager
import com.svanar.control.ui.formatDurationLocalized
import com.svanar.control.ui.localizedLabel

/**
 * Posts and clears low-battery notifications for HIFIMAN Svanar Wireless earbuds.
 */
object BatteryAlertNotifier {
    private const val CHANNEL_ID = "svanar_battery_alert_channel"
    private const val NOTIFICATION_ID = 2042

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

    fun notifyLowBattery(
        context: Context,
        percent: Int,
        mode: ListeningMode
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val loc = AppLocaleManager.localizedContext(context)
        ensureChannel(context, loc)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val remainingMinutes = mode.estimateRemainingMinutes(percent)
        val durationText = formatDurationLocalized(loc, remainingMinutes)
        val title = loc.getString(R.string.battery_alert_title, percent)
        val body = loc.getString(
            R.string.battery_alert_body,
            durationText,
            mode.localizedLabel(loc)
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_battery)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return try {
            manager.notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID)
    }

    private fun ensureChannel(context: Context, loc: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                loc.getString(R.string.battery_alert_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = loc.getString(R.string.battery_alert_channel_desc)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
