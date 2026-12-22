package com.svanar.control.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BluetoothStatus(
    val hasPermission: Boolean = false,
    val isConnected: Boolean = false,
    val isSvanar: Boolean = false,
    val deviceName: String? = null,
    val batteryPercent: Int? = null
)

/**
 * Monitors Bluetooth A2DP connection state and reads the real HFP battery percentage reported by Android.
 */
class SvanarBluetoothMonitor(private val context: Context) {
    private val _status = MutableStateFlow(BluetoothStatus(hasPermission = hasBluetoothPermission()))
    val status: StateFlow<BluetoothStatus> = _status.asStateFlow()

    private var a2dpProxy: BluetoothA2dp? = null
    private var receiverRegistered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> refreshConnectedDevices()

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
            _status.value = BluetoothStatus(hasPermission = true, isConnected = false)
            return
        }

        val name = safeName(target)
        val battery = readBatteryLevel(target)
        _status.value = BluetoothStatus(
            hasPermission = true,
            isConnected = true,
            isSvanar = svanar != null,
            deviceName = name ?: "Périphérique audio Bluetooth",
            batteryPercent = battery
        )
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
    }
}
