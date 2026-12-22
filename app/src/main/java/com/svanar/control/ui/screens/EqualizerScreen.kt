package com.svanar.control.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.svanar.control.BuildConfig
import com.svanar.control.R
import com.svanar.control.data.EqMode
import com.svanar.control.data.EqPreset
import com.svanar.control.data.ParametricEq
import com.svanar.control.data.PeqBand
import com.svanar.control.data.PeqFilterType
import com.svanar.control.data.PersistedSettings
import com.svanar.control.ui.localizedLabel
import com.svanar.control.ui.localizedName
import com.svanar.control.ui.theme.AlertCoral
import com.svanar.control.ui.theme.Brass
import com.svanar.control.ui.theme.BrassSoft
import com.svanar.control.ui.theme.Graphite
import com.svanar.control.ui.theme.Hairline
import com.svanar.control.ui.theme.Ivory
import com.svanar.control.ui.theme.Obsidian
import com.svanar.control.ui.theme.Titanium
import java.util.Locale
import kotlin.math.abs

@Composable
fun EqualizerScreen(
    settings: PersistedSettings,
    presets: List<EqPreset>,
    activeAudioApps: List<String>,
    onSetEqMode: (EqMode) -> Unit,
    onToggleBypass: (Boolean) -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onSetBand: (Int, Float) -> Unit,
    onSetPreamp: (Float) -> Unit,
    onSetPeqPreamp: (Float) -> Unit,
    onUpdatePeqBand: (String, (PeqBand) -> PeqBand) -> Unit,
    onAddPeqBand: () -> String?,
    onRemovePeqBand: (String) -> Unit,
    onResetPeqBands: () -> Unit,
    onImportAutoEqUri: (Uri) -> String,
    onImportAutoEqClipboard: () -> String,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onSetAutoPresetForApp: (String, String?) -> Unit,
    onCopyWavelet: () -> Unit,
    onCopyApo: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val presetScroll = rememberScrollState()
    var newPresetName by remember { mutableStateOf("") }
    var showSaveRow by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf<String?>(null) }
    var importFeedback by remember { mutableStateOf<String?>(null) }
    var selectedPeqBandId by remember {
        mutableStateOf(settings.peqBands.firstOrNull()?.id)
    }

    val openAutoEqLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            importFeedback = onImportAutoEqUri(uri)
        }
    }

    val configurableApps = (activeAudioApps + settings.knownAudioApps + settings.autoPresetByApp.keys)
        .filter { it.isNotBlank() }
        .distinct()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = Graphite,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                if (settings.eqMode == EqMode.PARAMETRIC) R.string.eq_parametric_title
                                else R.string.eq_graphic_title
                            ),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = if (settings.eqMode == EqMode.PARAMETRIC) {
                                stringResource(R.string.eq_parametric_subtitle, settings.peqBands.size)
                            } else {
                                stringResource(R.string.eq_graphic_subtitle)
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedButton(
                        onClick = { onToggleBypass(!settings.bypass) },
                        border = BorderStroke(1.dp, if (settings.bypass) Titanium else Brass),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (settings.bypass) R.string.eq_bypass_off else R.string.eq_bypass_on
                            ),
                            color = if (settings.bypass) Titanium else BrassSoft
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Mode switcher: Graphic 10-band vs Parametric EQ
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Obsidian)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EqMode.entries.forEach { mode ->
                        val active = settings.eqMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) Brass else Color.Transparent)
                                .clickable { onSetEqMode(mode) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.localizedLabel(context),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Obsidian else Ivory,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (settings.eqMode == EqMode.GRAPHIC) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(presetScroll),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            val selected = settings.activePresetId == preset.id
                            FilterChip(
                                selected = selected,
                                onClick = { onApplyPreset(preset) },
                                label = { Text(preset.localizedName(context), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Brass,
                                    selectedLabelColor = Obsidian,
                                    containerColor = Obsidian,
                                    labelColor = Ivory
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showSaveRow = !showSaveRow }) {
                            Text(
                                text = stringResource(
                                    if (showSaveRow) R.string.eq_cancel else R.string.eq_save_profile_btn
                                ),
                                color = Brass
                            )
                        }
                        val currentCustom = presets.firstOrNull {
                            it.id == settings.activePresetId && it.isCustom
                        }
                        if (currentCustom != null) {
                            TextButton(onClick = { onDeleteCustomPreset(currentCustom.id) }) {
                                Text(stringResource(R.string.eq_delete), color = AlertCoral)
                            }
                        }
                    }

                    if (showSaveRow) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newPresetName,
                                onValueChange = { newPresetName = it },
                                placeholder = { Text(stringResource(R.string.eq_profile_name_hint)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    onSaveCustomPreset(newPresetName)
                                    newPresetName = ""
                                    showSaveRow = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Brass, contentColor = Obsidian),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(stringResource(R.string.eq_save), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    EqPreset.EQ_LABELS.forEachIndexed { index, label ->
                        val gain = settings.gains.getOrElse(index) { 0f }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$label Hz",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.width(54.dp)
                            )
                            Slider(
                                value = gain,
                                onValueChange = { onSetBand(index, it) },
                                valueRange = EqPreset.MIN_GAIN_DB..EqPreset.MAX_GAIN_DB,
                                colors = SliderDefaults.colors(
                                    thumbColor = if (settings.bypass) Titanium else Brass,
                                    activeTrackColor = if (settings.bypass) Titanium else Brass
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatDb(gain),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (abs(gain) < 0.05f) Titanium else BrassSoft,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(62.dp)
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Hairline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.eq_preamp),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.width(60.dp)
                        )
                        Slider(
                            value = settings.preampDb,
                            onValueChange = onSetPreamp,
                            valueRange = EqPreset.MIN_PREAMP_DB..EqPreset.MAX_PREAMP_DB,
                            colors = SliderDefaults.colors(thumbColor = Brass, activeTrackColor = Brass),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatDb(settings.preampDb),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = Ivory,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(62.dp)
                        )
                    }
                } else {
                    // Parametric EQ View
                    val bands = settings.peqBands
                    val selectedBand = bands.firstOrNull { it.id == selectedPeqBandId } ?: bands.firstOrNull()

                    PeqResponseCurve(
                        bands = bands,
                        preampDb = settings.peqPreampDb,
                        selectedBandId = selectedBand?.id,
                        bypass = settings.bypass
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // AutoEQ import actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { openAutoEqLauncher.launch(arrayOf("*/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = Brass, contentColor = Obsidian),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.eq_import_txt), fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { importFeedback = onImportAutoEqClipboard() },
                            border = BorderStroke(1.dp, Brass),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.eq_paste_autoeq), color = BrassSoft, maxLines = 1)
                        }
                    }

                    if (importFeedback != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = importFeedback.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = BrassSoft
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Filter chips row
                    val chipScroll = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(chipScroll),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bands.forEachIndexed { idx, band ->
                            val isSelected = band.id == selectedBand?.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedPeqBandId = band.id },
                                label = {
                                    Text(
                                        text = "F${idx + 1} · ${band.type.shortCode} ${ParametricEq.formatFreq(band.freqHz)}",
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Brass,
                                    selectedLabelColor = Obsidian,
                                    containerColor = Obsidian,
                                    labelColor = if (band.enabled) Ivory else Titanium
                                )
                            )
                        }
                        if (bands.size < ParametricEq.MAX_BANDS) {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val newId = onAddPeqBand()
                                    if (newId != null) selectedPeqBandId = newId
                                },
                                label = { Text(stringResource(R.string.eq_add_filter), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Obsidian,
                                    labelColor = BrassSoft
                                )
                            )
                        }
                    }

                    if (selectedBand != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = Obsidian,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val profileDisplayName = when (settings.peqProfileName) {
                                        "", "PEQ personnalisé" -> stringResource(R.string.preset_peq_default)
                                        "AutoEQ importé" -> stringResource(R.string.autoeq_imported_name)
                                        "AutoEQ collé" -> stringResource(R.string.autoeq_pasted_name)
                                        else -> settings.peqProfileName
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.eq_filter_header,
                                            bands.indexOfFirst { it.id == selectedBand.id } + 1,
                                            profileDisplayName
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = BrassSoft,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = selectedBand.enabled,
                                        onCheckedChange = { enabled ->
                                            onUpdatePeqBand(selectedBand.id) { it.copy(enabled = enabled) }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Obsidian,
                                            checkedTrackColor = Brass
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PeqFilterType.entries.forEach { type ->
                                        FilterChip(
                                            selected = selectedBand.type == type,
                                            onClick = {
                                                onUpdatePeqBand(selectedBand.id) { it.copy(type = type) }
                                            },
                                            label = { Text(type.localizedLabel(context), maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = Brass,
                                                selectedLabelColor = Obsidian,
                                                containerColor = Graphite,
                                                labelColor = Ivory
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Frequency slider (logarithmic)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.eq_freq_short),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.width(46.dp)
                                    )
                                    Slider(
                                        value = ParametricEq.freqToNormalized(selectedBand.freqHz),
                                        onValueChange = { norm ->
                                            onUpdatePeqBand(selectedBand.id) {
                                                it.copy(freqHz = ParametricEq.normalizedToFreq(norm))
                                            }
                                        },
                                        colors = SliderDefaults.colors(thumbColor = Brass, activeTrackColor = Brass),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = ParametricEq.formatFreq(selectedBand.freqHz),
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Ivory,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(74.dp)
                                    )
                                }

                                // Gain slider
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.eq_gain_label),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.width(46.dp)
                                    )
                                    Slider(
                                        value = selectedBand.gainDb,
                                        onValueChange = { gain ->
                                            onUpdatePeqBand(selectedBand.id) { it.copy(gainDb = gain) }
                                        },
                                        valueRange = ParametricEq.MIN_GAIN_DB..ParametricEq.MAX_GAIN_DB,
                                        colors = SliderDefaults.colors(thumbColor = Brass, activeTrackColor = Brass),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatDb(selectedBand.gainDb),
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (abs(selectedBand.gainDb) < 0.05f) Titanium else BrassSoft,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(74.dp)
                                    )
                                }

                                // Q factor slider (logarithmic)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.eq_q_label),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.width(46.dp)
                                    )
                                    Slider(
                                        value = ParametricEq.qToNormalized(selectedBand.q),
                                        onValueChange = { norm ->
                                            onUpdatePeqBand(selectedBand.id) {
                                                it.copy(q = ParametricEq.normalizedToQ(norm))
                                            }
                                        },
                                        colors = SliderDefaults.colors(thumbColor = Brass, activeTrackColor = Brass),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.2f", selectedBand.q),
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Ivory,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(74.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(onClick = {
                                        onResetPeqBands()
                                        importFeedback = null
                                    }) {
                                        Text(stringResource(R.string.eq_reset), color = Titanium)
                                    }
                                    if (bands.size > 1) {
                                        TextButton(onClick = {
                                            val fallback = bands.firstOrNull { it.id != selectedBand.id }?.id
                                            onRemovePeqBand(selectedBand.id)
                                            selectedPeqBandId = fallback
                                        }) {
                                            Text(stringResource(R.string.eq_remove_filter), color = AlertCoral)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Hairline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.eq_preamp),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.width(60.dp)
                        )
                        Slider(
                            value = settings.peqPreampDb,
                            onValueChange = onSetPeqPreamp,
                            valueRange = ParametricEq.MIN_PREAMP_DB..ParametricEq.MAX_PREAMP_DB,
                            colors = SliderDefaults.colors(thumbColor = Brass, activeTrackColor = Brass),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatDb(settings.peqPreampDb),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = Ivory,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(62.dp)
                        )
                    }
                }
            }
        }

        // Per-app automatic EQ profile assignment
        Surface(
            color = Graphite,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(stringResource(R.string.eq_auto_app_title), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.eq_auto_app_subtitle),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (configurableApps.isEmpty()) {
                    Text(
                        text = stringResource(R.string.eq_auto_app_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = Titanium
                    )
                } else {
                    configurableApps.forEachIndexed { idx, appName ->
                        val assignedId = settings.autoPresetByApp[appName]
                        val rowScroll = rememberScrollState()
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(
                                text = appName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Ivory,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rowScroll),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = assignedId == null,
                                    onClick = { onSetAutoPresetForApp(appName, null) },
                                    label = { Text(stringResource(R.string.eq_auto_app_manual), maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Brass,
                                        selectedLabelColor = Obsidian,
                                        containerColor = Obsidian,
                                        labelColor = Titanium
                                    )
                                )
                                presets.forEach { preset ->
                                    FilterChip(
                                        selected = assignedId == preset.id,
                                        onClick = { onSetAutoPresetForApp(appName, preset.id) },
                                        label = { Text(preset.localizedName(context), maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Brass,
                                            selectedLabelColor = Obsidian,
                                            containerColor = Obsidian,
                                            labelColor = Ivory
                                        )
                                    )
                                }
                            }
                        }
                        if (idx < configurableApps.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Hairline)
                        }
                    }
                }
            }
        }

        // Export to Wavelet / Equalizer APO
        Surface(
            color = Graphite,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(stringResource(R.string.eq_export_title), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        if (settings.eqMode == EqMode.PARAMETRIC) R.string.eq_export_desc_peq
                        else R.string.eq_export_desc_graphic
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        if (settings.eqMode == EqMode.PARAMETRIC) {
                            onCopyApo()
                            copiedFeedback = context.getString(R.string.eq_export_copied_peq)
                        } else {
                            onCopyWavelet()
                            copiedFeedback = context.getString(R.string.eq_export_copied_graphic)
                        }
                    },
                    border = BorderStroke(1.dp, Brass),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = copiedFeedback ?: stringResource(
                            if (settings.eqMode == EqMode.PARAMETRIC) R.string.eq_export_btn_peq
                            else R.string.eq_export_btn_graphic
                        ),
                        color = BrassSoft
                    )
                }
            }
        }

        // About EQ engine
        Surface(
            color = Graphite,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(stringResource(R.string.eq_about_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.eq_about_body),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.eq_about_version, BuildConfig.VERSION_NAME),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun PeqResponseCurve(
    bands: List<PeqBand>,
    preampDb: Float,
    selectedBandId: String?,
    bypass: Boolean
) {
    val curve = remember(bands, preampDb) {
        ParametricEq.sampleCurve(bands, preampDb = preampDb, points = 96)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Obsidian)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val w = size.width
            val h = size.height
            val dbRange = 12f

            // Horizontal dB grid (+12, +6, 0, -6, -12)
            listOf(-12f, -6f, 0f, 6f, 12f).forEach { db ->
                val y = ((dbRange - db) / (dbRange * 2f)) * h
                drawLine(
                    color = if (db == 0f) Color(0x55FFFFFF) else Color(0x18FFFFFF),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = if (db == 0f) 1.6f else 1f
                )
            }

            // Vertical log frequency grid
            listOf(32f, 125f, 500f, 2000f, 8000f).forEach { freq ->
                val x = ParametricEq.freqToNormalized(freq) * w
                drawLine(
                    color = Color(0x18FFFFFF),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1f
                )
            }

            if (curve.size >= 2) {
                val strokePath = Path()
                val fillPath = Path()
                val zeroY = h / 2f

                curve.forEachIndexed { idx, (freq, db) ->
                    val x = ParametricEq.freqToNormalized(freq) * w
                    val clampedDb = if (bypass) 0f else db.coerceIn(-dbRange, dbRange)
                    val y = ((dbRange - clampedDb) / (dbRange * 2f)) * h
                    if (idx == 0) {
                        strokePath.moveTo(x, y)
                        fillPath.moveTo(x, zeroY)
                        fillPath.lineTo(x, y)
                    } else {
                        strokePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                val lastX = ParametricEq.freqToNormalized(curve.last().first) * w
                fillPath.lineTo(lastX, zeroY)
                fillPath.close()

                val accent = if (bypass) Titanium else Brass
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.02f))
                    )
                )
                drawPath(
                    path = strokePath,
                    color = accent,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Filter handle dots on the curve
            bands.forEach { band ->
                val x = ParametricEq.freqToNormalized(band.freqHz) * w
                val totalDb = if (bypass) {
                    0f
                } else {
                    ParametricEq.totalResponseDb(bands, band.freqHz.toDouble(), preampDb)
                        .coerceIn(-dbRange, dbRange)
                }
                val y = ((dbRange - totalDb) / (dbRange * 2f)) * h
                val selected = band.id == selectedBandId
                val dotColor = when {
                    bypass || !band.enabled -> Titanium
                    selected -> Ivory
                    else -> BrassSoft
                }
                if (selected) {
                    drawCircle(
                        color = Brass.copy(alpha = 0.35f),
                        radius = 12f,
                        center = Offset(x, y)
                    )
                }
                drawCircle(
                    color = dotColor,
                    radius = if (selected) 6.5f else 4.5f,
                    center = Offset(x, y)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("20", "125", "500", "2k", "8k", "20k Hz").forEach { label ->
                Text(
                    text = label,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelSmall,
                    color = Titanium
                )
            }
        }
    }
}

private fun formatDb(value: Float): String {
    val sign = if (value > 0.05f) "+" else ""
    return String.format(Locale.US, "%s%.1f dB", sign, value)
}
