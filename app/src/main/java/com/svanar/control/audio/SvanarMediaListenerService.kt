package com.svanar.control.audio

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks currently playing media apps across Android via MediaSessionManager
 * (works for YouTube Music, TIDAL, Spotify, Deezer, Qobuz, browsers, etc.).
 */
class SvanarMediaListenerService : NotificationListenerService() {
    private var sessionManager: MediaSessionManager? = null
    private val activeCallbacks = mutableMapOf<MediaController, MediaController.Callback>()

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        updateFromControllers(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        _listenerEnabled.value = true
        val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        sessionManager = manager
        val component = ComponentName(this, SvanarMediaListenerService::class.java)
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, component)
            updateFromControllers(manager.getActiveSessions(component))
        } catch (_: SecurityException) {
            _playingApps.value = emptyList()
        }
    }

    override fun onListenerDisconnected() {
        cleanup()
        _listenerEnabled.value = false
        _playingApps.value = emptyList()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun updateFromControllers(controllers: List<MediaController>) {
        activeCallbacks.forEach { (controller, callback) ->
            controller.unregisterCallback(callback)
        }
        activeCallbacks.clear()

        controllers.forEach { controller ->
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    publishPlayingPackages(controllers)
                }
            }
            controller.registerCallback(callback)
            activeCallbacks[controller] = callback
        }
        publishPlayingPackages(controllers)
    }

    private fun publishPlayingPackages(controllers: List<MediaController>) {
        val activeNames = controllers
            .filter { controller ->
                val state = controller.playbackState?.state
                state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
            }
            .map { AppLabelResolver.resolve(applicationContext, it.packageName) }
            .filter { it.isNotBlank() }
            .distinct()
        _playingApps.value = activeNames
    }

    private fun cleanup() {
        activeCallbacks.forEach { (controller, callback) ->
            try {
                controller.unregisterCallback(callback)
            } catch (_: Exception) {
                // Ignore unregister failure
            }
        }
        activeCallbacks.clear()
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Exception) {
            // Ignore remove failure
        }
        sessionManager = null
    }

    companion object {
        private val _playingApps = MutableStateFlow<List<String>>(emptyList())
        val playingApps: StateFlow<List<String>> = _playingApps.asStateFlow()

        private val _listenerEnabled = MutableStateFlow(false)
        val listenerEnabled: StateFlow<Boolean> = _listenerEnabled.asStateFlow()

        fun isAccessGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val component = ComponentName(context, SvanarMediaListenerService::class.java).flattenToString()
            return flat.contains(component)
        }

        fun refreshSnapshot(context: Context) {
            val granted = isAccessGranted(context)
            _listenerEnabled.value = granted
            if (!granted) {
                _playingApps.value = emptyList()
                return
            }
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            val component = ComponentName(context, SvanarMediaListenerService::class.java)
            try {
                val activeNames = manager.getActiveSessions(component)
                    .filter { controller ->
                        val state = controller.playbackState?.state
                        state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
                    }
                    .map { AppLabelResolver.resolve(context, it.packageName) }
                    .filter { it.isNotBlank() }
                    .distinct()
                _playingApps.value = activeNames
            } catch (_: SecurityException) {
                _playingApps.value = emptyList()
            }
        }
    }
}
