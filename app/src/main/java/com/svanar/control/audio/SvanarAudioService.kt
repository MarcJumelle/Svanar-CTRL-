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
import com.svanar.control.data.SvanarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioEngineState(
    val isRunning: Boolean = false,
    val attachedPackages: List<String> = emptyList(),
    val globalSessionActive: Boolean = false,
    val lastError: String? = null
)

/**
 * Foreground Service keeping the DynamicsProcessing 10-band EQ attached to Tidal
 * (via AUDIO_EFFECT_CONTROL_SESSION broadcasts) and/or the global audio output mix (session 0).
 */
class SvanarAudioService : Service() {
    private val eqController = DynamicsEqController()
    private val packageBySession = mutableMapOf<Int, String>()
    private lateinit var repository: SvanarRepository
    private var receiverRegistered = false

    private val sessionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, AudioEffect.ERROR_BAD_VALUE)
            if (sessionId == AudioEffect.ERROR_BAD_VALUE || sessionId < 0) return
            val pkg = intent.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME) ?: "App audio"

            when (action) {
                AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> {
                    if (eqController.attachSession(sessionId)) {
                        packageBySession[sessionId] = pkg
                        publishState()
                    }
                }

                AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> {
                    eqController.detachSession(sessionId)
                    packageBySession.remove(sessionId)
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
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForegroundAndRelease()
                return START_NOT_STICKY
            }

            ACTION_UPDATE_SETTINGS -> {
                applyStoredSettings()
                startForegroundInternal()
            }

            else -> {
                startForegroundInternal()
                applyStoredSettings()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterSessionReceiver()
        eqController.releaseAll()
        packageBySession.clear()
        _state.value = AudioEngineState(isRunning = false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundInternal() {
        val notification = buildNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun stopForegroundAndRelease() {
        unregisterSessionReceiver()
        eqController.releaseAll()
        packageBySession.clear()
        _state.value = AudioEngineState(isRunning = false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun applyStoredSettings() {
        val settings = repository.load()
        eqController.updateSettings(settings.gains, settings.preampDb, settings.bypass)

        var error: String? = null
        if (settings.globalSessionEnabled) {
            val attached = eqController.attachSession(GLOBAL_SESSION_ID)
            if (!attached) {
                error = "Sortie globale (session 0) restreinte par cette ROM Android. " +
                    "Lancez Tidal pour attacher sa session directement."
            }
        } else {
            eqController.detachSession(GLOBAL_SESSION_ID)
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, buildNotification(settings.bypass))

        publishState(error)
    }

    private fun publishState(error: String? = null) {
        val activeSessions = eqController.activeSessions()
        _state.value = AudioEngineState(
            isRunning = true,
            attachedPackages = packageBySession.values.distinct(),
            globalSessionActive = activeSessions.contains(GLOBAL_SESSION_ID),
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
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(bypass: Boolean = false): Notification {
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
            getString(R.string.notification_text_bypass)
        } else {
            getString(R.string.notification_text_global)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_eq)
            .setContentTitle(getString(R.string.notification_title))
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
