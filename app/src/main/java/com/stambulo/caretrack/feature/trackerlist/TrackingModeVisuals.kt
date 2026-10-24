@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stambulo.caretrack.R
import com.stambulo.caretrack.designtokens.CareTrackTokens

@Composable
internal fun TrackingModeIcon(
    mode: String?,
    modifier: Modifier = Modifier,
    color: Color = CareTrackTokens.colors.positive,
) {
    val drawable =
        when (mode) {
            "IDLE" -> R.drawable.tracking_mode_idle
            "COARSE" -> R.drawable.tracking_mode_coarse
            "MEDIUM" -> R.drawable.tracking_mode_medium
            "PRECISE" -> R.drawable.tracking_mode_precise
            else -> null
        }
    Box(modifier = modifier.size(44.dp), contentAlignment = Alignment.Center) {
        if (drawable == null) {
            Text("—", color = CareTrackTokens.colors.textMuted)
        } else {
            Image(
                painter = painterResource(drawable),
                contentDescription = null,
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
internal fun trackingFrequencyLabel(mode: String): String {
    val interval =
        when (mode) {
            "IDLE" -> R.string.device_mode_idle
            "COARSE" -> R.string.device_mode_coarse
            "MEDIUM" -> R.string.device_mode_medium
            "PRECISE" -> R.string.device_mode_precise
            else -> null
        }
    val intervalLabel = interval?.let { stringResource(it) }
    return if (intervalLabel == null) mode else stringResource(R.string.tracking_frequency_value, mode, intervalLabel)
}
