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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.svanar.control.audio.AudioEngineState
import com.svanar.control.audio.MediaPlaybackState
import com.svanar.control.audio.VolumeState
import com.svanar.control.bluetooth.BatteryAlertEvaluator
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
    mediaState: MediaPlaybackState,
    volumeState: VolumeState,
    mediaAccessGranted: Boolean,
    hasNotificationPermission: Boolean,
    activePresetName: String,
    onRequestBluetoothPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenMediaAccessSettings: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    onToggleEqService: (Boolean) -> Unit,
    onToggleAutoSvanar: (Boolean) -> Unit,
    onSelectMode: (ListeningMode) -> Unit,
    onMediaPrevious: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onSetVolume: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onSetManualBattery: (Int) -> Unit,
    onToggleBatteryAlerts: (Boolean) -> Unit,
    onSelectBatteryAlertThreshold: (Int) -> Unit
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
                    Text(
                        text = when {
                            bluetoothStatus.bleControlReady -> "Mode d’écoute (contrôle BLE)"
                            bluetoothStatus.bleModeSynced -> "Mode d’écoute (BLE en direct)"
                            else -> "Mode d’écoute (suivi)"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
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
                Text(
                    text = if (bluetoothStatus.bleControlReady) {
                        "Commande directe BLE active (0xFF77) — l’appui long 3 s à gauche reste actif."
                    } else {
                        settings.listeningMode.hardwareHint
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Media & volume card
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
                    Text("Lecture & volume", style = MaterialTheme.typography.titleMedium)
                    mediaState.summaryLine?.let { summary ->
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrassSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(start = 12.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = onMediaPrevious,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Obsidian,
                            contentColor = Ivory
                        ),
                        modifier = Modifier.size(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Piste précédente",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    FilledIconButton(
                        onClick = onMediaPlayPause,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Brass,
                            contentColor = Obsidian
                        ),
                        modifier = Modifier.size(60.dp)
                    ) {
                        Icon(
                            imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (mediaState.isPlaying) "Pause" else "Lecture",
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    FilledIconButton(
                        onClick = onMediaNext,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Obsidian,
                            contentColor = Ivory
                        ),
                        modifier = Modifier.size(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Piste suivante",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Hairline)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val volumeIcon = when {
                        volumeState.isMuted || volumeState.current == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                        volumeState.percent < 50 -> Icons.AutoMirrored.Rounded.VolumeDown
                        else -> Icons.AutoMirrored.Rounded.VolumeUp
                    }
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = volumeIcon,
                            contentDescription = if (volumeState.isMuted) "Rétablir le son" else "Couper le son",
                            tint = if (volumeState.isMuted) Titanium else Brass
                        )
                    }
                    Slider(
                        value = volumeState.current.toFloat(),
                        onValueChange = { onSetVolume(it.roundToInt()) },
                        valueRange = 0f..volumeState.max.coerceAtLeast(1).toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = Brass,
                            activeTrackColor = Brass,
                            inactiveTrackColor = Obsidian
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${volumeState.percent} %",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        color = Ivory,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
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
                        color = if (effectiveBattery <= settings.batteryAlertThreshold) AlertCoral else Brass,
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
                val detailedBatteries = listOfNotNull(
                    bluetoothStatus.leftBatteryPercent?.let { "Gauche" to it },
                    bluetoothStatus.rightBatteryPercent?.let { "Droit" to it },
                    bluetoothStatus.caseBatteryPercent?.let { "Boîtier" to it }
                )
                if (detailedBatteries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        detailedBatteries.forEach { (label, percent) ->
                            BatteryTile(
                                label = label,
                                percent = percent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Hairline)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Alertes batterie faible", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (settings.batteryAlertsEnabled) {
                                "Notification à ${settings.batteryAlertThreshold} % (une fois par décharge)."
                            } else {
                                "Désactivées."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = settings.batteryAlertsEnabled,
                        onCheckedChange = onToggleBatteryAlerts,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian,
                            checkedTrackColor = Brass
                        )
                    )
                }
                if (settings.batteryAlertsEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Obsidian)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BatteryAlertEvaluator.SUPPORTED_THRESHOLDS.forEach { threshold ->
                            val selected = settings.batteryAlertThreshold == threshold
                            Button(
                                onClick = { onSelectBatteryAlertThreshold(threshold) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) Brass else Obsidian,
                                    contentColor = if (selected) Obsidian else Titanium
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$threshold %",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (!hasNotificationPermission) {
                        TextButton(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Autoriser les notifications pour recevoir les alertes",
                                color = BrassSoft
                            )
                        }
                    }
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
