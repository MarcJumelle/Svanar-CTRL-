package com.svanar.control.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.svanar.control.R
import com.svanar.control.data.ListeningMode
import com.svanar.control.ui.AppLocaleManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BluetoothCodecInfo(
    val codecName: String? = null,
    val sampleRateLabel: String? = null,
    val bitDepthLabel: String? = null,
    val channelModeLabel: String? = null,
    val bitrateLabel: String? = null
) {
    val hasAnyInfo: Boolean
        get() = codecName != null || sampleRateLabel != null || bitDepthLabel != null || bitrateLabel != null
}

data class BluetoothStatus(
    val hasPermission: Boolean = false,
    val isConnected: Boolean = false,
    val isSvanar: Boolean = false,
    val deviceName: String? = null,
    val batteryPercent: Int? = null,
    val leftBatteryPercent: Int? = null,
    val rightBatteryPercent: Int? = null,
    val caseBatteryPercent: Int? = null,
    val bleModeSynced: Boolean = false,
    val bleControlReady: Boolean = false,
    val bleListeningMode: ListeningMode? = null,
    val codecInfo: BluetoothCodecInfo = BluetoothCodecInfo()
)

/**
 * Monitors Bluetooth A2DP connection state, reads HFP / untethered metadata batteries
 * and inspects the active A2DP codec status via safe reflection.
 */
class SvanarBluetoothMonitor(private val context: Context) {
    private val _status = MutableStateFlow(BluetoothStatus(hasPermission = hasBluetoothPermission()))
    val status: StateFlow<BluetoothStatus> = _status.asStateFlow()

    private var a2dpProxy: BluetoothA2dp? = null
    private var bleGatt: BluetoothGatt? = null
    private var bleWriteChar: BluetoothGattCharacteristic? = null
    private var bleConnectedAddress: String? = null
    private var receiverRegistered = false

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && hasBluetoothPermission()) {
                try {
                    gatt.discoverServices()
                } catch (e: SecurityException) {
                    Log.w(TAG, "Unable to discover GATT services: ${e.message}")
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                if (bleGatt == gatt) {
                    closeBleGatt()
                    _status.value = _status.value.copy(
                        bleModeSynced = false,
                        bleControlReady = false
                    )
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS || !hasBluetoothPermission()) return
            val service = gatt.getService(SvanarProtocol.SERVICE_CONTROL) ?: return
            val writeChar = service.getCharacteristic(SvanarProtocol.CHAR_WRITE)
            val notifyChar = service.getCharacteristic(SvanarProtocol.CHAR_NOTIFY)
            bleWriteChar = writeChar
            var notifyOk = false
            if (notifyChar != null) {
                try {
                    gatt.setCharacteristicNotification(notifyChar, true)
                    val cccd = notifyChar.getDescriptor(SvanarProtocol.DESCRIPTOR_CCCD)
                    if (cccd != null) {
                        writeDescriptorCompat(gatt, cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                        notifyOk = true
                    }
                } catch (e: SecurityException) {
                    Log.w(TAG, "Unable to enable 0xFF99 notifications: ${e.message}")
                }
            }
            _status.value = _status.value.copy(
                bleModeSynced = notifyOk,
                bleControlReady = writeChar != null
            )
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
                characteristic.uuid == SvanarProtocol.CHAR_NOTIFY
            ) {
                @Suppress("DEPRECATION")
                handleBlePayload(characteristic.value)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (characteristic.uuid == SvanarProtocol.CHAR_NOTIFY) {
                handleBlePayload(value)
            }
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED,
                ACTION_CODEC_CONFIG_CHANGED -> refreshConnectedDevices()

                ACTION_BATTERY_LEVEL_CHANGED -> {
                    val device = getDeviceExtra(intent)
                    val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                    if (level in 0..100 && matchesActiveDevice(device)) {
                        _status.value = _status.value.copy(batteryPercent = level)
                    }
                }
            }
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile == BluetoothProfile.A2DP && proxy is BluetoothA2dp) {
                a2dpProxy = proxy
                refreshConnectedDevices()
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.A2DP) {
                a2dpProxy = null
            }
        }
    }

    fun start() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(ACTION_BATTERY_LEVEL_CHANGED)
                addAction(ACTION_CODEC_CONFIG_CHANGED)
            }
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            receiverRegistered = true
        }
        refresh()
    }

    fun stop() {
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
            receiverRegistered = false
        }
        closeBleGatt()
        val adapter = getAdapter()
        if (adapter != null && a2dpProxy != null) {
            try {
                adapter.closeProfileProxy(BluetoothProfile.A2DP, a2dpProxy)
            } catch (_: Exception) {
                // Ignore shutdown failure
            }
            a2dpProxy = null
        }
    }

    fun refresh() {
        val granted = hasBluetoothPermission()
        if (!granted) {
            _status.value = BluetoothStatus(hasPermission = false)
            return
        }
        val adapter = getAdapter() ?: return
        if (a2dpProxy == null) {
            try {
                adapter.getProfileProxy(context, profileListener, BluetoothProfile.A2DP)
            } catch (e: SecurityException) {
                Log.w(TAG, "Missing Bluetooth permission: ${e.message}")
            }
        }
        refreshConnectedDevices()
    }

    @SuppressLint("MissingPermission")
    private fun refreshConnectedDevices() {
        if (!hasBluetoothPermission()) {
            _status.value = BluetoothStatus(hasPermission = false)
            return
        }
        val proxy = a2dpProxy
        val connected = try {
            proxy?.connectedDevices.orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }

        val svanar = connected.firstOrNull { safeName(it)?.contains("svanar", ignoreCase = true) == true }
        val target = svanar ?: connected.firstOrNull()
        if (target == null) {
            closeBleGatt()
            _status.value = BluetoothStatus(hasPermission = true, isConnected = false)
            return
        }

        if (svanar != null) {
            ensureBleListenerConnected(svanar)
        } else {
            closeBleGatt()
        }

        val name = safeName(target)
        val current = _status.value
        _status.value = BluetoothStatus(
            hasPermission = true,
            isConnected = true,
            isSvanar = svanar != null,
            deviceName = name ?: AppLocaleManager.localizedContext(context).getString(R.string.unknown_bluetooth_device),
            batteryPercent = readBatteryLevel(target),
            leftBatteryPercent = readMetadataBattery(target, METADATA_UNTETHERED_LEFT_BATTERY),
            rightBatteryPercent = readMetadataBattery(target, METADATA_UNTETHERED_RIGHT_BATTERY),
            caseBatteryPercent = readMetadataBattery(target, METADATA_UNTETHERED_CASE_BATTERY),
            bleModeSynced = if (svanar != null) current.bleModeSynced else false,
            bleControlReady = if (svanar != null) current.bleControlReady else false,
            bleListeningMode = if (svanar != null) current.bleListeningMode else null,
            codecInfo = proxy?.let { readCodecInfo(it, target) } ?: BluetoothCodecInfo()
        )
    }

    /**
     * Sends a verified 9-byte Hi-Fi / ANC / Transparency command over BLE 0xFF88.
     */
    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun sendListeningMode(mode: ListeningMode): Boolean {
        if (!hasBluetoothPermission()) return false
        val gatt = bleGatt ?: return false
        val writeChar = bleWriteChar ?: return false
        val payload = SvanarProtocol.buildModeFrame(mode)
        return try {
            val sent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(
                    writeChar,
                    payload,
                    BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                ) == BluetoothStatusCodes.SUCCESS
            } else {
                writeChar.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                writeChar.value = payload
                gatt.writeCharacteristic(writeChar)
            }
            if (sent) {
                _status.value = _status.value.copy(bleListeningMode = mode)
            }
            sent
        } catch (e: Exception) {
            Log.w(TAG, "Unable to send listening mode over BLE: ${e.message}")
            false
        }
    }

    private fun handleBlePayload(bytes: ByteArray?) {
        if (bytes == null) return
        when (val event = SvanarProtocol.parseNotification(bytes)) {
            is SvanarBleEvent.ListeningModeChanged -> {
                _status.value = _status.value.copy(
                    bleModeSynced = true,
                    bleListeningMode = event.mode
                )
            }

            null -> Unit
        }
    }

    @SuppressLint("MissingPermission")
    private fun ensureBleListenerConnected(a2dpDevice: BluetoothDevice) {
        if (!hasBluetoothPermission()) return
        val candidate = findBleSvanarDevice(a2dpDevice)
        val address = candidate.address ?: return
        if (bleGatt != null && bleConnectedAddress == address) return

        closeBleGatt()
        bleConnectedAddress = address
        bleGatt = try {
            candidate.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to open BLE GATT connection: ${e.message}")
            bleConnectedAddress = null
            null
        }
    }

    @SuppressLint("MissingPermission")
    private fun findBleSvanarDevice(fallback: BluetoothDevice): BluetoothDevice {
        val bonded = try {
            getAdapter()?.bondedDevices.orEmpty()
        } catch (_: SecurityException) {
            emptySet()
        }
        return bonded.firstOrNull { device ->
            val devName = safeName(device).orEmpty()
            val isLe = try {
                device.type == BluetoothDevice.DEVICE_TYPE_LE ||
                    device.type == BluetoothDevice.DEVICE_TYPE_DUAL
            } catch (_: SecurityException) {
                false
            }
            isLe && (devName.equals("HIFIMAN", ignoreCase = true) || devName.contains("svanar", ignoreCase = true))
        } ?: fallback
    }

    @SuppressLint("MissingPermission")
    private fun closeBleGatt() {
        val gatt = bleGatt ?: return
        bleGatt = null
        bleWriteChar = null
        bleConnectedAddress = null
        try {
            gatt.disconnect()
            gatt.close()
        } catch (_: Exception) {
            // Ignore shutdown failure
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun writeDescriptorCompat(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        value: ByteArray
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, value)
        } else {
            descriptor.value = value
            gatt.writeDescriptor(descriptor)
        }
    }

    @SuppressLint("MissingPermission")
    private fun safeName(device: BluetoothDevice): String? {
        return try {
            device.name
        } catch (_: SecurityException) {
            null
        }
    }

    private fun readBatteryLevel(device: BluetoothDevice): Int? {
        return try {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val level = method.invoke(device) as? Int ?: -1
            level.takeIf { it in 0..100 }
        } catch (_: Exception) {
            null
        }
    }

    private fun readMetadataBattery(device: BluetoothDevice, key: Int): Int? {
        return try {
            val method = device.javaClass.getMethod("getMetadata", Int::class.javaPrimitiveType)
            val bytes = method.invoke(device, key) as? ByteArray ?: return null
            val parsed = bytes.decodeToString().trim().toIntOrNull()
            parsed?.takeIf { it in 0..100 }
        } catch (_: Exception) {
            null
        }
    }

    private fun readCodecInfo(proxy: BluetoothA2dp, device: BluetoothDevice): BluetoothCodecInfo {
        return try {
            val getStatusMethod = proxy.javaClass.getMethod("getCodecStatus", BluetoothDevice::class.java)
            val codecStatus = getStatusMethod.invoke(proxy, device) ?: return BluetoothCodecInfo()
            val getConfigMethod = codecStatus.javaClass.getMethod("getCodecConfig")
            val config = getConfigMethod.invoke(codecStatus) ?: return BluetoothCodecInfo()

            val codecType = (config.javaClass.getMethod("getCodecType").invoke(config) as? Int) ?: -1
            val sampleRate = (config.javaClass.getMethod("getSampleRate").invoke(config) as? Int) ?: 0
            val bitsPerSample = (config.javaClass.getMethod("getBitsPerSample").invoke(config) as? Int) ?: 0
            val channelMode = (config.javaClass.getMethod("getChannelMode").invoke(config) as? Int) ?: 0
            val specific1 = (config.javaClass.getMethod("getCodecSpecific1").invoke(config) as? Long) ?: 0L

            val codecName = decodeCodecType(codecType)
            val bitrateLabel = when (codecType) {
                CODEC_TYPE_LDAC -> decodeLdacQuality(specific1)
                CODEC_TYPE_AAC -> "~256 kbps (typique)"
                CODEC_TYPE_SBC -> "~328 kbps (typique)"
                else -> null
            }

            BluetoothCodecInfo(
                codecName = codecName,
                sampleRateLabel = decodeSampleRate(sampleRate),
                bitDepthLabel = decodeBitsPerSample(bitsPerSample),
                channelModeLabel = decodeChannelMode(channelMode),
                bitrateLabel = bitrateLabel
            )
        } catch (_: Exception) {
            BluetoothCodecInfo()
        }
    }

    private fun decodeCodecType(type: Int): String? = when (type) {
        CODEC_TYPE_SBC -> "SBC"
        CODEC_TYPE_AAC -> "AAC"
        CODEC_TYPE_APTX -> "aptX"
        CODEC_TYPE_APTX_HD -> "aptX HD"
        CODEC_TYPE_LDAC -> "LDAC"
        CODEC_TYPE_LC3 -> "LC3"
        else -> null
    }

    private fun decodeSampleRate(rate: Int): String? = when (rate) {
        SAMPLE_RATE_44100 -> "44,1 kHz"
        SAMPLE_RATE_48000 -> "48 kHz"
        SAMPLE_RATE_88200 -> "88,2 kHz"
        SAMPLE_RATE_96000 -> "96 kHz"
        SAMPLE_RATE_176400 -> "176,4 kHz"
        SAMPLE_RATE_192000 -> "192 kHz"
        else -> null
    }

    private fun decodeBitsPerSample(bits: Int): String? = when (bits) {
        BITS_16 -> "16 bits"
        BITS_24 -> "24 bits"
        BITS_32 -> "32 bits"
        else -> null
    }

    private fun decodeChannelMode(mode: Int): String? = when (mode) {
        CHANNEL_MONO -> "Mono"
        CHANNEL_STEREO -> "Stéréo"
        else -> null
    }

    private fun decodeLdacQuality(specific1: Long): String? = when (specific1) {
        1000L -> "990 / 909 kbps (Qualité audio)"
        1001L -> "660 / 606 kbps (Équilibré)"
        1002L -> "330 / 303 kbps (Connexion stable)"
        1003L -> "Adaptatif (Meilleur effort)"
        else -> "Débit adaptatif"
    }

    private fun matchesActiveDevice(device: BluetoothDevice?): Boolean {
        val currentName = _status.value.deviceName ?: return true
        val incomingName = device?.let { safeName(it) } ?: return true
        return currentName == incomingName
    }

    private fun getAdapter(): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @Suppress("DEPRECATION")
    private fun getDeviceExtra(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    companion object {
        private const val TAG = "SvanarBluetoothMonitor"
        private const val ACTION_BATTERY_LEVEL_CHANGED =
            "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
        private const val ACTION_CODEC_CONFIG_CHANGED =
            "android.bluetooth.a2dp.profile.action.CODEC_CONFIG_CHANGED"

        // BluetoothDevice untethered metadata keys (Android API 29+)
        private const val METADATA_UNTETHERED_LEFT_BATTERY = 10
        private const val METADATA_UNTETHERED_RIGHT_BATTERY = 11
        private const val METADATA_UNTETHERED_CASE_BATTERY = 12

        // BluetoothCodecConfig constants
        private const val CODEC_TYPE_SBC = 0
        private const val CODEC_TYPE_AAC = 1
        private const val CODEC_TYPE_APTX = 2
        private const val CODEC_TYPE_APTX_HD = 3
        private const val CODEC_TYPE_LDAC = 4
        private const val CODEC_TYPE_LC3 = 5

        private const val SAMPLE_RATE_44100 = 1
        private const val SAMPLE_RATE_48000 = 2
        private const val SAMPLE_RATE_88200 = 4
        private const val SAMPLE_RATE_96000 = 8
        private const val SAMPLE_RATE_176400 = 16
        private const val SAMPLE_RATE_192000 = 32

        private const val BITS_16 = 1
        private const val BITS_24 = 2
        private const val BITS_32 = 4

        private const val CHANNEL_MONO = 1
        private const val CHANNEL_STEREO = 2
    }
}
