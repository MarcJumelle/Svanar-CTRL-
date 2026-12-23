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
        assertEquals("Qobuz Music", AppLabelResolver.formatFallback("com.qobuz.music"))
        assertEquals("My Player", AppLabelResolver.formatFallback("org.example.my_player"))
        assertEquals("Audio Player", AppLabelResolver.formatFallback("com.example.audio-player"))
        assertEquals("Music", AppLabelResolver.formatFallback("com.google.android.music"))
        assertEquals("Music", AppLabelResolver.formatFallback("music"))
        assertEquals("", AppLabelResolver.formatFallback(""))
        assertEquals("", AppLabelResolver.formatFallback("   "))
    }
}
