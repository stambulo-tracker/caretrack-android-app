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
import com.stambulo.caretrack.data.repository.TrackingMode
import com.stambulo.caretrack.designtokens.CareTrackTokens

internal data class TrackingModeVisuals(
    val mode: TrackingMode,
    val label: String,
    val intervalLabel: Int,
    val icon: Int,
)

internal val trackingModeUiValues =
    listOf(
        TrackingModeVisuals(TrackingMode.IDLE, "STOP", R.string.device_mode_stop, R.drawable.tracking_mode_idle),
        TrackingModeVisuals(TrackingMode.COARSE, "ECO", R.string.device_mode_eco, R.drawable.tracking_mode_coarse),
        TrackingModeVisuals(
            TrackingMode.MEDIUM,
            "COARSE",
            R.string.device_mode_coarse,
            R.drawable.tracking_mode_medium,
        ),
        TrackingModeVisuals(
            TrackingMode.PRECISE,
            "PRECISE",
            R.string.device_mode_precise,
            R.drawable.tracking_mode_precise,
        ),
    )

internal fun TrackingMode.toUi(): TrackingModeVisuals = trackingModeUiValues.first { it.mode == this }

internal fun String.modeUi(): TrackingModeVisuals? = trackingModeUiValues.firstOrNull { it.mode.name == this }

internal fun String.toTrackingModeUiLabel(): String = modeUi()?.label ?: this

@Composable
internal fun TrackingModeIcon(
    mode: String?,
    modifier: Modifier = Modifier,
    color: Color = CareTrackTokens.colors.positive,
) {
    val drawable = mode?.modeUi()?.icon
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
    val presentation = mode.modeUi() ?: return mode
    return stringResource(
        R.string.tracking_frequency_value,
        presentation.label,
        stringResource(presentation.intervalLabel),
    )
}
