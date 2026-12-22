package com.svanar.control

import com.svanar.control.bluetooth.SvanarBleEvent
import com.svanar.control.bluetooth.SvanarProtocol
import com.svanar.control.data.ListeningMode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SvanarProtocolTest {

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.replace("-", "").replace(" ", "")
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    @Test
    fun decodesCapturedListeningModeFrames() {
        val hifi = hexToBytes("FE-06-00-00-02-00-00-0F-5F")
        val anc = hexToBytes("FE-06-00-00-02-01-00-3C-6E")
        val transparency = hexToBytes("FE-06-00-00-02-02-00-69-3D")

        assertEquals(
            SvanarBleEvent.ListeningModeChanged(ListeningMode.HIFI),
            SvanarProtocol.parseNotification(hifi)
        )
        assertEquals(
            SvanarBleEvent.ListeningModeChanged(ListeningMode.ANC),
            SvanarProtocol.parseNotification(anc)
        )
        assertEquals(
            SvanarBleEvent.ListeningModeChanged(ListeningMode.TRANSPARENCY),
            SvanarProtocol.parseNotification(transparency)
        )
    }

    @Test
    fun rejectsCorruptedCrcAndBuildsExactFrames() {
        val corrupted = hexToBytes("FE-06-00-00-02-01-00-3C-6F")
        assertNull(SvanarProtocol.parseNotification(corrupted))

        assertArrayEquals(
            hexToBytes("FE-06-00-00-02-00-00-0F-5F"),
            SvanarProtocol.buildModeFrame(ListeningMode.HIFI)
        )
        assertArrayEquals(
            hexToBytes("FE-06-00-00-02-01-00-3C-6E"),
            SvanarProtocol.buildModeFrame(ListeningMode.ANC)
        )
        assertArrayEquals(
            hexToBytes("FE-06-00-00-02-02-00-69-3D"),
            SvanarProtocol.buildModeFrame(ListeningMode.TRANSPARENCY)
        )
    }
}
