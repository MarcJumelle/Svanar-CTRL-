package com.svanar.control

import android.Manifest
import android.os.Build
import android.os.Bundle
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
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.svanar.control.ui.MainViewModel
import com.svanar.control.ui.screens.ControlScreen
import com.svanar.control.ui.screens.EqualizerScreen
import com.svanar.control.ui.screens.GesturesScreen
import com.svanar.control.ui.screens.SpecsScreen
import com.svanar.control.ui.theme.Brass
import com.svanar.control.ui.theme.Graphite
import com.svanar.control.ui.theme.Obsidian
import com.svanar.control.ui.theme.SvanarTheme
import com.svanar.control.ui.theme.Titanium

private enum class SvanarTab(val label: String, val icon: ImageVector) {
    CONTROL("Contrôle", Icons.Outlined.Headphones),
    EQUALIZER("Égaliseur", Icons.Outlined.Tune),
    GESTURES("Gestes", Icons.Outlined.TouchApp),
    SPECS("Specs", Icons.Outlined.Info)
}

class MainActivity : ComponentActivity() {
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
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bluetoothStatus by viewModel.bluetoothStatus.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(SvanarTab.CONTROL) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.refreshBluetooth()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Service runs regardless */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = Obsidian,
        bottomBar = {
            NavigationBar(containerColor = Graphite) {
                SvanarTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) },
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
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                SvanarTab.CONTROL -> ControlScreen(
                    settings = settings,
                    bluetoothStatus = bluetoothStatus,
                    audioState = audioState,
                    activePresetName = viewModel.activePresetName(),
                    onRequestBluetoothPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            viewModel.refreshBluetooth()
                        }
                    },
                    onRefreshBluetooth = viewModel::refreshBluetooth,
                    onToggleEqService = viewModel::setEqServiceEnabled,
                    onToggleGlobalSession = viewModel::setGlobalSessionEnabled,
                    onToggleAutoSvanar = viewModel::setAutoEnableOnSvanar,
                    onSelectMode = viewModel::setListeningMode,
                    onSetManualBattery = viewModel::setManualBattery,
                    onRechargeFromCase = viewModel::rechargeFromCase,
                    onResetCaseFull = viewModel::resetCaseFull
                )

                SvanarTab.EQUALIZER -> EqualizerScreen(
                    settings = settings,
                    presets = viewModel.allPresets(),
                    onToggleBypass = viewModel::setBypass,
                    onApplyPreset = viewModel::applyPreset,
                    onSetBand = viewModel::setBandGain,
                    onSetPreamp = viewModel::setPreamp,
                    onSaveCustomPreset = viewModel::saveCustomPreset,
                    onDeleteCustomPreset = viewModel::deleteCustomPreset,
                    onCopyWavelet = { viewModel.copyWaveletExport() }
                )

                SvanarTab.GESTURES -> GesturesScreen()
                SvanarTab.SPECS -> SpecsScreen()
            }
        }
    }
}
