package com.svanar.control.ui

import android.content.Context
import com.svanar.control.R
import com.svanar.control.data.AutoEqErrorReason
import com.svanar.control.data.EqMode
import com.svanar.control.data.EqPreset
import com.svanar.control.data.ListeningMode
import com.svanar.control.data.PersistedSettings
import com.svanar.control.data.PeqFilterType

fun ListeningMode.localizedLabel(context: Context): String = when (this) {
    ListeningMode.HIFI -> context.getString(R.string.mode_hifi)
    ListeningMode.ANC -> context.getString(R.string.mode_anc)
    ListeningMode.TRANSPARENCY -> context.getString(R.string.mode_transparency)
}

fun ListeningMode.localizedShortLabel(context: Context): String = when (this) {
    ListeningMode.HIFI -> context.getString(R.string.mode_hifi)
    ListeningMode.ANC -> context.getString(R.string.mode_anc)
    ListeningMode.TRANSPARENCY -> context.getString(R.string.mode_transparency_short)
}

fun ListeningMode.localizedSummary(context: Context): String = when (this) {
    ListeningMode.HIFI -> context.getString(R.string.mode_hifi_summary)
    ListeningMode.ANC -> context.getString(R.string.mode_anc_summary)
    ListeningMode.TRANSPARENCY -> context.getString(R.string.mode_transparency_summary)
}

fun EqMode.localizedLabel(context: Context): String = when (this) {
    EqMode.GRAPHIC -> context.getString(R.string.eq_mode_graphic)
    EqMode.PARAMETRIC -> context.getString(R.string.eq_mode_parametric)
}

fun PeqFilterType.localizedLabel(context: Context): String = when (this) {
    PeqFilterType.LOW_SHELF -> context.getString(R.string.eq_filter_low_shelf)
    PeqFilterType.PEAK -> context.getString(R.string.eq_filter_peak)
    PeqFilterType.HIGH_SHELF -> context.getString(R.string.eq_filter_high_shelf)
}

fun EqPreset.localizedName(context: Context): String {
    if (isCustom) return name
    return when (id) {
        "neutral" -> context.getString(R.string.preset_neutral)
        "bass-warm" -> context.getString(R.string.preset_bass_warm)
        "vocal-studio" -> context.getString(R.string.preset_vocal_studio)
        "classical-stage" -> context.getString(R.string.preset_classical_stage)
        "treble-detail" -> context.getString(R.string.preset_treble_detail)
        "anc-comp" -> context.getString(R.string.preset_anc_comp)
        else -> name
    }
}

fun PersistedSettings.localizedActivePresetName(context: Context): String {
    if (eqMode == EqMode.PARAMETRIC) {
        return when {
            peqProfileName.isBlank() || peqProfileName == "PEQ personnalisé" ->
                context.getString(R.string.preset_peq_default)
            peqProfileName == "AutoEQ importé" ->
                context.getString(R.string.autoeq_imported_name)
            peqProfileName == "AutoEQ collé" ->
                context.getString(R.string.autoeq_pasted_name)
            else -> peqProfileName
        }
    }
    val preset = allPresets().firstOrNull { it.id == activePresetId }
    return preset?.localizedName(context) ?: context.getString(R.string.preset_custom)
}

fun AutoEqErrorReason.localizedMessage(context: Context): String = when (this) {
    AutoEqErrorReason.EMPTY -> context.getString(R.string.autoeq_error_empty)
    AutoEqErrorReason.UNRECOGNIZED -> context.getString(R.string.autoeq_error_unrecognized)
    AutoEqErrorReason.INVALID_GRAPHIC_EQ -> context.getString(R.string.autoeq_error_invalid_graphic)
}

fun formatDurationLocalized(context: Context, minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return if (h == 0) {
        context.getString(R.string.duration_minutes, m)
    } else {
        context.getString(R.string.duration_hours_minutes, h, m)
    }
}
