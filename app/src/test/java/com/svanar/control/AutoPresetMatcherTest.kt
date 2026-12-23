package com.svanar.control

import com.svanar.control.data.AutoPresetMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoPresetMatcherTest {

    @Test
    fun matchesPlayingAppCaseInsensitively() {
        val rules = mapOf("YouTube Music" to "bass-warm", "TIDAL" to "neutral")
        val available = setOf("neutral", "bass-warm", "vocal-studio")

        assertEquals(
            "youtube music" to "bass-warm",
            AutoPresetMatcher.resolvePresetId(listOf("youtube music"), rules, available)
        )
        assertEquals(
            "TIDAL" to "neutral",
            AutoPresetMatcher.resolvePresetId(listOf("TIDAL"), rules, available)
        )
    }

    @Test
    fun returnsNullWhenNoRuleOrPresetMissing() {
        val rules = mapOf("Spotify" to "deleted-custom")
        val available = setOf("neutral", "bass-warm")

        assertNull(AutoPresetMatcher.resolvePresetId(listOf("Spotify"), rules, available))
        assertNull(AutoPresetMatcher.resolvePresetId(listOf("Deezer"), rules, available))
        assertNull(AutoPresetMatcher.resolvePresetId(emptyList(), rules, available))
    }

    @Test
    fun selectsFirstMatchingPlayingAppInOrder() {
        val rules = mapOf("Spotify" to "vocal-studio", "Qobuz" to "neutral")
        val available = setOf("neutral", "vocal-studio")

        assertEquals(
            "Qobuz" to "neutral",
            AutoPresetMatcher.resolvePresetId(listOf("Deezer", "Qobuz", "Spotify"), rules, available)
        )
    }
}
