package com.svanar.control.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class PersistedSettings(
    val gains: List<Float> = List(EqPreset.EQ_FREQUENCIES.size) { 0f },
    val preampDb: Float = 0f,
    val eqMode: EqMode = EqMode.GRAPHIC,
    val peqPreampDb: Float = 0f,
    val peqBands: List<PeqBand> = ParametricEq.defaultBands(),
    val peqProfileName: String = "PEQ personnalisé",
    val bypass: Boolean = false,
    val eqServiceEnabled: Boolean = true,
    val autoEnableOnSvanar: Boolean = true,
    val activePresetId: String = "neutral",
    val listeningMode: ListeningMode = ListeningMode.HIFI,
    val manualBatteryPercent: Int = 100,
    val lastReportedBatteryPercent: Int? = null,
    val batteryAlertsEnabled: Boolean = true,
    val batteryAlertThreshold: Int = 20,
    val batteryAlertSent: Boolean = false,
    val languageTag: String = "",
    val customPresets: List<EqPreset> = emptyList(),
    val autoPresetByApp: Map<String, String> = emptyMap(),
    val knownAudioApps: List<String> = emptyList()
) {
    fun allPresets(): List<EqPreset> = EqPreset.BUILTIN + customPresets

    fun activePresetName(): String {
        if (eqMode == EqMode.PARAMETRIC) {
            return peqProfileName.ifBlank { "PEQ personnalisé" }
        }
        return allPresets().firstOrNull { it.id == activePresetId }?.name ?: "Personnalisé"
    }
}

class SvanarRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): PersistedSettings {
        val reported = prefs.getInt(KEY_REPORTED_BATTERY, -1).takeIf { it in 0..100 }
        return PersistedSettings(
            gains = loadGains(),
            preampDb = prefs.getFloat(KEY_PREAMP, 0f).coerceIn(EqPreset.MIN_PREAMP_DB, EqPreset.MAX_PREAMP_DB),
            eqMode = EqMode.fromId(prefs.getString(KEY_EQ_MODE, EqMode.GRAPHIC.id)),
            peqPreampDb = prefs.getFloat(KEY_PEQ_PREAMP, 0f)
                .coerceIn(ParametricEq.MIN_PREAMP_DB, ParametricEq.MAX_PREAMP_DB),
            peqBands = loadPeqBands(),
            peqProfileName = prefs.getString(KEY_PEQ_PROFILE_NAME, "PEQ personnalisé") ?: "PEQ personnalisé",
            bypass = prefs.getBoolean(KEY_BYPASS, false),
            eqServiceEnabled = prefs.getBoolean(KEY_SERVICE_ENABLED, true),
            autoEnableOnSvanar = prefs.getBoolean(KEY_AUTO_SVANAR, true),
            activePresetId = prefs.getString(KEY_PRESET_ID, "neutral") ?: "neutral",
            listeningMode = ListeningMode.fromId(prefs.getString(KEY_MODE, ListeningMode.HIFI.id)),
            manualBatteryPercent = prefs.getInt(KEY_BATTERY, 100).coerceIn(0, 100),
            lastReportedBatteryPercent = reported,
            batteryAlertsEnabled = prefs.getBoolean(KEY_BATTERY_ALERTS_ENABLED, true),
            batteryAlertThreshold = prefs.getInt(KEY_BATTERY_ALERT_THRESHOLD, 20).coerceIn(15, 30),
            batteryAlertSent = prefs.getBoolean(KEY_BATTERY_ALERT_SENT, false),
            languageTag = prefs.getString(KEY_LANGUAGE_TAG, "") ?: "",
            customPresets = loadCustomPresets(),
            autoPresetByApp = loadStringMap(KEY_AUTO_PRESET_BY_APP),
            knownAudioApps = loadStringList(KEY_KNOWN_APPS)
        )
    }

    fun save(settings: PersistedSettings) {
        prefs.edit()
            .putString(KEY_GAINS, JSONArray(settings.gains.map { it.toDouble() }).toString())
            .putFloat(KEY_PREAMP, settings.preampDb)
            .putString(KEY_EQ_MODE, settings.eqMode.id)
            .putFloat(KEY_PEQ_PREAMP, settings.peqPreampDb)
            .putString(KEY_PEQ_BANDS, serializePeqBands(settings.peqBands))
            .putString(KEY_PEQ_PROFILE_NAME, settings.peqProfileName)
            .putBoolean(KEY_BYPASS, settings.bypass)
            .putBoolean(KEY_SERVICE_ENABLED, settings.eqServiceEnabled)
            .putBoolean(KEY_AUTO_SVANAR, settings.autoEnableOnSvanar)
            .putString(KEY_PRESET_ID, settings.activePresetId)
            .putString(KEY_MODE, settings.listeningMode.id)
            .putInt(KEY_BATTERY, settings.manualBatteryPercent)
            .putInt(KEY_REPORTED_BATTERY, settings.lastReportedBatteryPercent ?: -1)
            .putBoolean(KEY_BATTERY_ALERTS_ENABLED, settings.batteryAlertsEnabled)
            .putInt(KEY_BATTERY_ALERT_THRESHOLD, settings.batteryAlertThreshold)
            .putBoolean(KEY_BATTERY_ALERT_SENT, settings.batteryAlertSent)
            .putString(KEY_LANGUAGE_TAG, settings.languageTag)
            .putString(KEY_CUSTOM_PRESETS, serializeCustomPresets(settings.customPresets))
            .putString(KEY_AUTO_PRESET_BY_APP, serializeStringMap(settings.autoPresetByApp))
            .putString(KEY_KNOWN_APPS, JSONArray(settings.knownAudioApps).toString())
            .apply()
    }

    private fun loadGains(): List<Float> {
        val raw = prefs.getString(KEY_GAINS, null) ?: return List(EqPreset.EQ_FREQUENCIES.size) { 0f }
        return try {
            val array = JSONArray(raw)
            if (array.length() != EqPreset.EQ_FREQUENCIES.size) {
                List(EqPreset.EQ_FREQUENCIES.size) { 0f }
            } else {
                List(array.length()) { i ->
                    array.optDouble(i, 0.0).toFloat().coerceIn(EqPreset.MIN_GAIN_DB, EqPreset.MAX_GAIN_DB)
                }
            }
        } catch (_: Exception) {
            List(EqPreset.EQ_FREQUENCIES.size) { 0f }
        }
    }

    private fun loadPeqBands(): List<PeqBand> {
        val raw = prefs.getString(KEY_PEQ_BANDS, null) ?: return ParametricEq.defaultBands()
        return try {
            val array = JSONArray(raw)
            val loaded = buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val type = PeqFilterType.fromToken(obj.optString("type")) ?: PeqFilterType.PEAK
                    add(
                        PeqBand(
                            id = obj.optString("id").ifBlank { "peq-${i + 1}" },
                            type = type,
                            freqHz = obj.optDouble("freqHz", 1000.0).toFloat(),
                            gainDb = obj.optDouble("gainDb", 0.0).toFloat(),
                            q = obj.optDouble("q", 1.0).toFloat(),
                            enabled = obj.optBoolean("enabled", true)
                        ).normalized()
                    )
                }
            }
            if (loaded.isEmpty()) ParametricEq.defaultBands() else loaded.take(ParametricEq.MAX_BANDS)
        } catch (_: Exception) {
            ParametricEq.defaultBands()
        }
    }

    private fun serializePeqBands(bands: List<PeqBand>): String {
        val array = JSONArray()
        bands.take(ParametricEq.MAX_BANDS).forEach { band ->
            val obj = JSONObject()
                .put("id", band.id)
                .put("type", band.type.id)
                .put("freqHz", band.freqHz.toDouble())
                .put("gainDb", band.gainDb.toDouble())
                .put("q", band.q.toDouble())
                .put("enabled", band.enabled)
            array.put(obj)
        }
        return array.toString()
    }

    private fun loadCustomPresets(): List<EqPreset> {
        val raw = prefs.getString(KEY_CUSTOM_PRESETS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val gainsArray = obj.optJSONArray("gains") ?: continue
                    if (gainsArray.length() != EqPreset.EQ_FREQUENCIES.size) continue
                    val gains = List(gainsArray.length()) { idx ->
                        gainsArray.optDouble(idx, 0.0).toFloat()
                    }
                    add(
                        EqPreset(
                            id = obj.optString("id"),
                            name = obj.optString("name"),
                            description = "Profil personnel enregistré.",
                            gains = gains,
                            preampDb = obj.optDouble("preampDb", 0.0).toFloat(),
                            isCustom = true
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun loadStringMap(key: String): Map<String, String> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k)
                    if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun loadStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optString(i).trim()
                    if (item.isNotEmpty() && item !in this) add(item)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun serializeCustomPresets(presets: List<EqPreset>): String {
        val array = JSONArray()
        presets.forEach { preset ->
            val obj = JSONObject()
                .put("id", preset.id)
                .put("name", preset.name)
                .put("preampDb", preset.preampDb.toDouble())
                .put("gains", JSONArray(preset.gains.map { it.toDouble() }))
            array.put(obj)
        }
        return array.toString()
    }

    companion object {
        private const val PREFS_NAME = "svanar_control_prefs"
        private const val KEY_GAINS = "gains"
        private const val KEY_PREAMP = "preamp_db"
        private const val KEY_EQ_MODE = "eq_mode"
        private const val KEY_PEQ_PREAMP = "peq_preamp_db"
        private const val KEY_PEQ_BANDS = "peq_bands"
        private const val KEY_PEQ_PROFILE_NAME = "peq_profile_name"
        private const val KEY_BYPASS = "bypass"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_AUTO_SVANAR = "auto_enable_svanar"
        private const val KEY_PRESET_ID = "active_preset_id"
        private const val KEY_MODE = "listening_mode"
        private const val KEY_BATTERY = "manual_battery_pct"
        private const val KEY_REPORTED_BATTERY = "reported_battery_pct"
        private const val KEY_BATTERY_ALERTS_ENABLED = "battery_alerts_enabled"
        private const val KEY_BATTERY_ALERT_THRESHOLD = "battery_alert_threshold"
        private const val KEY_BATTERY_ALERT_SENT = "battery_alert_sent"
        private const val KEY_LANGUAGE_TAG = "app_language_tag"
        private const val KEY_CUSTOM_PRESETS = "custom_presets"
        private const val KEY_AUTO_PRESET_BY_APP = "auto_preset_by_app"
        private const val KEY_KNOWN_APPS = "known_audio_apps"

        fun readSavedLanguageTag(context: Context): String {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LANGUAGE_TAG, "")
                .orEmpty()
        }
    }
}
