package com.svanar.control

import com.svanar.control.audio.AppLabelResolver
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLabelResolverTest {

    @Test
    fun formatFallbackProducesReadableNames() {
        assertEquals("Tidal", AppLabelResolver.formatFallback("com.aspiro.tidal"))
        assertEquals("Youtube Music", AppLabelResolver.formatFallback("com.google.android.apps.youtube.music"))
        assertEquals("Spotify Music", AppLabelResolver.formatFallback("com.spotify.music"))
        assertEquals("My Player", AppLabelResolver.formatFallback("org.example.my_player"))
        assertEquals("Qobuz", AppLabelResolver.formatFallback("com.qobuz.music"))
        assertEquals("Apple Music", AppLabelResolver.formatFallback("com.apple.android.music"))
        assertEquals("Poweramp", AppLabelResolver.formatFallback("com.maxmpz.audioplayer"))
        assertEquals("Neutron Player", AppLabelResolver.formatFallback("com.neutroncode.mp"))
        assertEquals("", AppLabelResolver.formatFallback(""))
        assertEquals("", AppLabelResolver.formatFallback("   "))
    }
}
