@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.stambulo.caretrack.R
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.uilib.component.CareTrackDeviceIllustration
import com.stambulo.caretrack.uilib.component.CareTrackInfoChip
import com.stambulo.caretrack.uilib.component.CareTrackStatusIndicator
import com.stambulo.caretrack.uilib.component.CareTrackStatusTone
import com.stambulo.caretrack.uilib.component.CareTrackSurfaceCard

@Composable
fun TrackerCard(
    tracker: TrackerListItemUiModel,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    CareTrackSurfaceCard(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("tracker-card-${tracker.deviceId}"),
        onClick = onClick?.takeIf { tracker.isDetailsAvailable },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(CareTrackTokens.spacing.large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CareTrackDeviceIllustration(
                painter = painterResource(tracker.illustration.drawableResource()),
                contentDescription = null,
            )
            Spacer(Modifier.width(CareTrackTokens.spacing.large))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
            ) {
                Text(
                    text = tracker.name,
                    style = CareTrackTokens.typography.cardTitle,
                    color = CareTrackTokens.colors.textPrimary,
                    maxLines = 1,
                )
                CareTrackStatusIndicator(
                    label = tracker.connectionLabel,
                    tone = tracker.connectionState.statusTone(),
                )
                Text(
                    text = tracker.lastSeenLabel,
                    style = CareTrackTokens.typography.caption,
                    color = CareTrackTokens.colors.textMuted,
                    maxLines = 1,
                )
                if (tracker.isDetailsAvailable) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
                    ) {
                        CareTrackInfoChip(
                            text = stringResource(R.string.battery_value, tracker.batteryLabel),
                        )
                        CareTrackInfoChip(
                            text = stringResource(R.string.tracking_mode_value, tracker.trackingModeLabel),
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
        }
    }
}

@DrawableRes
private fun DeviceIllustration.drawableResource(): Int =
    when (this) {
        DeviceIllustration.Lavender -> R.drawable.caretrack_device_lavender
        DeviceIllustration.Mint -> R.drawable.caretrack_device_mint
        DeviceIllustration.Peach -> R.drawable.caretrack_device_peach
    }

private fun TrackerConnectionUiState.statusTone(): CareTrackStatusTone =
    when (this) {
        TrackerConnectionUiState.Online -> CareTrackStatusTone.Positive
        TrackerConnectionUiState.ConnectionLost -> CareTrackStatusTone.Warning
        TrackerConnectionUiState.Offline -> CareTrackStatusTone.Negative
    }
