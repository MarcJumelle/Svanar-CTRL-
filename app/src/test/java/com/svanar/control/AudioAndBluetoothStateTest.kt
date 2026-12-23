package com.svanar.control

import com.svanar.control.audio.AudioEngineState
import com.svanar.control.audio.MediaPlaybackState
import com.svanar.control.audio.VolumeState
import com.svanar.control.bluetooth.BluetoothCodecInfo
import com.svanar.control.bluetooth.BluetoothStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioAndBluetoothStateTest {

    @Test
    fun volumeStateComputesAndClampsPercent() {
        assertEquals(0, VolumeState(current = 0, max = 15).percent)
        assertEquals(53, VolumeState(current = 8, max = 15).percent)
        assertEquals(100, VolumeState(current = 15, max = 15).percent)
        assertEquals(100, VolumeState(current = 20, max = 15).percent)
        assertEquals(0, VolumeState(current = 5, max = 0).percent)
        assertFalse(VolumeState().isMuted)
    }

    @Test
    fun mediaPlaybackSummaryFormatsAvailableMetadata() {
        assertEquals(
            "Wonder Boy · Huntertones",
            MediaPlaybackState(isPlaying = true, title = "Wonder Boy", artist = "Huntertones", appName = "YouTube Music").summaryLine
        )
        assertEquals(
            "Wonder Boy",
            MediaPlaybackState(isPlaying = true, title = "Wonder Boy", artist = " ", appName = "YouTube Music").summaryLine
        )
        assertEquals(
            "Qobuz",
            MediaPlaybackState(isPlaying = false, title = "", artist = "", appName = "Qobuz").summaryLine
        )
        assertNull(MediaPlaybackState(isPlaying = false, title = " ", artist = null, appName = "").summaryLine)
    }

    @Test
    fun audioEngineAndBluetoothStatesHaveCleanDefaults() {
        val audio = AudioEngineState()
        assertFalse(audio.isRunning)
        assertTrue(audio.attachedAppNames.isEmpty())
        assertNull(audio.lastError)

        val emptyCodec = BluetoothCodecInfo()
        assertFalse(emptyCodec.hasAnyInfo)
        assertTrue(BluetoothCodecInfo(codecName = "LDAC").hasAnyInfo)
        assertTrue(BluetoothCodecInfo(sampleRateLabel = "96 kHz").hasAnyInfo)
        assertTrue(BluetoothCodecInfo(bitDepthLabel = "24 bits").hasAnyInfo)
        assertTrue(BluetoothCodecInfo(bitrateLabel = "990 kbps").hasAnyInfo)

        val bt = BluetoothStatus()
        assertFalse(bt.hasPermission)
        assertFalse(bt.isConnected)
        assertFalse(bt.isSvanar)
        assertFalse(bt.bleModeSynced)
        assertFalse(bt.bleControlReady)
        assertNull(bt.bleListeningMode)
    }
}
