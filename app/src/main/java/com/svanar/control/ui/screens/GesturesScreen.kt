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
import com.svanar.control.ui.theme.BrassSoft
import com.svanar.control.ui.theme.Graphite
import com.svanar.control.ui.theme.Hairline
import com.svanar.control.ui.theme.Titanium

private data class LocalizedGestureRow(
    @StringRes val sideRes: Int,
    @StringRes val tapRes: Int,
    @StringRes val actionRes: Int,
    @StringRes val detailRes: Int
)

private val gestureRows = listOf(
    LocalizedGestureRow(R.string.gesture_1_side, R.string.gesture_1_tap, R.string.gesture_1_action, R.string.gesture_1_detail),
    LocalizedGestureRow(R.string.gesture_2_side, R.string.gesture_2_tap, R.string.gesture_2_action, R.string.gesture_2_detail),
    LocalizedGestureRow(R.string.gesture_3_side, R.string.gesture_3_tap, R.string.gesture_3_action, R.string.gesture_3_detail),
    LocalizedGestureRow(R.string.gesture_4_side, R.string.gesture_4_tap, R.string.gesture_4_action, R.string.gesture_4_detail),
    LocalizedGestureRow(R.string.gesture_5_side, R.string.gesture_5_tap, R.string.gesture_5_action, R.string.gesture_5_detail),
    LocalizedGestureRow(R.string.gesture_6_side, R.string.gesture_6_tap, R.string.gesture_6_action, R.string.gesture_6_detail)
)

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
                Text(stringResource(R.string.gestures_title), style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.gestures_subtitle),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(14.dp))

                gestureRows.forEachIndexed { index, gesture ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(stringResource(gesture.actionRes), style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(stringResource(gesture.detailRes), style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(gesture.tapRes),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrassSoft,
                                textAlign = TextAlign.End
                            )
                            Text(
                                text = stringResource(gesture.sideRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = Titanium
                            )
                        }
                    }
                    if (index < gestureRows.lastIndex) {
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
                Text(stringResource(R.string.gestures_reset_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.gestures_reset_body),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
