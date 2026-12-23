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

    @Test
    fun validatesCrcStandardVectorAndUuids() {
        val checkBytes = "123456789".encodeToByteArray()
        assertEquals(0x29B1, SvanarProtocol.crc16CcittFalse(checkBytes))

        assertEquals("0000ff77-0000-1000-8000-00805f9b34fb", SvanarProtocol.SERVICE_CONTROL.toString())
        assertEquals("0000ff88-0000-1000-8000-00805f9b34fb", SvanarProtocol.CHAR_WRITE.toString())
        assertEquals("0000ff99-0000-1000-8000-00805f9b34fb", SvanarProtocol.CHAR_NOTIFY.toString())
        assertEquals("00002902-0000-1000-8000-00805f9b34fb", SvanarProtocol.DESCRIPTOR_CCCD.toString())
    }

    @Test
    fun ignoresMalformedOrUnsupportedBleNotifications() {
        assertNull(SvanarProtocol.parseNotification(byteArrayOf()))
        assertNull(SvanarProtocol.parseNotification(hexToBytes("FE-06-00-00-02-00")))
        assertNull(SvanarProtocol.parseNotification(hexToBytes("AA-06-00-00-02-00-00-0F-5F")))
        assertEquals(false, SvanarProtocol.hasValidCrc(byteArrayOf(0x01, 0x02, 0x03)))

        // Valid CRC but unknown mode byte (0x03)
        val unknownModePayload = hexToBytes("FE-06-00-00-02-03-00")
        val crc = SvanarProtocol.crc16CcittFalse(unknownModePayload)
        val frame = unknownModePayload + byteArrayOf(((crc shr 8) and 0xFF).toByte(), (crc and 0xFF).toByte())
        assertNull(SvanarProtocol.parseNotification(frame))
    }
}
