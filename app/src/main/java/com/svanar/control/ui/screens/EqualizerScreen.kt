package com.svanar.control.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.svanar.control.data.EqPreset
import com.svanar.control.data.PersistedSettings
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
    onToggleBypass: (Boolean) -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onSetBand: (Int, Float) -> Unit,
    onSetPreamp: (Float) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onCopyWavelet: () -> Unit
) {
    val scrollState = rememberScrollState()
    val presetScroll = rememberScrollState()
    var newPresetName by remember { mutableStateOf("") }
    var showSaveRow by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }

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
                        Text("Égaliseur 10 bandes", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "DynamicsProcessing · ±12 dB",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedButton(
                        onClick = { onToggleBypass(!settings.bypass) },
                        border = BorderStroke(1.dp, if (settings.bypass) Titanium else Brass),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (settings.bypass) "Inactif" else "Actif (A/B)",
                            color = if (settings.bypass) Titanium else BrassSoft
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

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
                            label = { Text(preset.name, maxLines = 1) },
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
                            text = if (showSaveRow) "Annuler" else "+ Enregistrer ce profil",
                            color = Brass
                        )
                    }
                    val currentCustom = presets.firstOrNull {
                        it.id == settings.activePresetId && it.isCustom
                    }
                    if (currentCustom != null) {
                        TextButton(onClick = { onDeleteCustomPreset(currentCustom.id) }) {
                            Text("Supprimer", color = AlertCoral)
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
                            placeholder = { Text("Nom du profil") },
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
                            Text("Sauver", fontWeight = FontWeight.SemiBold)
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
                        text = "Préamp",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(54.dp)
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
            }
        }

        // Export to Wavelet / AutoEQ
        Surface(
            color = Graphite,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Export AutoEQ / Wavelet", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Copie la courbe exacte au format GraphicEQ compatible Wavelet / Equalizer APO.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        onCopyWavelet()
                        copiedFeedback = true
                    },
                    border = BorderStroke(1.dp, Brass),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (copiedFeedback) "GraphicEQ copié dans le presse-papiers" else "Copier pour Wavelet",
                        color = BrassSoft
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

private fun formatDb(value: Float): String {
    val sign = if (value > 0.05f) "+" else ""
    return String.format(Locale.US, "%s%.1f dB", sign, value)
}
