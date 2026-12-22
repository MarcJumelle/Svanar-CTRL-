package com.svanar.control.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class PersistedSettings(
    val gains: List<Float> = List(EqPreset.EQ_FREQUENCIES.size) { 0f },
    val preampDb: Float = 0f,
    val bypass: Boolean = false,
    val eqServiceEnabled: Boolean = true,
    val globalSessionEnabled: Boolean = true,
    val autoEnableOnSvanar: Boolean = true,
    val activePresetId: String = "neutral",
    val listeningMode: ListeningMode = ListeningMode.HIFI,
    val manualBatteryPercent: Int = 100,
    val caseChargesRemaining: Int = 3,
    val customPresets: List<EqPreset> = emptyList()
)

class SvanarRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): PersistedSettings {
        val gains = loadGains()
        return PersistedSettings(
            gains = gains,
            preampDb = prefs.getFloat(KEY_PREAMP, 0f).coerceIn(EqPreset.MIN_PREAMP_DB, EqPreset.MAX_PREAMP_DB),
            bypass = prefs.getBoolean(KEY_BYPASS, false),
            eqServiceEnabled = prefs.getBoolean(KEY_SERVICE_ENABLED, true),
            globalSessionEnabled = prefs.getBoolean(KEY_GLOBAL_SESSION, true),
            autoEnableOnSvanar = prefs.getBoolean(KEY_AUTO_SVANAR, true),
            activePresetId = prefs.getString(KEY_PRESET_ID, "neutral") ?: "neutral",
            listeningMode = ListeningMode.fromId(prefs.getString(KEY_MODE, ListeningMode.HIFI.id)),
            manualBatteryPercent = prefs.getInt(KEY_BATTERY, 100).coerceIn(0, 100),
            caseChargesRemaining = prefs.getInt(KEY_CASE_CHARGES, 3).coerceIn(0, 3),
            customPresets = loadCustomPresets()
        )
    }

    fun save(settings: PersistedSettings) {
        prefs.edit()
            .putString(KEY_GAINS, JSONArray(settings.gains.map { it.toDouble() }).toString())
            .putFloat(KEY_PREAMP, settings.preampDb)
            .putBoolean(KEY_BYPASS, settings.bypass)
            .putBoolean(KEY_SERVICE_ENABLED, settings.eqServiceEnabled)
            .putBoolean(KEY_GLOBAL_SESSION, settings.globalSessionEnabled)
            .putBoolean(KEY_AUTO_SVANAR, settings.autoEnableOnSvanar)
            .putString(KEY_PRESET_ID, settings.activePresetId)
            .putString(KEY_MODE, settings.listeningMode.id)
            .putInt(KEY_BATTERY, settings.manualBatteryPercent)
            .putInt(KEY_CASE_CHARGES, settings.caseChargesRemaining)
            .putString(KEY_CUSTOM_PRESETS, serializeCustomPresets(settings.customPresets))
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
        private const val KEY_BYPASS = "bypass"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_GLOBAL_SESSION = "global_session_enabled"
        private const val KEY_AUTO_SVANAR = "auto_enable_svanar"
        private const val KEY_PRESET_ID = "active_preset_id"
        private const val KEY_MODE = "listening_mode"
        private const val KEY_BATTERY = "manual_battery_pct"
        private const val KEY_CASE_CHARGES = "case_charges_remaining"
        private const val KEY_CUSTOM_PRESETS = "custom_presets"
    }
}
