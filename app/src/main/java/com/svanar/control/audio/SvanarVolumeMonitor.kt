package com.svanar.control.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

data class VolumeState(
    val current: Int = 0,
    val max: Int = 15,
    val isMuted: Boolean = false
) {
    val percent: Int
        get() = if (max <= 0) 0 else ((current.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
}

/**
 * Monitors and controls Android's STREAM_MUSIC volume, staying synchronized
 * with hardware volume buttons and headset AVRCP volume steps.
 */
class SvanarVolumeMonitor(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _state = MutableStateFlow(readCurrentState())
    val state: StateFlow<VolumeState> = _state.asStateFlow()

    private var receiverRegistered = false
    private var lastNonZeroVolume = readCurrentState().current.takeIf { it > 0 } ?: 1

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action != ACTION_VOLUME_CHANGED) return
            val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
            if (streamType == AudioManager.STREAM_MUSIC || streamType == -1) {
                refresh()
            }
        }
    }

    fun start() {
        if (!receiverRegistered) {
            val filter = IntentFilter(ACTION_VOLUME_CHANGED)
            ContextCompat.registerReceiver(
                context,
                volumeReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            receiverRegistered = true
        }
        refresh()
    }

    fun stop() {
        if (!receiverRegistered) return
        try {
            context.unregisterReceiver(volumeReceiver)
        } catch (_: IllegalArgumentException) {
            // Already unregistered
        }
        receiverRegistered = false
    }

    fun refresh() {
        val current = readCurrentState()
        if (current.current > 0) {
            lastNonZeroVolume = current.current
        }
        _state.value = current
    }

    fun setVolume(index: Int) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val clamped = index.coerceIn(0, max)
        if (clamped > 0) {
            lastNonZeroVolume = clamped
        }
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
        } catch (_: SecurityException) {
            // Ignore restricted Do Not Disturb audio policy changes
        }
        refresh()
    }

    fun toggleMute() {
        val current = readCurrentState()
        if (current.current == 0) {
            val restore = lastNonZeroVolume.coerceIn(1, current.max.coerceAtLeast(1))
            setVolume(restore)
        } else {
            lastNonZeroVolume = current.current
            setVolume(0)
        }
    }

    private fun readCurrentState(): VolumeState {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        return VolumeState(
            current = current,
            max = max,
            isMuted = current == 0
        )
    }

    companion object {
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
    }
}
