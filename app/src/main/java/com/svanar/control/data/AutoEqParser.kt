package com.svanar.control.data

import kotlin.math.abs
import kotlin.math.ln

enum class AutoEqErrorReason {
    EMPTY,
    UNRECOGNIZED,
    INVALID_GRAPHIC_EQ
}

sealed interface AutoEqImportResult {
    data class Parametric(
        val preampDb: Float,
        val bands: List<PeqBand>,
        val skippedLines: Int = 0
    ) : AutoEqImportResult

    data class Graphic(
        val gains: List<Float>,
        val preampDb: Float
    ) : AutoEqImportResult

    data class Error(
        val message: String,
        val reason: AutoEqErrorReason = AutoEqErrorReason.UNRECOGNIZED
    ) : AutoEqImportResult
}

/**
 * Parses AutoEQ, squig.link, Equalizer APO parametric `.txt` files and Wavelet `GraphicEQ:` strings.
 */
object AutoEqParser {
    private val preampRegex = Regex("""^\s*Preamp:\s*([+-]?\d+(?:[.,]\d+)?)\s*dB""", RegexOption.IGNORE_CASE)
    private val filterRegex = Regex(
        """^\s*Filter\s+\d+:\s*(ON|OFF)\s+([A-Za-z_]+)\s+Fc\s+(\d+(?:[.,]\d+)?)\s*Hz\s+Gain\s*([+-]?\d+(?:[.,]\d+)?)\s*dB(?:\s+Q\s*(\d+(?:[.,]\d+)?))?""",
        RegexOption.IGNORE_CASE
    )
    private val graphicPairRegex = Regex("""(\d+(?:[.,]\d+)?)\s+([+-]?\d+(?:[.,]\d+)?)""")

    fun parse(rawText: String): AutoEqImportResult {
        val text = rawText.trim()
        if (text.isEmpty()) {
            return AutoEqImportResult.Error("Le texte AutoEQ est vide.", AutoEqErrorReason.EMPTY)
        }

        val graphicLine = text.lineSequence().firstOrNull {
            it.trimStart().startsWith("GraphicEQ:", ignoreCase = true)
        }
        if (graphicLine != null) {
            return parseGraphicEq(graphicLine)
        }

        var preampDb = 0f
        var skipped = 0
        val bands = mutableListOf<PeqBand>()

        text.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                return@forEach
            }

            preampRegex.find(trimmed)?.let { match ->
                preampDb = parseFloat(match.groupValues[1])
                    .coerceIn(ParametricEq.MIN_PREAMP_DB, ParametricEq.MAX_PREAMP_DB)
                return@forEach
            }

            val filterMatch = filterRegex.find(trimmed)
            if (filterMatch != null) {
                val enabled = filterMatch.groupValues[1].equals("ON", ignoreCase = true)
                val type = PeqFilterType.fromToken(filterMatch.groupValues[2])
                if (type == null) {
                    skipped++
                    return@forEach
                }
                val freq = parseFloat(filterMatch.groupValues[3])
                val gain = parseFloat(filterMatch.groupValues[4])
                val q = filterMatch.groupValues.getOrNull(5)?.takeIf { it.isNotBlank() }?.let {
                    parseFloat(it)
                } ?: if (type == PeqFilterType.PEAK) 1.41f else 0.71f

                if (bands.size < ParametricEq.MAX_BANDS) {
                    bands.add(
                        PeqBand(
                            id = "peq-import-${bands.size + 1}",
                            type = type,
                            freqHz = freq,
                            gainDb = gain,
                            q = q,
                            enabled = enabled
                        ).normalized()
                    )
                } else {
                    skipped++
                }
            } else {
                skipped++
            }
        }

        return if (bands.isEmpty()) {
            AutoEqImportResult.Error("Aucun filtre AutoEQ ou GraphicEQ reconnu.", AutoEqErrorReason.UNRECOGNIZED)
        } else {
            AutoEqImportResult.Parametric(
                preampDb = preampDb,
                bands = bands,
                skippedLines = skipped
            )
        }
    }

    private fun parseGraphicEq(line: String): AutoEqImportResult {
        val body = line.substringAfter(":", "")
        val points = graphicPairRegex.findAll(body)
            .map { parseFloat(it.groupValues[1]) to parseFloat(it.groupValues[2]) }
            .sortedBy { it.first }
            .toList()

        if (points.isEmpty()) {
            return AutoEqImportResult.Error("Ligne GraphicEQ invalide.", AutoEqErrorReason.INVALID_GRAPHIC_EQ)
        }

        val gains = EqPreset.EQ_FREQUENCIES.map { target ->
            interpolateLog(points, target).coerceIn(EqPreset.MIN_GAIN_DB, EqPreset.MAX_GAIN_DB)
        }
        val peakBoost = gains.maxOrNull()?.coerceAtLeast(0f) ?: 0f
        val preamp = (-peakBoost * 0.8f).coerceIn(EqPreset.MIN_PREAMP_DB, 0f)
        return AutoEqImportResult.Graphic(gains = gains, preampDb = preamp)
    }

    private fun interpolateLog(points: List<Pair<Float, Float>>, targetFreq: Float): Float {
        if (targetFreq <= points.first().first) return points.first().second
        if (targetFreq >= points.last().first) return points.last().second
        for (i in 0 until points.lastIndex) {
            val (f0, g0) = points[i]
            val (f1, g1) = points[i + 1]
            if (targetFreq in f0..f1) {
                val denom = ln(f1.toDouble()) - ln(f0.toDouble())
                if (abs(denom) < 1e-9) return g0
                val t = ((ln(targetFreq.toDouble()) - ln(f0.toDouble())) / denom).toFloat()
                return g0 + (g1 - g0) * t
            }
        }
        return 0f
    }

    private fun parseFloat(token: String): Float {
        return token.trim().replace(',', '.').toFloatOrNull() ?: 0f
    }
}
