package com.svanar.control.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.svanar.control.R
import com.svanar.control.audio.AudioEngineState
import com.svanar.control.audio.MediaPlaybackState
import com.svanar.control.audio.SvanarAudioService
import com.svanar.control.audio.SvanarMediaListenerService
import com.svanar.control.audio.SvanarVolumeMonitor
import com.svanar.control.audio.VolumeState
import com.svanar.control.bluetooth.BatteryAlertEvaluator
import com.svanar.control.bluetooth.BatteryAlertNotifier
import com.svanar.control.bluetooth.BluetoothStatus
import com.svanar.control.bluetooth.SvanarBluetoothMonitor
import com.svanar.control.data.AutoEqImportResult
import com.svanar.control.data.AutoEqParser
import com.svanar.control.data.AutoPresetMatcher
import com.svanar.control.data.EqMode
import com.svanar.control.data.EqPreset
import com.svanar.control.data.ListeningMode
import com.svanar.control.data.ParametricEq
import com.svanar.control.data.PeqBand
import com.svanar.control.data.PeqFilterType
import com.svanar.control.data.PersistedSettings
import com.svanar.control.data.SvanarRepository
import com.svanar.control.quicksettings.SvanarTileService
import com.svanar.control.widget.SvanarWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = SvanarRepository(appContext)
    private val bluetoothMonitor = SvanarBluetoothMonitor(appContext)
    private val volumeMonitor = SvanarVolumeMonitor(appContext)

    private val _settings = MutableStateFlow(repository.load())
    val settings: StateFlow<PersistedSettings> = _settings.asStateFlow()

    val bluetoothStatus: StateFlow<BluetoothStatus> = bluetoothMonitor.status
    val audioState: StateFlow<AudioEngineState> = SvanarAudioService.state
    val playingApps: StateFlow<List<String>> = SvanarMediaListenerService.playingApps
    val mediaState: StateFlow<MediaPlaybackState> = SvanarMediaListenerService.mediaState
    val mediaAccessGranted: StateFlow<Boolean> = SvanarMediaListenerService.listenerEnabled
    val volumeState: StateFlow<VolumeState> = volumeMonitor.state

    private val _hasNotificationPermission = MutableStateFlow(
        BatteryAlertNotifier.hasNotificationPermission(appContext)
    )
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private var lastAutoMatchedApp: String? = null

    init {
        bluetoothMonitor.start()
        volumeMonitor.start()
        SvanarMediaListenerService.refreshSnapshot(appContext)
        if (_settings.value.eqServiceEnabled) {
            SvanarAudioService.startOrUpdate(appContext, SvanarAudioService.ACTION_START)
        }
        viewModelScope.launch {
            bluetoothMonitor.status.collect { bt ->
                if (bt.batteryPercent != _settings.value.lastReportedBatteryPercent) {
                    updateSettings { copy(lastReportedBatteryPercent = bt.batteryPercent) }
                    SvanarWidgetProvider.updateAll(appContext)
                }
                evaluateBatteryAlert(bt)
                val liveMode = bt.bleListeningMode
                if (liveMode != null && liveMode != _settings.value.listeningMode) {
                    updateSettings { copy(listeningMode = liveMode) }
                }
                if (bt.isSvanar && _settings.value.autoEnableOnSvanar && !_settings.value.eqServiceEnabled) {
                    setEqServiceEnabled(true)
                }
            }
        }
        viewModelScope.launch {
            SvanarMediaListenerService.playingApps.collect { apps ->
                recordKnownApps(apps)
                applyAutoPresetIfMatched(apps)
            }
        }
    }

    override fun onCleared() {
        bluetoothMonitor.stop()
        volumeMonitor.stop()
        super.onCleared()
    }

    fun reloadFromStorage() {
        _settings.value = repository.load()
        volumeMonitor.refresh()
        refreshNotificationPermission()
        SvanarMediaListenerService.refreshSnapshot(appContext)
    }

    fun refreshBluetooth() {
        bluetoothMonitor.refresh()
        SvanarMediaListenerService.refreshSnapshot(appContext)
    }

    fun refreshMediaAccess() {
        SvanarMediaListenerService.refreshSnapshot(appContext)
    }

    fun refreshNotificationPermission() {
        val granted = BatteryAlertNotifier.hasNotificationPermission(appContext)
        _hasNotificationPermission.value = granted
        if (granted) {
            evaluateBatteryAlert(bluetoothMonitor.status.value)
        }
    }

    fun mediaPrevious() {
        SvanarMediaListenerService.sendPrevious(appContext)
    }

    fun mediaPlayPause() {
        SvanarMediaListenerService.sendPlayPause(appContext)
    }

    fun mediaNext() {
        SvanarMediaListenerService.sendNext(appContext)
    }

    fun setVolume(index: Int) {
        volumeMonitor.setVolume(index)
    }

    fun toggleMute() {
        volumeMonitor.toggleMute()
    }

    fun setBatteryAlertsEnabled(enabled: Boolean) {
        updateSettings {
            copy(
                batteryAlertsEnabled = enabled,
                batteryAlertSent = if (enabled) false else batteryAlertSent
            )
        }
        evaluateBatteryAlert(bluetoothMonitor.status.value)
    }

    fun setBatteryAlertThreshold(thresholdPercent: Int) {
        val sanitized = BatteryAlertEvaluator.sanitizeThreshold(thresholdPercent)
        updateSettings {
            copy(
                batteryAlertThreshold = sanitized,
                batteryAlertSent = false
            )
        }
        evaluateBatteryAlert(bluetoothMonitor.status.value)
    }

    fun setLanguage(language: AppLanguage) {
        if (_settings.value.languageTag == language.tag) return
        updateSettings { copy(languageTag = language.tag) }
        AppLocaleManager.resolveLocale(language.tag).also { java.util.Locale.setDefault(it) }
        if (_settings.value.eqServiceEnabled) {
            SvanarAudioService.startOrUpdate(appContext, SvanarAudioService.ACTION_UPDATE_SETTINGS)
        }
        syncSurfaces()
    }

    fun allPresets(): List<EqPreset> = _settings.value.allPresets()

    fun activePresetName(): String = _settings.value.localizedActivePresetName(localizedContext())

    fun setListeningMode(mode: ListeningMode) {
        updateSettings { copy(listeningMode = mode) }
        bluetoothMonitor.sendListeningMode(mode)
    }

    fun setManualBattery(percent: Int) {
        updateSettings { copy(manualBatteryPercent = percent.coerceIn(0, 100)) }
    }

    fun setEqServiceEnabled(enabled: Boolean) {
        updateSettings { copy(eqServiceEnabled = enabled) }
        if (enabled) {
            SvanarAudioService.startOrUpdate(appContext, SvanarAudioService.ACTION_START)
        } else {
            SvanarAudioService.stop(appContext)
        }
        syncSurfaces()
    }

    fun setAutoEnableOnSvanar(enabled: Boolean) {
        updateSettings { copy(autoEnableOnSvanar = enabled) }
    }

    fun setAutoPresetForApp(appName: String, presetId: String?) {
        updateSettings {
            val nextRules = autoPresetByApp.toMutableMap()
            if (presetId.isNullOrBlank()) {
                nextRules.remove(appName)
            } else {
                nextRules[appName] = presetId
            }
            val nextKnown = if (appName in knownAudioApps) knownAudioApps else (knownAudioApps + appName).take(20)
            copy(autoPresetByApp = nextRules, knownAudioApps = nextKnown)
        }
        lastAutoMatchedApp = null
        applyAutoPresetIfMatched(SvanarMediaListenerService.playingApps.value)
    }

    fun setEqMode(mode: EqMode) {
        updateSettingsAndSyncAudio { copy(eqMode = mode) }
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
            copy(eqMode = EqMode.GRAPHIC, gains = next, activePresetId = "custom")
        }
    }

    fun setPreamp(preampDb: Float) {
        updateSettingsAndSyncAudio {
            copy(preampDb = preampDb.coerceIn(EqPreset.MIN_PREAMP_DB, EqPreset.MAX_PREAMP_DB))
        }
    }

    fun setPeqPreamp(preampDb: Float) {
        updateSettingsAndSyncAudio {
            copy(peqPreampDb = preampDb.coerceIn(ParametricEq.MIN_PREAMP_DB, ParametricEq.MAX_PREAMP_DB))
        }
    }

    fun updatePeqBand(bandId: String, transform: (PeqBand) -> PeqBand) {
        updateSettingsAndSyncAudio {
            val updated = peqBands.map { band ->
                if (band.id == bandId) transform(band).normalized() else band
            }
            copy(eqMode = EqMode.PARAMETRIC, peqBands = updated)
        }
    }

    fun addPeqBand(): String? {
        if (_settings.value.peqBands.size >= ParametricEq.MAX_BANDS) return null
        val newId = "peq-${System.currentTimeMillis()}"
        val newBand = PeqBand(
            id = newId,
            type = PeqFilterType.PEAK,
            freqHz = 1000f,
            gainDb = 0f,
            q = 1.4f,
            enabled = true
        )
        updateSettingsAndSyncAudio {
            copy(eqMode = EqMode.PARAMETRIC, peqBands = peqBands + newBand)
        }
        return newId
    }

    fun removePeqBand(bandId: String) {
        if (_settings.value.peqBands.size <= 1) return
        updateSettingsAndSyncAudio {
            copy(eqMode = EqMode.PARAMETRIC, peqBands = peqBands.filterNot { it.id == bandId })
        }
    }

    fun resetPeqBands() {
        updateSettingsAndSyncAudio {
            copy(
                eqMode = EqMode.PARAMETRIC,
                peqPreampDb = 0f,
                peqBands = ParametricEq.defaultBands(),
                peqProfileName = "PEQ personnalisé"
            )
        }
    }

    fun importAutoEqFromUri(uri: Uri): String {
        val loc = localizedContext()
        return try {
            val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return loc.getString(R.string.autoeq_file_unreadable)
            val displayName = resolveDisplayName(uri)
                ?.removeSuffix(".txt")
                ?.removeSuffix(".TXT")
                ?.take(28)
                ?.takeIf { it.isNotBlank() }
                ?: loc.getString(R.string.autoeq_imported_name)
            importAutoEqText(raw, displayName)
        } catch (e: Exception) {
            loc.getString(
                R.string.autoeq_read_error,
                e.message ?: loc.getString(R.string.autoeq_invalid_file)
            )
        }
    }

    fun importAutoEqFromClipboard(): String {
        val loc = localizedContext()
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(appContext)?.toString().orEmpty()
        if (text.isBlank()) {
            return loc.getString(R.string.autoeq_clipboard_empty)
        }
        return importAutoEqText(text, loc.getString(R.string.autoeq_pasted_name))
    }

    fun importAutoEqText(
        rawText: String,
        profileName: String = localizedContext().getString(R.string.autoeq_imported_name)
    ): String {
        val loc = localizedContext()
        return when (val result = AutoEqParser.parse(rawText)) {
            is AutoEqImportResult.Parametric -> {
                updateSettingsAndSyncAudio {
                    copy(
                        eqMode = EqMode.PARAMETRIC,
                        peqPreampDb = result.preampDb,
                        peqBands = result.bands,
                        peqProfileName = profileName,
                        bypass = false
                    )
                }
                val skippedNote = if (result.skippedLines > 0) {
                    loc.getString(R.string.autoeq_peq_skipped_suffix, result.skippedLines)
                } else {
                    ""
                }
                loc.getString(R.string.autoeq_peq_imported, result.bands.size, skippedNote)
            }

            is AutoEqImportResult.Graphic -> {
                updateSettingsAndSyncAudio {
                    copy(
                        eqMode = EqMode.GRAPHIC,
                        gains = result.gains,
                        preampDb = result.preampDb,
                        activePresetId = "custom",
                        bypass = false
                    )
                }
                loc.getString(R.string.autoeq_graphic_imported)
            }

            is AutoEqImportResult.Error -> result.reason.localizedMessage(loc)
        }
    }

    fun applyPreset(preset: EqPreset) {
        updateSettingsAndSyncAudio {
            copy(
                eqMode = EqMode.GRAPHIC,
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
        syncSurfaces()
    }

    fun deleteCustomPreset(id: String) {
        updateSettings {
            copy(
                customPresets = customPresets.filterNot { it.id == id },
                autoPresetByApp = autoPresetByApp.filterValues { it != id },
                activePresetId = if (activePresetId == id) "custom" else activePresetId
            )
        }
        syncSurfaces()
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

    fun copyEqualizerApoExport(): String {
        val current = _settings.value
        val text = ParametricEq.toEqualizerApoString(current.peqBands, current.peqPreampDb)
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Svanar PEQ AutoEQ", text))
        return text
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun recordKnownApps(apps: List<String>) {
        if (apps.isEmpty()) return
        val current = _settings.value.knownAudioApps
        val merged = (current + apps.filter { it.isNotBlank() }).distinct().take(20)
        if (merged != current) {
            updateSettings { copy(knownAudioApps = merged) }
        }
    }

    private fun applyAutoPresetIfMatched(apps: List<String>) {
        if (apps.isEmpty()) {
            lastAutoMatchedApp = null
            return
        }
        val current = _settings.value
        val presets = current.allPresets()
        val match = AutoPresetMatcher.resolvePresetId(
            playingApps = apps,
            rules = current.autoPresetByApp,
            availablePresetIds = presets.map { it.id }.toSet()
        ) ?: return
        val (appName, presetId) = match
        if (appName == lastAutoMatchedApp) return
        lastAutoMatchedApp = appName
        val preset = presets.firstOrNull { it.id == presetId } ?: return
        if (current.eqMode != EqMode.GRAPHIC || current.activePresetId != preset.id) {
            applyPreset(preset)
        }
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
        syncSurfaces()
    }

    private fun evaluateBatteryAlert(bt: BluetoothStatus) {
        val current = _settings.value
        val decision = BatteryAlertEvaluator.evaluate(
            enabled = current.batteryAlertsEnabled,
            isSvanarConnected = bt.isSvanar,
            batteryPercent = bt.batteryPercent,
            thresholdPercent = current.batteryAlertThreshold,
            alreadyAlerted = current.batteryAlertSent
        )
        when {
            decision.shouldNotify -> {
                val battery = bt.batteryPercent ?: return
                val posted = BatteryAlertNotifier.notifyLowBattery(
                    context = appContext,
                    percent = battery,
                    mode = current.listeningMode
                )
                if (posted) {
                    updateSettings { copy(batteryAlertSent = true) }
                }
            }

            decision.shouldCancel -> {
                BatteryAlertNotifier.cancel(appContext)
                if (current.batteryAlertSent) {
                    updateSettings { copy(batteryAlertSent = false) }
                }
            }

            decision.nextAlreadyAlerted != current.batteryAlertSent -> {
                updateSettings { copy(batteryAlertSent = decision.nextAlreadyAlerted) }
            }
        }
    }

    private fun localizedContext(): Context = AppLocaleManager.localizedContext(appContext)

    private fun syncSurfaces() {
        SvanarWidgetProvider.updateAll(appContext)
        SvanarTileService.requestUpdate(appContext)
    }
}
