package com.svanar.control.bluetooth

import com.svanar.control.data.ListeningMode
import java.util.UUID

sealed interface SvanarBleEvent {
    data class ListeningModeChanged(val mode: ListeningMode) : SvanarBleEvent
}

/**
 * Pure Kotlin decoder/encoder for the HIFIMAN Svanar Wireless (1st gen)
 * BLE GATT vendor control service (0xFF77).
 *
 * Frame layout (9 bytes, verified on hardware):
 *   [0]    0xFE (header)
 *   [1]    0x06 (length)
 *   [2..3] 0x00, 0x00
 *   [4]    0x02 (listening mode opcode)
 *   [5]    mode: 0x00 = Hi-Fi, 0x01 = ANC, 0x02 = Transparency
 *   [6]    0x00
 *   [7..8] CRC-16/CCITT-FALSE (poly 0x1021, init 0xFFFF, big-endian) over bytes [0..6]
 */
object SvanarProtocol {
    val SERVICE_CONTROL: UUID = UUID.fromString("0000ff77-0000-1000-8000-00805f9b34fb")
    val CHAR_WRITE: UUID = UUID.fromString("0000ff88-0000-1000-8000-00805f9b34fb")
    val CHAR_NOTIFY: UUID = UUID.fromString("0000ff99-0000-1000-8000-00805f9b34fb")
    val DESCRIPTOR_CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private const val HEADER_BYTE: Byte = 0xFE.toByte()
    private const val OPCODE_MODE: Byte = 0x02
    private const val MODE_FRAME_LENGTH = 9

    fun crc16CcittFalse(data: ByteArray, offset: Int = 0, length: Int = data.size - offset): Int {
        var crc = 0xFFFF
        for (i in offset until (offset + length)) {
            crc = crc xor ((data[i].toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc
    }

    fun hasValidCrc(frame: ByteArray): Boolean {
        if (frame.size < 4) return false
        val expected = crc16CcittFalse(frame, 0, frame.size - 2)
        val actual = ((frame[frame.size - 2].toInt() and 0xFF) shl 8) or
            (frame[frame.size - 1].toInt() and 0xFF)
        return expected == actual
    }

    fun parseNotification(frame: ByteArray): SvanarBleEvent? {
        if (frame.size != MODE_FRAME_LENGTH) return null
        if (frame[0] != HEADER_BYTE) return null
        if (!hasValidCrc(frame)) return null

        val lengthByte = frame[1].toInt() and 0xFF
        val opcode = frame[4]
        if (lengthByte == 0x06 && opcode == OPCODE_MODE) {
            val mode = when (frame[5].toInt() and 0xFF) {
                0x00 -> ListeningMode.HIFI
                0x01 -> ListeningMode.ANC
                0x02 -> ListeningMode.TRANSPARENCY
                else -> return null
            }
            return SvanarBleEvent.ListeningModeChanged(mode)
        }
        return null
    }

    /**
     * Builds a CRC-protected 9-byte mode frame for BLE characteristic 0xFF88.
     * Verified on real hardware for Hi-Fi / ANC / Transparency switching.
     */
    fun buildModeFrame(mode: ListeningMode): ByteArray {
        val modeByte: Byte = when (mode) {
            ListeningMode.HIFI -> 0x00
            ListeningMode.ANC -> 0x01
            ListeningMode.TRANSPARENCY -> 0x02
        }
        val payload = byteArrayOf(
            HEADER_BYTE,
            0x06,
            0x00,
            0x00,
            OPCODE_MODE,
            modeByte,
            0x00
        )
        val crc = crc16CcittFalse(payload)
        return payload + byteArrayOf(
            ((crc shr 8) and 0xFF).toByte(),
            (crc and 0xFF).toByte()
        )
    }
}
