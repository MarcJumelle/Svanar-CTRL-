package com.svanar.control.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.audiofx.AudioEffect
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.svanar.control.MainActivity
import com.svanar.control.R
import com.svanar.control.data.AutoPresetMatcher
import com.svanar.control.data.EqMode
import com.svanar.control.data.SvanarRepository
import com.svanar.control.quicksettings.SvanarTileService
import com.svanar.control.ui.AppLocaleManager
import com.svanar.control.widget.SvanarWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AudioEngineState(
    val isRunning: Boolean = false,
    val attachedAppNames: List<String> = emptyList(),
    val lastError: String? = null
)

/**
 * Foreground Service keeping the DynamicsProcessing 10-band EQ attached to
 * active app audio sessions and the global audio output mix, and switching EQ
 * presets automatically per playing app even in the background.
 */
class SvanarAudioService : Service() {
    private val eqController = DynamicsEqController()
    private val appNameBySession = mutableMapOf<Int, String>()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: SvanarRepository
    private var receiverRegistered = false
    private var lastAutoMatchedApp: String? = null

    private val sessionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, AudioEffect.ERROR_BAD_VALUE)
            if (sessionId == AudioEffect.ERROR_BAD_VALUE || sessionId < 0) return
            val pkg = intent.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME) ?: return
            val appName = AppLabelResolver.resolve(applicationContext, pkg)

            when (action) {
                AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> {
                    if (eqController.attachSession(sessionId)) {
                        appNameBySession[sessionId] = appName
                        recordKnownApp(appName)
                        publishState()
                        evaluateAutoPreset((SvanarMediaListenerService.playingApps.value + appName).distinct())
                    }
                }

                AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> {
                    eqController.detachSession(sessionId)
                    appNameBySession.remove(sessionId)
                    publishState()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = SvanarRepository(applicationContext)
        createNotificationChannel()
        registerSessionReceiver()
        observePlayingApps()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForegroundAndRelease()
                return START_NOT_STICKY
            }

            ACTION_UPDATE_SETTINGS -> {
                val settings = repository.load()
                createNotificationChannel()
                startForegroundInternal(settings.bypass)
                applyStoredSettings()
            }

            else -> {
                createNotificationChannel()
                startForegroundInternal(repository.load().bypass)
                applyStoredSettings()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        unregisterSessionReceiver()
        eqController.releaseAll()
        appNameBySession.clear()
        _state.value = AudioEngineState(isRunning = false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun observePlayingApps() {
        serviceScope.launch {
            SvanarMediaListenerService.playingApps.collect { apps ->
                apps.forEach { recordKnownApp(it) }
                evaluateAutoPreset(apps)
            }
        }
    }

    private fun recordKnownApp(appName: String) {
        if (appName.isBlank()) return
        val settings = repository.load()
        if (appName !in settings.knownAudioApps) {
            repository.save(settings.copy(knownAudioApps = (settings.knownAudioApps + appName).take(20)))
        }
    }

    private fun evaluateAutoPreset(playingApps: List<String>) {
        if (playingApps.isEmpty()) {
            lastAutoMatchedApp = null
            return
        }
        val settings = repository.load()
        val presets = settings.allPresets()
        val matched = AutoPresetMatcher.resolvePresetId(
            playingApps = playingApps,
            rules = settings.autoPresetByApp,
            availablePresetIds = presets.map { it.id }.toSet()
        ) ?: return

        val (appName, targetPresetId) = matched
        if (appName == lastAutoMatchedApp) return
        lastAutoMatchedApp = appName

        val preset = presets.firstOrNull { it.id == targetPresetId } ?: return
        if (settings.eqMode != EqMode.GRAPHIC || settings.activePresetId != preset.id) {
            val updated = settings.copy(
                eqMode = EqMode.GRAPHIC,
                gains = preset.gains,
                preampDb = preset.preampDb,
                activePresetId = preset.id,
                bypass = false
            )
            repository.save(updated)
            eqController.updateSettings(
                eqMode = updated.eqMode,
                gains = updated.gains,
                preampDb = updated.preampDb,
                peqBands = updated.peqBands,
                peqPreampDb = updated.peqPreampDb,
                bypass = updated.bypass
            )
            SvanarWidgetProvider.updateAll(applicationContext)
            SvanarTileService.requestUpdate(applicationContext)
        }
    }

    private fun startForegroundInternal(bypass: Boolean = false) {
        val notification = buildNotification(bypass)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun stopForegroundAndRelease() {
        serviceScope.cancel()
        unregisterSessionReceiver()
        eqController.releaseAll()
        appNameBySession.clear()
        _state.value = AudioEngineState(isRunning = false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun applyStoredSettings() {
        val settings = repository.load()
        eqController.updateSettings(
            eqMode = settings.eqMode,
            gains = settings.gains,
            preampDb = settings.preampDb,
            peqBands = settings.peqBands,
            peqPreampDb = settings.peqPreampDb,
            bypass = settings.bypass
        )

        val attachedGlobal = eqController.attachSession(GLOBAL_SESSION_ID)
        val error = if (!attachedGlobal && appNameBySession.isEmpty()) {
            AppLocaleManager.localizedContext(this).getString(R.string.audio_error_global_restricted)
        } else {
            null
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, buildNotification(settings.bypass))

        SvanarWidgetProvider.updateAll(applicationContext)
        SvanarTileService.requestUpdate(applicationContext)
        publishState(error)
    }

    private fun publishState(error: String? = null) {
        _state.value = AudioEngineState(
            isRunning = true,
            attachedAppNames = appNameBySession.values.filter { it.isNotBlank() }.distinct(),
            lastError = error
        )
    }

    private fun registerSessionReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
            addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
        }
        ContextCompat.registerReceiver(this, sessionReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        receiverRegistered = true
    }

    private fun unregisterSessionReceiver() {
        if (!receiverRegistered) return
        try {
            unregisterReceiver(sessionReceiver)
        } catch (_: IllegalArgumentException) {
            // Already unregistered
        }
        receiverRegistered = false
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val loc = AppLocaleManager.localizedContext(this)
            val channel = NotificationChannel(
                CHANNEL_ID,
                loc.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = loc.getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(bypass: Boolean = false): Notification {
        val loc = AppLocaleManager.localizedContext(this)
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val contentText = if (bypass) {
            loc.getString(R.string.notification_text_bypass)
        } else {
            loc.getString(R.string.notification_text_global)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_eq)
            .setContentTitle(loc.getString(R.string.notification_title))
            .setContentText(contentText)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    companion object {
        const val ACTION_START = "com.svanar.control.action.START"
        const val ACTION_STOP = "com.svanar.control.action.STOP"
        const val ACTION_UPDATE_SETTINGS = "com.svanar.control.action.UPDATE_SETTINGS"

        private const val CHANNEL_ID = "svanar_eq_channel"
        private const val NOTIFICATION_ID = 1042
        private const val GLOBAL_SESSION_ID = 0

        private val _state = MutableStateFlow(AudioEngineState())
        val state: StateFlow<AudioEngineState> = _state.asStateFlow()

        fun startOrUpdate(context: Context, action: String = ACTION_UPDATE_SETTINGS) {
            val intent = Intent(context, SvanarAudioService::class.java).setAction(action)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, SvanarAudioService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
