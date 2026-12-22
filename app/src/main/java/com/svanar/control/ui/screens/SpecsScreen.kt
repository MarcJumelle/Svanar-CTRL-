package com.svanar.control.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.svanar.control.BuildConfig
import com.svanar.control.bluetooth.BluetoothStatus
import com.svanar.control.data.SvanarSpecs
import com.svanar.control.ui.theme.BrassSoft
import com.svanar.control.ui.theme.Graphite
import com.svanar.control.ui.theme.Hairline
import com.svanar.control.ui.theme.Ivory
import com.svanar.control.ui.theme.Titanium

@Composable
fun SpecsScreen(bluetoothStatus: BluetoothStatus) {
    val codec = bluetoothStatus.codecInfo
    val btRows = buildList {
        add("Appareil" to (bluetoothStatus.deviceName ?: "Non connecté"))
        if (bluetoothStatus.isConnected) {
            add("Codec actif" to (codec.codecName ?: "Non rapporté"))
            codec.bitrateLabel?.let { add("Débit / qualité" to it) }
            codec.sampleRateLabel?.let { add("Échantillonnage" to it) }
            codec.bitDepthLabel?.let { add("Profondeur" to it) }
            codec.channelModeLabel?.let { add("Canal" to it) }
            add("Puissance signal (RSSI)" to "Non exposée par Android")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Bluetooth connection card
        Surface(
            color = Graphite,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Connexion Bluetooth", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (bluetoothStatus.isConnected) {
                        "Informations A2DP en temps réel"
                    } else {
                        "Connectez vos écouteurs pour lire le codec actif"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = BrassSoft
                )
                Spacer(modifier = Modifier.height(12.dp))

                btRows.forEachIndexed { index, (label, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Text(
                            text = value,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (value == "Non exposée par Android") Titanium else Ivory,
                            textAlign = TextAlign.End
                        )
                    }
                    if (index < btRows.lastIndex) {
                        HorizontalDivider(color = Hairline)
                    }
                }
            }
        }

        // Hardware specs card
        Surface(
            color = Graphite,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Fiche technique", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "HIFIMAN Svanar Wireless · 1re génération",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrassSoft
                )
                Spacer(modifier = Modifier.height(14.dp))

                SvanarSpecs.specs.forEachIndexed { index, spec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = spec.label,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = spec.value,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = Ivory,
                                textAlign = TextAlign.End
                            )
                            spec.note?.let { note ->
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }
                    if (index < SvanarSpecs.specs.lastIndex) {
                        HorizontalDivider(color = Hairline)
                    }
                }
            }
        }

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
                Text("À propos du moteur EQ", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Utilise l’API native Android DynamicsProcessing (API 28+) pour appliquer " +
                        "un égaliseur 10 bandes avec limiteur anti-écrêtage sur vos applications " +
                        "audio en Bluetooth.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
