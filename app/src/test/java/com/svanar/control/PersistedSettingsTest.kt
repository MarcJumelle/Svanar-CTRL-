package com.svanar.control

import com.svanar.control.data.EqMode
import com.svanar.control.data.EqPreset
import com.svanar.control.data.ListeningMode
import com.svanar.control.data.ParametricEq
import com.svanar.control.data.PersistedSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersistedSettingsTest {

    @Test
    fun defaultsMatchExpectedAppBaseline() {
        val defaults = PersistedSettings()

        assertEquals(EqPreset.EQ_FREQUENCIES.size, defaults.gains.size)
        assertTrue(defaults.gains.all { it == 0f })
        assertEquals(0f, defaults.preampDb, 0.001f)
        assertEquals(EqMode.GRAPHIC, defaults.eqMode)
        assertEquals(ParametricEq.defaultBands().size, defaults.peqBands.size)
        assertFalse(defaults.bypass)
        assertTrue(defaults.eqServiceEnabled)
        assertTrue(defaults.autoEnableOnSvanar)
        assertEquals("neutral", defaults.activePresetId)
        assertEquals(ListeningMode.HIFI, defaults.listeningMode)
        assertEquals(100, defaults.manualBatteryPercent)
        assertNull(defaults.lastReportedBatteryPercent)
        assertTrue(defaults.batteryAlertsEnabled)
        assertEquals(20, defaults.batteryAlertThreshold)
        assertFalse(defaults.batteryAlertSent)
        assertEquals("", defaults.languageTag)
    }

    @Test
    fun allPresetsCombinesBuiltinsAndCustomPresets() {
        val custom = EqPreset(
            id = "custom-1",
            name = "My Svanar",
            description = "Custom curve",
            gains = List(EqPreset.EQ_FREQUENCIES.size) { 1f },
            isCustom = true
        )
        val settings = PersistedSettings(customPresets = listOf(custom))
        val all = settings.allPresets()

        assertEquals(EqPreset.BUILTIN.size + 1, all.size)
        assertTrue(all.contains(custom))
    }

    @Test
    fun activePresetNameResolvesGraphicAndParametricModes() {
        val custom = EqPreset(
            id = "custom-42",
            name = "Jazz Club",
            description = "",
            gains = List(EqPreset.EQ_FREQUENCIES.size) { 0f },
            isCustom = true
        )

        val builtin = PersistedSettings(eqMode = EqMode.GRAPHIC, activePresetId = "bass-warm")
        assertEquals("Basses chaudes", builtin.activePresetName())

        val customGraphic = PersistedSettings(
            eqMode = EqMode.GRAPHIC,
            activePresetId = "custom-42",
            customPresets = listOf(custom)
        )
        assertEquals("Jazz Club", customGraphic.activePresetName())

        val unknownGraphic = PersistedSettings(eqMode = EqMode.GRAPHIC, activePresetId = "custom")
        assertEquals("Personnalisé", unknownGraphic.activePresetName())

        val peqNamed = PersistedSettings(eqMode = EqMode.PARAMETRIC, peqProfileName = "Harman 2024")
        assertEquals("Harman 2024", peqNamed.activePresetName())

        val peqBlank = PersistedSettings(eqMode = EqMode.PARAMETRIC, peqProfileName = "   ")
        assertEquals("PEQ personnalisé", peqBlank.activePresetName())
    }
}
