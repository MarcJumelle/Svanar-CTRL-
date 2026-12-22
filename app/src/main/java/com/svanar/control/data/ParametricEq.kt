package com.svanar.control.data

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

enum class EqMode(val id: String, val label: String) {
    GRAPHIC("graphic", "10 bandes"),
    PARAMETRIC("parametric", "Paramétrique");

    companion object {
        fun fromId(id: String?): EqMode = entries.firstOrNull { it.id == id } ?: GRAPHIC
    }
}

enum class PeqFilterType(val id: String, val label: String, val shortCode: String) {
    LOW_SHELF("LSC", "Low Shelf", "LSC"),
    PEAK("PK", "Peak", "PK"),
    HIGH_SHELF("HSC", "High Shelf", "HSC");

    companion object {
        fun fromToken(token: String?): PeqFilterType? {
            return when (token?.trim()?.uppercase(Locale.US)) {
                "PK", "PEQ", "PEAK", "PEAKING" -> PEAK
                "LS", "LSC", "LOWSHELF", "LOW_SHELF" -> LOW_SHELF
                "HS", "HSC", "HIGHSHELF", "HIGH_SHELF" -> HIGH_SHELF
                else -> null
            }
        }
    }
}

data class PeqBand(
    val id: String,
    val type: PeqFilterType = PeqFilterType.PEAK,
    val freqHz: Float = 1000f,
    val gainDb: Float = 0f,
    val q: Float = 1.0f,
    val enabled: Boolean = true
) {
    fun normalized(): PeqBand = copy(
        freqHz = freqHz.coerceIn(ParametricEq.MIN_FREQ_HZ, ParametricEq.MAX_FREQ_HZ),
        gainDb = gainDb.coerceIn(ParametricEq.MIN_GAIN_DB, ParametricEq.MAX_GAIN_DB),
        q = q.coerceIn(ParametricEq.MIN_Q, ParametricEq.MAX_Q)
    )
}

/**
 * Pure Kotlin parametric EQ engine using RBJ Audio EQ Cookbook biquad transfer
 * functions to compute exact magnitude curves and sample Android DynamicsProcessing bands.
 */
object ParametricEq {
    const val MIN_FREQ_HZ = 20f
    const val MAX_FREQ_HZ = 20000f
    const val MIN_GAIN_DB = -12f
    const val MAX_GAIN_DB = 12f
    const val MIN_PREAMP_DB = -12f
    const val MAX_PREAMP_DB = 6f
    const val MIN_Q = 0.25f
    const val MAX_Q = 10f
    const val MAX_BANDS = 16
    const val DEFAULT_SAMPLE_RATE = 48000.0

    /**
     * Standard ISO 1/3-octave center frequencies (31 bands, 20 Hz - 20 kHz)
     * used to render accurate PEQ responses via Android DynamicsProcessing.
     */
    val ISO_31_FREQUENCIES: List<Float> = listOf(
        20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f,
        200f, 250f, 315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f,
        2000f, 2500f, 3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
    )

    fun defaultBands(): List<PeqBand> = listOf(
        PeqBand(id = "peq-1", type = PeqFilterType.LOW_SHELF, freqHz = 105f, gainDb = 0f, q = 0.71f),
        PeqBand(id = "peq-2", type = PeqFilterType.PEAK, freqHz = 400f, gainDb = 0f, q = 1.0f),
        PeqBand(id = "peq-3", type = PeqFilterType.PEAK, freqHz = 1500f, gainDb = 0f, q = 1.4f),
        PeqBand(id = "peq-4", type = PeqFilterType.PEAK, freqHz = 3800f, gainDb = 0f, q = 2.0f),
        PeqBand(id = "peq-5", type = PeqFilterType.HIGH_SHELF, freqHz = 9500f, gainDb = 0f, q = 0.71f)
    )

    /**
     * Exact magnitude response in dB at [freqHz] for a single RBJ biquad filter.
     */
    fun bandResponseDb(
        band: PeqBand,
        freqHz: Double,
        sampleRate: Double = DEFAULT_SAMPLE_RATE
    ): Double {
        if (!band.enabled || abs(band.gainDb) < 0.001f) return 0.0
        val f0 = band.freqHz.toDouble().coerceIn(MIN_FREQ_HZ.toDouble(), minOf(MAX_FREQ_HZ.toDouble(), sampleRate * 0.45))
        val q = band.q.toDouble().coerceIn(MIN_Q.toDouble(), MAX_Q.toDouble())
        val a = 10.0.pow(band.gainDb.toDouble() / 40.0)
        val w0 = 2.0 * PI * f0 / sampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * q)

        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double

        when (band.type) {
            PeqFilterType.PEAK -> {
                b0 = 1.0 + alpha * a
                b1 = -2.0 * cosW0
                b2 = 1.0 - alpha * a
                a0 = 1.0 + alpha / a
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha / a
            }

            PeqFilterType.LOW_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
                a2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha
            }

            PeqFilterType.HIGH_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
                a2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
        }

        val w = 2.0 * PI * freqHz.coerceIn(10.0, sampleRate * 0.49) / sampleRate
        val cosW = cos(w)
        val sinW = sin(w)
        val cos2W = cos(2.0 * w)
        val sin2W = sin(2.0 * w)

        val numRe = b0 + b1 * cosW + b2 * cos2W
        val numIm = -(b1 * sinW + b2 * sin2W)
        val denRe = a0 + a1 * cosW + a2 * cos2W
        val denIm = -(a1 * sinW + a2 * sin2W)

        val numMagSq = numRe * numRe + numIm * numIm
        val denMagSq = denRe * denRe + denIm * denIm
        val ratio = if (denMagSq < 1e-18) 1.0 else numMagSq / denMagSq
        return 10.0 * log10(max(ratio, 1e-12))
    }

    fun totalResponseDb(
        bands: List<PeqBand>,
        freqHz: Double,
        includePreampDb: Float = 0f,
        sampleRate: Double = DEFAULT_SAMPLE_RATE
    ): Float {
        var sum = includePreampDb.toDouble()
        for (band in bands) {
            sum += bandResponseDb(band, freqHz, sampleRate)
        }
        return sum.toFloat()
    }

    /**
     * Samples the combined PEQ filter response at the given target band center frequencies.
     * Preamp is applied separately by DynamicsProcessing inputGain.
     */
    fun sampleBandGains(
        bands: List<PeqBand>,
        targetFrequencies: List<Float> = ISO_31_FREQUENCIES
    ): List<Float> {
        return targetFrequencies.map { freq ->
            totalResponseDb(bands, freq.toDouble(), includePreampDb = 0f)
                .coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
        }
    }

    /**
     * Samples log-spaced points between 20 Hz and 20 kHz for UI curve rendering.
     */
    fun sampleCurve(
        bands: List<PeqBand>,
        preampDb: Float = 0f,
        points: Int = 96
    ): List<Pair<Float, Float>> {
        if (points < 2) return emptyList()
        val logMin = ln(MIN_FREQ_HZ.toDouble())
        val logMax = ln(MAX_FREQ_HZ.toDouble())
        return List(points) { i ->
            val t = i.toDouble() / (points - 1)
            val freq = kotlin.math.exp(logMin + (logMax - logMin) * t).toFloat()
            val db = totalResponseDb(bands, freq.toDouble(), includePreampDb = preampDb)
            freq to db
        }
    }

    /**
     * Exports parametric filters in standard Equalizer APO / AutoEQ `.txt` format.
     */
    fun toEqualizerApoString(bands: List<PeqBand>, preampDb: Float): String {
        val sb = StringBuilder()
        sb.appendLine("Preamp: ${formatNumber(preampDb, 1)} dB")
        bands.forEachIndexed { index, band ->
            val state = if (band.enabled) "ON" else "OFF"
            val freq = round(band.freqHz).toInt()
            sb.appendLine(
                "Filter ${index + 1}: $state ${band.type.shortCode} Fc $freq Hz Gain ${formatNumber(band.gainDb, 1)} dB Q ${formatNumber(band.q, 2)}"
            )
        }
        return sb.toString().trimEnd()
    }

    fun formatFreq(freqHz: Float): String {
        return if (freqHz >= 1000f) {
            val khz = freqHz / 1000f
            if (khz >= 10f) String.format(Locale.US, "%.1f kHz", khz)
            else String.format(Locale.US, "%.2f kHz", khz)
        } else {
            "${round(freqHz).toInt()} Hz"
        }
    }

    fun freqToNormalized(freqHz: Float): Float {
        val clamped = freqHz.coerceIn(MIN_FREQ_HZ, MAX_FREQ_HZ).toDouble()
        return ((ln(clamped) - ln(MIN_FREQ_HZ.toDouble())) /
            (ln(MAX_FREQ_HZ.toDouble()) - ln(MIN_FREQ_HZ.toDouble()))).toFloat().coerceIn(0f, 1f)
    }

    fun normalizedToFreq(norm: Float): Float {
        val t = norm.coerceIn(0f, 1f).toDouble()
        val raw = kotlin.math.exp(
            ln(MIN_FREQ_HZ.toDouble()) + (ln(MAX_FREQ_HZ.toDouble()) - ln(MIN_FREQ_HZ.toDouble())) * t
        )
        return when {
            raw < 100.0 -> round(raw).toFloat()
            raw < 1000.0 -> (round(raw / 5.0) * 5.0).toFloat()
            else -> (round(raw / 50.0) * 50.0).toFloat()
        }.coerceIn(MIN_FREQ_HZ, MAX_FREQ_HZ)
    }

    fun qToNormalized(q: Float): Float {
        val clamped = q.coerceIn(MIN_Q, MAX_Q).toDouble()
        return ((ln(clamped) - ln(MIN_Q.toDouble())) /
            (ln(MAX_Q.toDouble()) - ln(MIN_Q.toDouble()))).toFloat().coerceIn(0f, 1f)
    }

    fun normalizedToQ(norm: Float): Float {
        val t = norm.coerceIn(0f, 1f).toDouble()
        val raw = kotlin.math.exp(ln(MIN_Q.toDouble()) + (ln(MAX_Q.toDouble()) - ln(MIN_Q.toDouble())) * t)
        return (round(raw * 100.0) / 100.0).toFloat().coerceIn(MIN_Q, MAX_Q)
    }

    private fun formatNumber(value: Float, decimals: Int): String {
        val fixed = if (abs(value) < 0.0005f) 0f else value
        return String.format(Locale.US, "%.${decimals}f", fixed)
    }
}
