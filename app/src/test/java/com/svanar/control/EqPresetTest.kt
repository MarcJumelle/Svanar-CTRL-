package com.svanar.control

import com.svanar.control.data.EqPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqPresetTest {

    @Test
    fun builtinPresetsHaveTenBandsAndValidBounds() {
        assertTrue(EqPreset.BUILTIN.isNotEmpty())
        EqPreset.BUILTIN.forEach { preset ->
            assertEquals(EqPreset.EQ_FREQUENCIES.size, preset.gains.size)
            preset.gains.forEach { gain ->
                assertTrue(gain in EqPreset.MIN_GAIN_DB..EqPreset.MAX_GAIN_DB)
            }
            assertTrue(preset.preampDb in EqPreset.MIN_PREAMP_DB..EqPreset.MAX_PREAMP_DB)
        }
    }

    @Test
    fun graphicEqExportMatchesWaveletFormat() {
        val neutral = EqPreset.BUILTIN.first { it.id == "neutral" }
        assertEquals(
            "GraphicEQ: 32 0.0; 64 0.0; 125 0.0; 250 0.0; 500 0.0; " +
                "1000 0.0; 2000 0.0; 4000 0.0; 8000 0.0; 16000 0.0",
            neutral.toGraphicEqString()
        )
    }

    @Test
    fun graphicEqClampsExtremeValues() {
        val extreme = EqPreset(
            id = "extreme",
            name = "Extreme",
            description = "",
            gains = listOf(20f, -20f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 3.5f)
        )
        val exported = extreme.toGraphicEqString()
        assertTrue(exported.contains("32 12.0"))
        assertTrue(exported.contains("64 -12.0"))
        assertTrue(exported.contains("16000 3.5"))
    }
}
