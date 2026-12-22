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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.svanar.control.data.SvanarSpecs
import com.svanar.control.ui.theme.BrassSoft
import com.svanar.control.ui.theme.Graphite
import com.svanar.control.ui.theme.Hairline
import com.svanar.control.ui.theme.Titanium

@Composable
fun GesturesScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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
                Text("Commandes tactiles", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Gestes matériels officiels · HIFIMAN Svanar Wireless (1re gén.)",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(14.dp))

                SvanarSpecs.gestures.forEachIndexed { index, gesture ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(gesture.action, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(gesture.detail, style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            Text(
                                text = gesture.gestureLabel,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrassSoft,
                                textAlign = TextAlign.End
                            )
                            Text(
                                text = gesture.sideLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Titanium
                            )
                        }
                    }
                    if (index < SvanarSpecs.gestures.lastIndex) {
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Réinitialisation Bluetooth", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Replacez les deux écouteurs dans le boîtier ouvert et maintenez le bouton " +
                        "pendant ~10 s jusqu’au clignotement du témoin lumineux. Oubliez ensuite " +
                        "l’appareil dans les réglages Bluetooth du téléphone.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
