package com.svanar.control.audio

import android.media.audiofx.DynamicsProcessing
import android.util.Log
import com.svanar.control.data.EqPreset

/**
 * Wraps Android's native DynamicsProcessing (API 28+) to apply a 10-band EQ,
 * preamp input gain, and soft limiter to active media audio sessions and global output.
 */
class DynamicsEqController {
    private val effects = mutableMapOf<Int, DynamicsProcessing>()

    private var currentGains: List<Float> = List(EqPreset.EQ_FREQUENCIES.size) { 0f }
    private var currentPreampDb: Float = 0f
    private var currentBypass: Boolean = false

    fun attachSession(sessionId: Int): Boolean {
        if (sessionId < 0) return false
        if (effects.containsKey(sessionId)) {
            applyToEffect(effects.getValue(sessionId))
            return true
        }
        return try {
            val bandCount = EqPreset.EQ_FREQUENCIES.size
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                true,
                bandCount,
                false,
                0,
                false,
                0,
                true
            ).build()

            val dp = DynamicsProcessing(PRIORITY, sessionId, config)
            applyToEffect(dp)
            dp.enabled = !currentBypass
            effects[sessionId] = dp
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to attach DynamicsProcessing to session $sessionId: ${e.message}")
            false
        }
    }

    fun detachSession(sessionId: Int) {
        val dp = effects.remove(sessionId) ?: return
        try {
            dp.enabled = false
            dp.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing session $sessionId: ${e.message}")
        }
    }

    fun updateSettings(gains: List<Float>, preampDb: Float, bypass: Boolean) {
        currentGains = gains
        currentPreampDb = preampDb
        currentBypass = bypass
        effects.values.forEach { applyToEffect(it) }
    }

    fun activeSessions(): Set<Int> = effects.keys.toSet()

    fun releaseAll() {
        effects.values.forEach { dp ->
            try {
                dp.enabled = false
                dp.release()
            } catch (_: Exception) {
                // Ignore release errors on shutdown
            }
        }
        effects.clear()
    }

    private fun applyToEffect(dp: DynamicsProcessing) {
        try {
            val eq = DynamicsProcessing.Eq(true, !currentBypass, EqPreset.EQ_FREQUENCIES.size)
            EqPreset.EQ_FREQUENCIES.forEachIndexed { idx, freq ->
                val upperCutoff = upperCutoffHz(idx, freq)
                val bandGain = if (currentBypass) 0f else currentGains.getOrElse(idx) { 0f }
                eq.setBand(idx, DynamicsProcessing.EqBand(true, upperCutoff, bandGain))
            }
            dp.setPreEqAllChannelsTo(eq)
            dp.setInputGainAllChannelsTo(if (currentBypass) 0f else currentPreampDb)

            val limiter = DynamicsProcessing.Limiter(
                true,
                !currentBypass,
                0,
                1.0f,
                60.0f,
                10.0f,
                -0.5f,
                0.0f
            )
            dp.setLimiterAllChannelsTo(limiter)
            dp.enabled = !currentBypass
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update DynamicsProcessing parameters: ${e.message}")
        }
    }

    private fun upperCutoffHz(index: Int, centerHz: Float): Float {
        if (index == EqPreset.EQ_FREQUENCIES.lastIndex) return 20000f
        val nextHz = EqPreset.EQ_FREQUENCIES[index + 1]
        return kotlin.math.sqrt((centerHz * nextHz).toDouble()).toFloat()
    }

    companion object {
        private const val TAG = "DynamicsEqController"
        private const val PRIORITY = Int.MAX_VALUE
    }
}
