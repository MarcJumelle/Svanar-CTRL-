package com.svanar.control.audio

import android.media.audiofx.DynamicsProcessing
import android.util.Log
import com.svanar.control.data.EqMode
import com.svanar.control.data.EqPreset
import com.svanar.control.data.ParametricEq
import com.svanar.control.data.PeqBand
import kotlin.math.sqrt

/**
 * Wraps Android's native DynamicsProcessing (API 28+) to apply either a 10-band
 * graphic EQ or a high-resolution 31-band ISO rendering of the Parametric EQ
 * (with automatic fallback to 10 bands on restrictive device HALs).
 */
class DynamicsEqController {
    private data class EffectEntry(val effect: DynamicsProcessing, val bandCount: Int)

    private val effects = mutableMapOf<Int, EffectEntry>()

    private var currentMode: EqMode = EqMode.GRAPHIC
    private var currentGains: List<Float> = List(EqPreset.EQ_FREQUENCIES.size) { 0f }
    private var currentPreampDb: Float = 0f
    private var currentPeqBands: List<PeqBand> = ParametricEq.defaultBands()
    private var currentPeqPreampDb: Float = 0f
    private var currentBypass: Boolean = false

    fun attachSession(sessionId: Int): Boolean {
        if (sessionId < 0) return false
        val desiredCount = desiredBandCount()
        val existing = effects[sessionId]
        if (existing != null) {
            if (existing.bandCount == desiredCount) {
                applyToEffect(existing)
                return true
            }
            detachSession(sessionId)
        }

        val entry = createEffect(sessionId, desiredCount)
            ?: if (desiredCount != EqPreset.EQ_FREQUENCIES.size) {
                createEffect(sessionId, EqPreset.EQ_FREQUENCIES.size)
            } else {
                null
            }
            ?: return false

        applyToEffect(entry)
        effects[sessionId] = entry
        return true
    }

    fun detachSession(sessionId: Int) {
        val entry = effects.remove(sessionId) ?: return
        try {
            entry.effect.enabled = false
            entry.effect.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing session $sessionId: ${e.message}")
        }
    }

    fun updateSettings(
        eqMode: EqMode,
        gains: List<Float>,
        preampDb: Float,
        peqBands: List<PeqBand>,
        peqPreampDb: Float,
        bypass: Boolean
    ) {
        val modeChanged = currentMode != eqMode
        currentMode = eqMode
        currentGains = gains
        currentPreampDb = preampDb
        currentPeqBands = peqBands
        currentPeqPreampDb = peqPreampDb
        currentBypass = bypass

        if (modeChanged) {
            val sessions = effects.keys.toList()
            sessions.forEach { sessionId -> attachSession(sessionId) }
        } else {
            effects.values.forEach { applyToEffect(it) }
        }
    }

    fun activeSessions(): Set<Int> = effects.keys.toSet()

    fun releaseAll() {
        effects.values.forEach { entry ->
            try {
                entry.effect.enabled = false
                entry.effect.release()
            } catch (_: Exception) {
                // Ignore release errors on shutdown
            }
        }
        effects.clear()
    }

    private fun desiredBandCount(): Int {
        return when (currentMode) {
            EqMode.GRAPHIC -> EqPreset.EQ_FREQUENCIES.size
            EqMode.PARAMETRIC -> ParametricEq.ISO_31_FREQUENCIES.size
        }
    }

    private fun createEffect(sessionId: Int, bandCount: Int): EffectEntry? {
        return try {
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
            EffectEntry(dp, bandCount)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to attach DynamicsProcessing ($bandCount bands) to session $sessionId: ${e.message}")
            null
        }
    }

    private fun applyToEffect(entry: EffectEntry) {
        val dp = entry.effect
        try {
            val freqs: List<Float>
            val gains: List<Float>
            val preamp: Float

            if (currentMode == EqMode.PARAMETRIC) {
                freqs = if (entry.bandCount == ParametricEq.ISO_31_FREQUENCIES.size) {
                    ParametricEq.ISO_31_FREQUENCIES
                } else {
                    EqPreset.EQ_FREQUENCIES
                }
                gains = ParametricEq.sampleBandGains(currentPeqBands, freqs)
                preamp = currentPeqPreampDb
            } else {
                freqs = EqPreset.EQ_FREQUENCIES
                gains = currentGains
                preamp = currentPreampDb
            }

            val eq = DynamicsProcessing.Eq(true, !currentBypass, freqs.size)
            freqs.forEachIndexed { idx, freq ->
                val upperCutoff = upperCutoffHz(freqs, idx, freq)
                val bandGain = if (currentBypass) 0f else gains.getOrElse(idx) { 0f }
                eq.setBand(idx, DynamicsProcessing.EqBand(true, upperCutoff, bandGain))
            }
            dp.setPreEqAllChannelsTo(eq)
            dp.setInputGainAllChannelsTo(if (currentBypass) 0f else preamp)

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

    private fun upperCutoffHz(freqs: List<Float>, index: Int, centerHz: Float): Float {
        if (index >= freqs.lastIndex) return 22000f
        val nextHz = freqs[index + 1]
        return sqrt((centerHz * nextHz).toDouble()).toFloat()
    }

    companion object {
        private const val TAG = "DynamicsEqController"
        private const val PRIORITY = Int.MAX_VALUE
    }
}
