package com.svanar.control.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.svanar.control.R
import com.svanar.control.audio.AudioEngineState
import com.svanar.control.audio.MediaPlaybackState
import com.svanar.control.audio.VolumeState
import com.svanar.control.bluetooth.BatteryAlertEvaluator
import com.svanar.control.bluetooth.BluetoothStatus
import com.svanar.control.data.ListeningMode
import com.svanar.control.data.PersistedSettings
import com.svanar.control.ui.AppLanguage
import com.svanar.control.ui.formatDurationLocalized
import com.svanar.control.ui.localizedLabel
import com.svanar.control.ui.localizedShortLabel
import com.svanar.control.ui.localizedSummary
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
    onSelectBatteryAlertThreshold: (Int) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val effectiveBattery = bluetoothStatus.batteryPercent ?: settings.manualBatteryPercent
    val batterySource = if (bluetoothStatus.batteryPercent != null) {
        stringResource(R.string.control_battery_source_earbuds)
    } else {
        stringResource(R.string.control_battery_source_manual)
    }
    val svanarConnected = bluetoothStatus.isSvanar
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.control_generation),
                            style = MaterialTheme.typography.bodySmall,
                            color = BrassSoft
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Svanar Wireless",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    LanguageSelectorButton(
                        selectedTag = settings.languageTag,
                        onSelectLanguage = onSelectLanguage
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                val statusText = when {
                    !bluetoothStatus.hasPermission -> stringResource(R.string.control_bt_permission_needed)
                    bluetoothStatus.isSvanar -> stringResource(
                        R.string.control_bt_connected_svanar,
                        bluetoothStatus.deviceName.orEmpty()
                    )
                    bluetoothStatus.isConnected -> stringResource(
                        R.string.control_bt_connected_other,
                        bluetoothStatus.deviceName.orEmpty()
                    )
                    else -> stringResource(R.string.control_bt_disconnected)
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
                        Text(stringResource(R.string.control_bt_authorize), fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    OutlinedButton(
                        onClick = onRefreshBluetooth,
                        border = BorderStroke(1.dp, Hairline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.control_bt_refresh), color = Ivory)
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
                        Text(stringResource(R.string.control_eq_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (settings.eqServiceEnabled && !settings.bypass) {
                                stringResource(R.string.control_eq_active, activePresetName)
                            } else if (settings.bypass) {
                                stringResource(R.string.control_eq_bypassed)
                            } else {
                                stringResource(R.string.control_eq_paused)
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
                            text = stringResource(R.string.control_allow_media_detection),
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
                        Text(stringResource(R.string.control_auto_svanar_title), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(R.string.control_auto_svanar_subtitle),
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
                Column(modifier = Modifier.alpha(if (svanarConnected) 1f else 0.42f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.control_listening_mode_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (svanarConnected) Ivory else Titanium
                        )
                        Text(
                            text = stringResource(R.string.control_hours_max, settings.listeningMode.maxHours.roundToInt()),
                            style = MaterialTheme.typography.labelMedium,
                            color = Titanium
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
                                enabled = svanarConnected,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) Brass else Obsidian,
                                    contentColor = if (active) Obsidian else Titanium,
                                    disabledContainerColor = if (active) Hairline else Obsidian,
                                    disabledContentColor = Titanium
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = mode.localizedShortLabel(context),
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = settings.listeningMode.localizedSummary(context),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (svanarConnected) Ivory else Titanium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.control_mode_hint_3s),
                        style = MaterialTheme.typography.bodySmall,
                        color = Titanium
                    )
                }
                if (!svanarConnected) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.control_connect_svanar_required),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = BrassSoft
                    )
                }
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
                    Text(stringResource(R.string.control_media_title), style = MaterialTheme.typography.titleMedium)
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
                            contentDescription = stringResource(R.string.control_prev_track),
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
                            contentDescription = stringResource(
                                if (mediaState.isPlaying) R.string.control_pause else R.string.control_play
                            ),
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
                            contentDescription = stringResource(R.string.control_next_track),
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
                            contentDescription = stringResource(
                                if (volumeState.isMuted) R.string.control_unmute else R.string.control_mute
                            ),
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
                Column(modifier = Modifier.alpha(if (svanarConnected) 1f else 0.42f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.control_battery_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (svanarConnected) Ivory else Titanium
                            )
                            Text(batterySource, style = MaterialTheme.typography.bodySmall, color = Titanium)
                        }
                        Text(
                            text = "$effectiveBattery %",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                !svanarConnected -> Titanium
                                effectiveBattery <= settings.batteryAlertThreshold -> AlertCoral
                                else -> Brass
                            },
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(
                            R.string.control_battery_remaining,
                            formatDurationLocalized(context, remainingMin),
                            settings.listeningMode.localizedLabel(context)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = Titanium
                    )
                    if (bluetoothStatus.batteryPercent == null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = settings.manualBatteryPercent.toFloat(),
                            onValueChange = { onSetManualBattery(it.roundToInt()) },
                            enabled = svanarConnected,
                            valueRange = 0f..100f,
                            steps = 19,
                            colors = SliderDefaults.colors(
                                thumbColor = Brass,
                                activeTrackColor = Brass,
                                disabledThumbColor = Titanium,
                                disabledActiveTrackColor = Hairline,
                                disabledInactiveTrackColor = Obsidian
                            )
                        )
                    }
                    val detailedBatteries = listOfNotNull(
                        bluetoothStatus.leftBatteryPercent?.let { stringResource(R.string.battery_left) to it },
                        bluetoothStatus.rightBatteryPercent?.let { stringResource(R.string.battery_right) to it },
                        bluetoothStatus.caseBatteryPercent?.let { stringResource(R.string.battery_case) to it }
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
                            Text(
                                text = stringResource(R.string.control_battery_alerts_title),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (svanarConnected) Ivory else Titanium
                            )
                            Text(
                                text = if (settings.batteryAlertsEnabled) {
                                    stringResource(R.string.control_battery_alerts_on, settings.batteryAlertThreshold)
                                } else {
                                    stringResource(R.string.control_battery_alerts_off)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Titanium
                            )
                        }
                        Switch(
                            checked = settings.batteryAlertsEnabled,
                            onCheckedChange = onToggleBatteryAlerts,
                            enabled = svanarConnected,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian,
                                checkedTrackColor = Brass,
                                disabledCheckedThumbColor = Obsidian,
                                disabledCheckedTrackColor = Hairline,
                                disabledUncheckedThumbColor = Titanium,
                                disabledUncheckedTrackColor = Obsidian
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
                                    enabled = svanarConnected,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selected) Brass else Obsidian,
                                        contentColor = if (selected) Obsidian else Titanium,
                                        disabledContainerColor = if (selected) Hairline else Obsidian,
                                        disabledContentColor = Titanium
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
                                enabled = svanarConnected,
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.control_allow_notifications),
                                    color = if (svanarConnected) BrassSoft else Titanium
                                )
                            }
                        }
                    }
                }
                if (!svanarConnected) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.control_connect_svanar_required),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = BrassSoft
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun LanguageSelectorButton(
    selectedTag: String,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLang = AppLanguage.fromTag(selectedTag)
    val resolvedLang = AppLanguage.resolvedForTag(selectedTag)
    val selectorCd = stringResource(R.string.lang_selector_cd)

    Box {
        Surface(
            color = Obsidian,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .semantics { contentDescription = selectorCd }
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = resolvedLang.flag,
                    fontSize = 16.sp
                )
                Text(
                    text = resolvedLang.shortCode,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelMedium,
                    color = BrassSoft
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = Titanium,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Graphite
        ) {
            AppLanguage.entries.forEach { lang ->
                val isSelected = selectedLang == lang
                val label = if (lang == AppLanguage.SYSTEM) {
                    stringResource(R.string.lang_system)
                } else {
                    lang.nativeLabel
                }
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = lang.flag, fontSize = 18.sp)
                            Text(
                                text = label,
                                color = if (isSelected) Brass else Ivory,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    },
                    trailingIcon = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Brass,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectLanguage(lang)
                    }
                )
            }
        }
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
