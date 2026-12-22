package com.svanar.control.audio

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaPlaybackState(
    val isPlaying: Boolean = false,
    val title: String? = null,
    val artist: String? = null,
    val appName: String? = null
) {
    val summaryLine: String?
        get() = when {
            !title.isNullOrBlank() && !artist.isNullOrBlank() -> "$title · $artist"
            !title.isNullOrBlank() -> title
            !appName.isNullOrBlank() -> appName
            else -> null
        }
}

/**
 * Tracks currently playing media apps across Android via MediaSessionManager
 * and exposes simple transport controls (Previous / Play-Pause / Next) with
 * an AudioManager media-key fallback when notification access is not granted.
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
            _mediaState.value = MediaPlaybackState()
        }
    }

    override fun onListenerDisconnected() {
        cleanup()
        _listenerEnabled.value = false
        _playingApps.value = emptyList()
        _mediaState.value = MediaPlaybackState()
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
                    publishState(applicationContext, controllers)
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    publishState(applicationContext, controllers)
                }
            }
            controller.registerCallback(callback)
            activeCallbacks[controller] = callback
        }
        publishState(applicationContext, controllers)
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

        private val _mediaState = MutableStateFlow(MediaPlaybackState())
        val mediaState: StateFlow<MediaPlaybackState> = _mediaState.asStateFlow()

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
                _mediaState.value = MediaPlaybackState()
                return
            }
            val controllers = getActiveControllers(context)
            publishState(context, controllers)
        }

        fun sendPrevious(context: Context) {
            val controller = pickPrimaryController(getActiveControllers(context))
            if (controller != null) {
                try {
                    controller.transportControls.skipToPrevious()
                    return
                } catch (_: Exception) {
                    // Fall back to media key event
                }
            }
            dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }

        fun sendNext(context: Context) {
            val controller = pickPrimaryController(getActiveControllers(context))
            if (controller != null) {
                try {
                    controller.transportControls.skipToNext()
                    return
                } catch (_: Exception) {
                    // Fall back to media key event
                }
            }
            dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
        }

        fun sendPlayPause(context: Context) {
            val controller = pickPrimaryController(getActiveControllers(context))
            if (controller != null) {
                try {
                    val state = controller.playbackState?.state
                    if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                        controller.transportControls.pause()
                    } else {
                        controller.transportControls.play()
                    }
                    return
                } catch (_: Exception) {
                    // Fall back to media key event
                }
            }
            dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }

        private fun getActiveControllers(context: Context): List<MediaController> {
            if (!isAccessGranted(context)) return emptyList()
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                ?: return emptyList()
            val component = ComponentName(context, SvanarMediaListenerService::class.java)
            return try {
                manager.getActiveSessions(component)
            } catch (_: SecurityException) {
                emptyList()
            }
        }

        private fun pickPrimaryController(controllers: List<MediaController>): MediaController? {
            return controllers.firstOrNull { controller ->
                val state = controller.playbackState?.state
                state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
            } ?: controllers.firstOrNull()
        }

        private fun publishState(context: Context, controllers: List<MediaController>) {
            val activeNames = controllers
                .filter { controller ->
                    val state = controller.playbackState?.state
                    state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
                }
                .map { AppLabelResolver.resolve(context, it.packageName) }
                .filter { it.isNotBlank() }
                .distinct()
            _playingApps.value = activeNames

            val primary = pickPrimaryController(controllers)
            if (primary == null) {
                _mediaState.value = MediaPlaybackState()
                return
            }
            val metadata = primary.metadata
            val playback = primary.playbackState?.state
            val isPlaying = playback == PlaybackState.STATE_PLAYING || playback == PlaybackState.STATE_BUFFERING
            val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim()?.takeIf { it.isNotEmpty() }
            val artist = (metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST))
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val appName = AppLabelResolver.resolve(context, primary.packageName).takeIf { it.isNotBlank() }
            _mediaState.value = MediaPlaybackState(
                isPlaying = isPlaying,
                title = title,
                artist = artist,
                appName = appName
            )
        }

        private fun dispatchMediaKey(context: Context, keyCode: Int) {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val eventTime = SystemClock.uptimeMillis()
            val down = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0)
            val up = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0)
            audioManager.dispatchMediaKeyEvent(down)
            audioManager.dispatchMediaKeyEvent(up)
        }
    }
}
