package com.svanar.control.ui.screens

import androidx.annotation.StringRes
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.svanar.control.R
import com.svanar.control.bluetooth.BluetoothStatus
import com.svanar.control.ui.theme.BrassSoft
import com.svanar.control.ui.theme.Graphite
import com.svanar.control.ui.theme.Hairline
import com.svanar.control.ui.theme.Ivory
import com.svanar.control.ui.theme.Titanium

private data class LocalizedSpecRow(
    @StringRes val labelRes: Int,
    @StringRes val valueRes: Int,
    @StringRes val noteRes: Int? = null
)

private val hardwareSpecRows = listOf(
    LocalizedSpecRow(R.string.spec_1_label, R.string.spec_1_value),
    LocalizedSpecRow(R.string.spec_2_label, R.string.spec_2_value, R.string.spec_2_note),
    LocalizedSpecRow(R.string.spec_3_label, R.string.spec_3_value, R.string.spec_3_note),
    LocalizedSpecRow(R.string.spec_4_label, R.string.spec_4_value, R.string.spec_4_note),
    LocalizedSpecRow(R.string.spec_5_label, R.string.spec_5_value),
    LocalizedSpecRow(R.string.spec_6_label, R.string.spec_6_value),
    LocalizedSpecRow(R.string.spec_7_label, R.string.spec_7_value),
    LocalizedSpecRow(R.string.spec_8_label, R.string.spec_8_value),
    LocalizedSpecRow(R.string.spec_9_label, R.string.spec_9_value),
    LocalizedSpecRow(R.string.spec_10_label, R.string.spec_10_value, R.string.spec_10_note),
    LocalizedSpecRow(R.string.spec_11_label, R.string.spec_11_value)
)

@Composable
fun SpecsScreen(bluetoothStatus: BluetoothStatus) {
    val deviceValue = bluetoothStatus.deviceName ?: stringResource(R.string.specs_not_connected)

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
                Text(stringResource(R.string.specs_title), style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.specs_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = BrassSoft
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.specs_device_label),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    )
                    Text(
                        text = deviceValue,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (bluetoothStatus.deviceName != null) Ivory else Titanium,
                        textAlign = TextAlign.End
                    )
                }
                HorizontalDivider(color = Hairline)

                hardwareSpecRows.forEachIndexed { index, spec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(spec.labelRes),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(spec.valueRes),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = Ivory,
                                textAlign = TextAlign.End
                            )
                            spec.noteRes?.let { noteRes ->
                                Text(
                                    text = stringResource(noteRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }
                    if (index < hardwareSpecRows.lastIndex) {
                        HorizontalDivider(color = Hairline)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
