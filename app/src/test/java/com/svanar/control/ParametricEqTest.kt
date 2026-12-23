package com.svanar.control

import com.svanar.control.data.AutoEqErrorReason
import com.svanar.control.data.AutoEqImportResult
import com.svanar.control.data.AutoEqParser
import com.svanar.control.data.EqMode
import com.svanar.control.data.ParametricEq
import com.svanar.control.data.PeqBand
import com.svanar.control.data.PeqFilterType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParametricEqTest {

    @Test
    fun peakFilterHitsTargetGainAtCenterFrequency() {
        val band = PeqBand(
            id = "b1",
            type = PeqFilterType.PEAK,
            freqHz = 1000f,
            gainDb = 6f,
            q = 2.0f,
            enabled = true
        )
        val atCenter = ParametricEq.bandResponseDb(band, 1000.0)
        val farAway = ParametricEq.bandResponseDb(band, 40.0)

        assertEquals(6.0, atCenter, 0.2)
        assertEquals(0.0, farAway, 0.15)
    }

    @Test
    fun bypassedFilterProducesZeroGain() {
        val band = PeqBand(
            id = "b1",
            type = PeqFilterType.LOW_SHELF,
            freqHz = 105f,
            gainDb = 5f,
            q = 0.71f,
            enabled = false
        )
        assertEquals(0.0, ParametricEq.bandResponseDb(band, 50.0), 0.001)
    }

    @Test
    fun parsesAutoEqParametricTxtAndSupportsRoundTrip() {
        val sample = """
            # HIFIMAN Svanar Wireless AutoEQ
            Preamp: -4,3 dB
            Filter 1: ON LSC Fc 105 Hz Gain 3.2 dB Q 0.70
            Filter 2: ON PK Fc 2400 Hz Gain -2.5 dB Q 1.80
            Filter 3: OFF HSC Fc 10000 Hz Gain 1.5 dB Q 0.71
        """.trimIndent()

        val result = AutoEqParser.parse(sample)
        assertTrue(result is AutoEqImportResult.Parametric)
        result as AutoEqImportResult.Parametric

        assertEquals(-4.3f, result.preampDb, 0.01f)
        assertEquals(3, result.bands.size)
        assertEquals(PeqFilterType.LOW_SHELF, result.bands[0].type)
        assertEquals(105f, result.bands[0].freqHz, 0.1f)
        assertEquals(3.2f, result.bands[0].gainDb, 0.01f)
        assertTrue(result.bands[0].enabled)
        assertFalse(result.bands[2].enabled)

        val exported = ParametricEq.toEqualizerApoString(result.bands, result.preampDb)
        val reparsed = AutoEqParser.parse(exported) as AutoEqImportResult.Parametric
        assertEquals(result.bands.size, reparsed.bands.size)
        assertEquals(result.preampDb, reparsed.preampDb, 0.05f)
        assertEquals(result.bands[1].freqHz, reparsed.bands[1].freqHz, 1f)
    }

    @Test
    fun parsesWaveletGraphicEqAndRejectsInvalidInput() {
        val graphic = AutoEqParser.parse("GraphicEQ: 20 3.0; 100 1.5; 1000 0.0; 10000 -2.0; 20000 -1.0")
        assertTrue(graphic is AutoEqImportResult.Graphic)
        graphic as AutoEqImportResult.Graphic
        assertEquals(10, graphic.gains.size)
        assertTrue(graphic.gains.first() > 1f)

        val invalid = AutoEqParser.parse("bonjour ceci n'est pas un profil EQ")
        assertTrue(invalid is AutoEqImportResult.Error)
        assertEquals(AutoEqErrorReason.UNRECOGNIZED, (invalid as AutoEqImportResult.Error).reason)
    }

    @Test
    fun lowAndHighShelfShapeExpectedFrequencyRegions() {
        val lowShelf = PeqBand("ls", PeqFilterType.LOW_SHELF, freqHz = 120f, gainDb = 6f, q = 0.71f)
        val highShelf = PeqBand("hs", PeqFilterType.HIGH_SHELF, freqHz = 8000f, gainDb = 6f, q = 0.71f)

        assertTrue(ParametricEq.bandResponseDb(lowShelf, 25.0) > 5.0)
        assertTrue(ParametricEq.bandResponseDb(lowShelf, 10000.0) < 0.2)

        assertTrue(ParametricEq.bandResponseDb(highShelf, 18000.0) > 5.0)
        assertTrue(ParametricEq.bandResponseDb(highShelf, 100.0) < 0.2)
    }

    @Test
    fun totalResponseSamplesBandsClampsAndBuildsMonotonicCurve() {
        val bands = listOf(
            PeqBand("p1", PeqFilterType.PEAK, freqHz = 1000f, gainDb = 12f, q = 1.0f),
            PeqBand("p2", PeqFilterType.PEAK, freqHz = 1000f, gainDb = 8f, q = 1.0f)
        )
        assertEquals(18f, ParametricEq.totalResponseDb(bands, 1000.0, includePreampDb = -2f), 0.3f)

        val sampled = ParametricEq.sampleBandGains(bands)
        assertEquals(ParametricEq.ISO_31_FREQUENCIES.size, sampled.size)
        val idx1k = ParametricEq.ISO_31_FREQUENCIES.indexOf(1000f)
        assertEquals(ParametricEq.MAX_GAIN_DB, sampled[idx1k], 0.01f)

        assertTrue(ParametricEq.sampleCurve(bands, points = 1).isEmpty())
        val curve = ParametricEq.sampleCurve(bands, preampDb = -2f, points = 32)
        assertEquals(32, curve.size)
        for (i in 1 until curve.size) {
            assertTrue(curve[i].first > curve[i - 1].first)
        }
    }

    @Test
    fun filterAliasesNormalizationLogSlidersAndFormatWork() {
        assertEquals(PeqFilterType.PEAK, PeqFilterType.fromToken("peaking"))
        assertEquals(PeqFilterType.LOW_SHELF, PeqFilterType.fromToken(" ls "))
        assertEquals(PeqFilterType.HIGH_SHELF, PeqFilterType.fromToken("HSC"))
        assertNull(PeqFilterType.fromToken("notch"))

        assertEquals(EqMode.PARAMETRIC, EqMode.fromId("parametric"))
        assertEquals(EqMode.GRAPHIC, EqMode.fromId("unknown"))

        val clamped = PeqBand("c", PeqFilterType.PEAK, freqHz = 5f, gainDb = 30f, q = 50f).normalized()
        assertEquals(ParametricEq.MIN_FREQ_HZ, clamped.freqHz, 0.01f)
        assertEquals(ParametricEq.MAX_GAIN_DB, clamped.gainDb, 0.01f)
        assertEquals(ParametricEq.MAX_Q, clamped.q, 0.01f)

        val roundTripFreq = ParametricEq.normalizedToFreq(ParametricEq.freqToNormalized(1000f))
        assertEquals(1000f, roundTripFreq, 50f)

        val roundTripQ = ParametricEq.normalizedToQ(ParametricEq.qToNormalized(2.5f))
        assertEquals(2.5f, roundTripQ, 0.05f)

        assertEquals("250 Hz", ParametricEq.formatFreq(250f))
        assertEquals("2.40 kHz", ParametricEq.formatFreq(2400f))
        assertEquals("12.5 kHz", ParametricEq.formatFreq(12500f))
    }

    @Test
    fun autoEqParserHandlesErrorsSkippedLinesAndMaxBandsCap() {
        val empty = AutoEqParser.parse("   ") as AutoEqImportResult.Error
        assertEquals(AutoEqErrorReason.EMPTY, empty.reason)

        val badGraphic = AutoEqParser.parse("GraphicEQ: invalid data") as AutoEqImportResult.Error
        assertEquals(AutoEqErrorReason.INVALID_GRAPHIC_EQ, badGraphic.reason)

        val lines = buildString {
            appendLine("// comment")
            appendLine("Unrelated text line")
            for (i in 1..20) {
                appendLine("Filter $i: ON PK Fc ${50 + i * 100} Hz Gain 1.0 dB Q 1.41")
            }
        }
        val parsed = AutoEqParser.parse(lines) as AutoEqImportResult.Parametric
        assertEquals(ParametricEq.MAX_BANDS, parsed.bands.size)
        // 1 unrelated line + 4 overflow bands beyond 16 = 5 skipped
        assertEquals(5, parsed.skippedLines)
    }
}
