package com.svanar.control

import com.svanar.control.data.AutoEqImportResult
import com.svanar.control.data.AutoEqParser
import com.svanar.control.data.ParametricEq
import com.svanar.control.data.PeqBand
import com.svanar.control.data.PeqFilterType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    }
}
