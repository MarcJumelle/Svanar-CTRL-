package com.svanar.control

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.svanar.control.ui.AppLocaleManager
import com.svanar.control.ui.MainViewModel
import com.svanar.control.ui.screens.ControlScreen
import com.svanar.control.ui.screens.EqualizerScreen
import com.svanar.control.ui.screens.GesturesScreen
import com.svanar.control.ui.screens.SpecsScreen
import com.svanar.control.ui.theme.Brass
import com.svanar.control.ui.theme.Graphite
import com.svanar.control.ui.theme.Ivory
import com.svanar.control.ui.theme.Obsidian
import com.svanar.control.ui.theme.SvanarTheme
import com.svanar.control.ui.theme.Titanium

private enum class SvanarTab(@StringRes val labelRes: Int, val icon: ImageVector) {
    CONTROL(R.string.tab_control, Icons.Outlined.Headphones),
    EQUALIZER(R.string.tab_equalizer, Icons.Outlined.Tune),
    GESTURES(R.string.tab_gestures, Icons.Outlined.TouchApp),
    SPECS(R.string.tab_specs, Icons.Outlined.Info)
}

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.applyPersistedLocale(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SvanarTheme {
                SvanarApp()
            }
        }
    }
}

@Composable
private fun SvanarApp(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bluetoothStatus by viewModel.bluetoothStatus.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val playingApps by viewModel.playingApps.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val mediaAccessGranted by viewModel.mediaAccessGranted.collectAsStateWithLifecycle()
    val volumeState by viewModel.volumeState.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(SvanarTab.CONTROL) }
    var dismissedOtherDevice by remember { mutableStateOf<String?>(null) }

    val connectedOtherDevice = if (bluetoothStatus.isConnected && !bluetoothStatus.isSvanar) {
        bluetoothStatus.deviceName ?: stringResource(R.string.unknown_device_fallback)
    } else {
        null
    }

    LaunchedEffect(connectedOtherDevice) {
        if (connectedOtherDevice == null) {
            dismissedOtherDevice = null
        }
    }

    if (connectedOtherDevice != null && dismissedOtherDevice != connectedOtherDevice) {
        AlertDialog(
            onDismissRequest = { dismissedOtherDevice = connectedOtherDevice },
            containerColor = Graphite,
            titleContentColor = Ivory,
            textContentColor = Titanium,
            title = { Text(stringResource(R.string.dialog_unknown_device_title)) },
            text = {
                Text(stringResource(R.string.dialog_unknown_device_body, connectedOtherDevice))
            },
            confirmButton = {
                Button(
                    onClick = { dismissedOtherDevice = connectedOtherDevice },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Brass,
                        contentColor = Obsidian
                    )
                ) {
                    Text(stringResource(R.string.dialog_confirm_ok))
                }
            }
        )
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.refreshBluetooth()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshNotificationPermission() }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.reloadFromStorage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = Obsidian,
        bottomBar = {
            NavigationBar(containerColor = Graphite) {
                SvanarTab.entries.forEach { tab ->
                    val label = stringResource(tab.labelRes)
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Brass,
                            selectedTextColor = Brass,
                            unselectedIconColor = Titanium,
                            unselectedTextColor = Titanium,
                            indicatorColor = Obsidian
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        val activeAudioApps = (playingApps + audioState.attachedAppNames).distinct()
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                SvanarTab.CONTROL -> ControlScreen(
                    settings = settings,
                    bluetoothStatus = bluetoothStatus,
                    audioState = audioState,
                    playingApps = playingApps,
                    mediaState = mediaState,
                    volumeState = volumeState,
                    mediaAccessGranted = mediaAccessGranted,
                    hasNotificationPermission = hasNotificationPermission,
                    activePresetName = viewModel.activePresetName(),
                    onRequestBluetoothPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            viewModel.refreshBluetooth()
                        }
                    },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenMediaAccessSettings = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onRefreshBluetooth = viewModel::refreshBluetooth,
                    onToggleEqService = viewModel::setEqServiceEnabled,
                    onToggleAutoSvanar = viewModel::setAutoEnableOnSvanar,
                    onSelectMode = viewModel::setListeningMode,
                    onMediaPrevious = viewModel::mediaPrevious,
                    onMediaPlayPause = viewModel::mediaPlayPause,
                    onMediaNext = viewModel::mediaNext,
                    onSetVolume = viewModel::setVolume,
                    onToggleMute = viewModel::toggleMute,
                    onSetManualBattery = viewModel::setManualBattery,
                    onToggleBatteryAlerts = viewModel::setBatteryAlertsEnabled,
                    onSelectBatteryAlertThreshold = viewModel::setBatteryAlertThreshold,
                    onSelectLanguage = { language ->
                        if (language.tag != settings.languageTag) {
                            viewModel.setLanguage(language)
                            (context as? Activity)?.recreate()
                        }
                    }
                )

                SvanarTab.EQUALIZER -> EqualizerScreen(
                    settings = settings,
                    presets = viewModel.allPresets(),
                    activeAudioApps = activeAudioApps,
                    onSetEqMode = viewModel::setEqMode,
                    onToggleBypass = viewModel::setBypass,
                    onApplyPreset = viewModel::applyPreset,
                    onSetBand = viewModel::setBandGain,
                    onSetPreamp = viewModel::setPreamp,
                    onSetPeqPreamp = viewModel::setPeqPreamp,
                    onUpdatePeqBand = viewModel::updatePeqBand,
                    onAddPeqBand = viewModel::addPeqBand,
                    onRemovePeqBand = viewModel::removePeqBand,
                    onResetPeqBands = viewModel::resetPeqBands,
                    onImportAutoEqUri = viewModel::importAutoEqFromUri,
                    onImportAutoEqClipboard = viewModel::importAutoEqFromClipboard,
                    onSaveCustomPreset = viewModel::saveCustomPreset,
                    onDeleteCustomPreset = viewModel::deleteCustomPreset,
                    onSetAutoPresetForApp = viewModel::setAutoPresetForApp,
                    onCopyWavelet = { viewModel.copyWaveletExport() },
                    onCopyApo = { viewModel.copyEqualizerApoExport() }
                )

                SvanarTab.GESTURES -> GesturesScreen()
                SvanarTab.SPECS -> SpecsScreen(bluetoothStatus = bluetoothStatus)
            }
        }
    }
}
