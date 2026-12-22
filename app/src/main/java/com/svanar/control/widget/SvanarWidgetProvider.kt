package com.svanar.control.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.svanar.control.MainActivity
import com.svanar.control.R
import com.svanar.control.audio.SvanarAudioService
import com.svanar.control.data.SvanarRepository
import com.svanar.control.quicksettings.SvanarTileService
import com.svanar.control.ui.AppLocaleManager
import com.svanar.control.ui.localizedActivePresetName

/**
 * Compact dark obsidian/brass home screen widget showing active EQ preset,
 * real battery percentage, and a one-tap EQ toggle button.
 */
class SvanarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_EQ) {
            val repository = SvanarRepository(context.applicationContext)
            val current = repository.load()
            val nextEnabled = !(current.eqServiceEnabled && !current.bypass)
            val updated = current.copy(
                eqServiceEnabled = nextEnabled,
                bypass = false
            )
            repository.save(updated)

            if (nextEnabled) {
                SvanarAudioService.startOrUpdate(context.applicationContext, SvanarAudioService.ACTION_START)
            } else {
                SvanarAudioService.stop(context.applicationContext)
            }
            updateAll(context.applicationContext)
            SvanarTileService.requestUpdate(context.applicationContext)
        }
    }

    companion object {
        private const val ACTION_TOGGLE_EQ = "com.svanar.control.widget.TOGGLE_EQ"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SvanarWidgetProvider::class.java))
            ids.forEach { id -> updateWidget(context, manager, id) }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val settings = SvanarRepository(context).load()
            val isActive = settings.eqServiceEnabled && !settings.bypass
            val batteryLabel = settings.lastReportedBatteryPercent?.let { "$it %" } ?: "—"

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val toggleIntent = Intent(context, SvanarWidgetProvider::class.java).setAction(ACTION_TOGGLE_EQ)
            val togglePending = PendingIntent.getBroadcast(
                context,
                1,
                toggleIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val loc = AppLocaleManager.localizedContext(context)
            val views = RemoteViews(context.packageName, R.layout.svanar_widget).apply {
                setTextViewText(R.id.widget_preset, settings.localizedActivePresetName(loc))
                setTextViewText(R.id.widget_battery, batteryLabel)
                setTextViewText(R.id.widget_toggle, if (isActive) "ON" else "OFF")
                setInt(
                    R.id.widget_toggle,
                    "setBackgroundResource",
                    if (isActive) R.drawable.widget_btn_on else R.drawable.widget_btn_off
                )
                setTextColor(
                    R.id.widget_toggle,
                    context.getColor(if (isActive) R.color.obsidian else R.color.ivory)
                )
                setOnClickPendingIntent(R.id.widget_root, openPending)
                setOnClickPendingIntent(R.id.widget_toggle, togglePending)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
