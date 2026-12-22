package com.svanar.control.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.svanar.control.audio.AudioEngineState
import com.svanar.control.audio.SvanarAudioService
import com.svanar.control.audio.SvanarMediaListenerService
import com.svanar.control.bluetooth.BluetoothStatus
import com.svanar.control.bluetooth.SvanarBluetoothMonitor
import com.svanar.control.data.EqPreset
import com.svanar.control.data.ListeningMode
import com.svanar.control.data.PersistedSettings
import com.svanar.control.data.SvanarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = SvanarRepository(appContext)
    private val bluetoothMonitor = SvanarBluetoothMonitor(appContext)

    private val _settings = MutableStateFlow(repository.load())
    val settings: StateFlow<PersistedSettings> = _settings.asStateFlow()

    val bluetoothStatus: StateFlow<BluetoothStatus> = bluetoothMonitor.status
    val audioState: StateFlow<AudioEngineState> = SvanarAudioService.state
    val playingApps: StateFlow<List<String>> = SvanarMediaListenerService.playingApps
    val mediaAccessGranted: StateFlow<Boolean> = SvanarMediaListenerService.listenerEnabled

    init {
        bluetoothMonitor.start()
        SvanarMediaListenerService.refreshSnapshot(appContext)
        if (_settings.value.eqServiceEnabled) {
            SvanarAudioService.startOrUpdate(appContext, SvanarAudioService.ACTION_START)
        }
        viewModelScope.launch {
            bluetoothMonitor.status.collect { bt ->
                if (bt.isSvanar && _settings.value.autoEnableOnSvanar && !_settings.value.eqServiceEnabled) {
                    setEqServiceEnabled(true)
                }
            }
        }
    }

    override fun onCleared() {
        bluetoothMonitor.stop()
        super.onCleared()
    }

    fun refreshBluetooth() {
        bluetoothMonitor.refresh()
        SvanarMediaListenerService.refreshSnapshot(appContext)
    }

    fun refreshMediaAccess() {
        SvanarMediaListenerService.refreshSnapshot(appContext)
    }

    fun allPresets(): List<EqPreset> = EqPreset.BUILTIN + _settings.value.customPresets

    fun activePresetName(): String {
        val id = _settings.value.activePresetId
        return allPresets().firstOrNull { it.id == id }?.name ?: "Personnalisé"
    }

    fun setListeningMode(mode: ListeningMode) {
        updateSettings { copy(listeningMode = mode) }
    }

    fun setManualBattery(percent: Int) {
        updateSettings { copy(manualBatteryPercent = percent.coerceIn(0, 100)) }
    }

    fun rechargeFromCase() {
        updateSettings {
            copy(
                manualBatteryPercent = 100,
                caseChargesRemaining = (caseChargesRemaining - 1).coerceAtLeast(0)
            )
        }
    }

    fun resetCaseFull() {
        updateSettings { copy(manualBatteryPercent = 100, caseChargesRemaining = 3) }
    }

    fun setEqServiceEnabled(enabled: Boolean) {
        updateSettings { copy(eqServiceEnabled = enabled) }
        if (enabled) {
            SvanarAudioService.startOrUpdate(appContext, SvanarAudioService.ACTION_START)
        } else {
            SvanarAudioService.stop(appContext)
        }
    }

    fun setAutoEnableOnSvanar(enabled: Boolean) {
        updateSettings { copy(autoEnableOnSvanar = enabled) }
    }

    fun setBypass(bypass: Boolean) {
        updateSettingsAndSyncAudio { copy(bypass = bypass) }
    }

    fun setBandGain(index: Int, gainDb: Float) {
        updateSettingsAndSyncAudio {
            val next = gains.toMutableList()
            if (index in next.indices) {
                next[index] = gainDb.coerceIn(EqPreset.MIN_GAIN_DB, EqPreset.MAX_GAIN_DB)
            }
            copy(gains = next, activePresetId = "custom")
        }
    }

    fun setPreamp(preampDb: Float) {
        updateSettingsAndSyncAudio {
            copy(preampDb = preampDb.coerceIn(EqPreset.MIN_PREAMP_DB, EqPreset.MAX_PREAMP_DB))
        }
    }

    fun applyPreset(preset: EqPreset) {
        updateSettingsAndSyncAudio {
            copy(
                gains = preset.gains,
                preampDb = preset.preampDb,
                activePresetId = preset.id,
                bypass = false
            )
        }
    }

    fun saveCustomPreset(rawName: String) {
        val name = rawName.trim().take(24)
        if (name.isEmpty()) return
        updateSettings {
            val preset = EqPreset(
                id = "custom-${System.currentTimeMillis()}",
                name = name,
                description = "Profil personnel enregistré.",
                gains = gains,
                preampDb = preampDb,
                isCustom = true
            )
            copy(
                customPresets = (listOf(preset) + customPresets).take(8),
                activePresetId = preset.id
            )
        }
    }

    fun deleteCustomPreset(id: String) {
        updateSettings {
            copy(
                customPresets = customPresets.filterNot { it.id == id },
                activePresetId = if (activePresetId == id) "custom" else activePresetId
            )
        }
    }

    fun copyWaveletExport(): String {
        val current = _settings.value
        val preset = EqPreset(
            id = current.activePresetId,
            name = activePresetName(),
            description = "",
            gains = current.gains,
            preampDb = current.preampDb
        )
        val text = preset.toGraphicEqString()
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Svanar GraphicEQ", text))
        return text
    }

    private fun updateSettings(transform: PersistedSettings.() -> PersistedSettings) {
        val next = _settings.value.transform()
        _settings.value = next
        repository.save(next)
    }

    private fun updateSettingsAndSyncAudio(transform: PersistedSettings.() -> PersistedSettings) {
        updateSettings(transform)
        if (_settings.value.eqServiceEnabled) {
            SvanarAudioService.startOrUpdate(appContext, SvanarAudioService.ACTION_UPDATE_SETTINGS)
        }
    }
}
