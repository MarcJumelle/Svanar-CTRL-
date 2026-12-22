package com.svanar.control.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.svanar.control.audio.AudioEngineState
import com.svanar.control.bluetooth.BluetoothStatus
import com.svanar.control.data.ListeningMode
import com.svanar.control.data.PersistedSettings
import com.svanar.control.ui.theme.AlertCoral
import com.svanar.control.ui.theme.Brass
import com.svanar.control.ui.theme.BrassSoft
import com.svanar.control.ui.theme.Graphite
import com.svanar.control.ui.theme.Hairline
import com.svanar.control.ui.theme.Ivory
import com.svanar.control.ui.theme.Obsidian
import com.svanar.control.ui.theme.Titanium
import kotlin.math.roundToInt

@Composable
fun ControlScreen(
    settings: PersistedSettings,
    bluetoothStatus: BluetoothStatus,
    audioState: AudioEngineState,
    playingApps: List<String>,
    mediaAccessGranted: Boolean,
    activePresetName: String,
    onRequestBluetoothPermission: () -> Unit,
    onOpenMediaAccessSettings: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    onToggleEqService: (Boolean) -> Unit,
    onToggleAutoSvanar: (Boolean) -> Unit,
    onSelectMode: (ListeningMode) -> Unit,
    onSetManualBattery: (Int) -> Unit
) {
    val scrollState = rememberScrollState()
    val effectiveBattery = bluetoothStatus.batteryPercent ?: settings.manualBatteryPercent
    val batterySource = if (bluetoothStatus.batteryPercent != null) {
        "Batterie réelle Bluetooth (HFP)"
    } else {
        "Estimation manuelle"
    }
    val remainingMin = settings.listeningMode.estimateRemainingMinutes(effectiveBattery)
    val activeAudioApps = (playingApps + audioState.attachedAppNames).distinct()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Connection card
        Surface(
            color = Graphite,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "HIFIMAN · 1re génération",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrassSoft
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Svanar Wireless",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(6.dp))

                val statusText = when {
                    !bluetoothStatus.hasPermission -> "Permission Bluetooth requise pour la détection."
                    bluetoothStatus.isSvanar -> "Connecté · ${bluetoothStatus.deviceName}"
                    bluetoothStatus.isConnected -> "Autre appareil · ${bluetoothStatus.deviceName}"
                    else -> "Aucun écouteur Bluetooth connecté."
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (bluetoothStatus.isSvanar) Brass else Titanium
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (!bluetoothStatus.hasPermission) {
                    Button(
                        onClick = onRequestBluetoothPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = Brass, contentColor = Obsidian),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Autoriser le Bluetooth", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    OutlinedButton(
                        onClick = onRefreshBluetooth,
                        border = BorderStroke(1.dp, Hairline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Actualiser la connexion", color = Ivory)
                    }
                }
            }
        }

        // Global EQ service card (app-agnostic)
        Surface(
            color = Graphite,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Moteur EQ global", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (settings.eqServiceEnabled && !settings.bypass) {
                                "Actif · Profil « $activePresetName »"
                            } else if (settings.bypass) {
                                "Contourné (A/B)"
                            } else {
                                "En pause"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = settings.eqServiceEnabled,
                        onCheckedChange = onToggleEqService,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian,
                            checkedTrackColor = Brass
                        )
                    )
                }

                // Display active playing app names only when playback/audio session is active
                if (activeAudioApps.isNotEmpty()) {
                    Text(
                        text = activeAudioApps.joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = BrassSoft
                    )
                } else if (!mediaAccessGranted) {
                    TextButton(
                        onClick = onOpenMediaAccessSettings,
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Text(
                            text = "Autoriser la détection des apps en lecture",
                            color = BrassSoft
                        )
                    }
                }

                audioState.lastError?.let { error ->
                    Text(text = error, style = MaterialTheme.typography.bodySmall, color = AlertCoral)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Activer auto. pour Svanar", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Démarre l’EQ à la connexion Bluetooth.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = settings.autoEnableOnSvanar,
                        onCheckedChange = onToggleAutoSvanar,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian,
                            checkedTrackColor = Brass
                        )
                    )
                }
            }
        }

        // Listening mode tracker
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
                    Text("Mode d’écoute (suivi)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${settings.listeningMode.maxHours.roundToInt()} h max",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Obsidian)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ListeningMode.entries.forEach { mode ->
                        val active = settings.listeningMode == mode
                        Button(
                            onClick = { onSelectMode(mode) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) Brass else Obsidian,
                                contentColor = if (active) Obsidian else Titanium
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (mode == ListeningMode.TRANSPARENCY) "Transp." else mode.label,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = settings.listeningMode.summary, style = MaterialTheme.typography.bodySmall, color = Ivory)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = settings.listeningMode.hardwareHint, style = MaterialTheme.typography.bodySmall)
            }
        }

        // Battery card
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
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text("Autonomie", style = MaterialTheme.typography.titleMedium)
                        Text(batterySource, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = "$effectiveBattery %",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = if (effectiveBattery <= 20) AlertCoral else Brass,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Temps restant estimé : ${formatMinutes(remainingMin)} (${settings.listeningMode.label})",
                    style = MaterialTheme.typography.labelMedium
                )
                if (bluetoothStatus.batteryPercent == null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = settings.manualBatteryPercent.toFloat(),
                        onValueChange = { onSetManualBattery(it.roundToInt()) },
                        valueRange = 0f..100f,
                        steps = 19,
                        colors = SliderDefaults.colors(thumbColor = Brass, activeTrackColor = Brass)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BatteryTile(
                        label = "Gauche",
                        percent = bluetoothStatus.leftBatteryPercent,
                        modifier = Modifier.weight(1f)
                    )
                    BatteryTile(
                        label = "Droit",
                        percent = bluetoothStatus.rightBatteryPercent,
                        modifier = Modifier.weight(1f)
                    )
                    BatteryTile(
                        label = "Boîtier",
                        percent = bluetoothStatus.caseBatteryPercent,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (
                    bluetoothStatus.leftBatteryPercent == null &&
                    bluetoothStatus.rightBatteryPercent == null &&
                    bluetoothStatus.caseBatteryPercent == null
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Niveau séparé non transmis par le firmware Bluetooth (HFP global uniquement).",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun BatteryTile(
    label: String,
    percent: Int?,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Obsidian,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Hairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = percent?.let { "$it %" } ?: "—",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    percent == null -> Titanium
                    percent <= 20 -> AlertCoral
                    else -> Ivory
                },
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

private fun formatMinutes(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return if (h == 0) "$m min" else "${h} h ${m.toString().padStart(2, '0')}"
}
