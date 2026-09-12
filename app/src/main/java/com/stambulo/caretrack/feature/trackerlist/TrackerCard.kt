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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.stambulo.caretrack.R
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.uilib.component.CtDeviceIllustration
import com.stambulo.caretrack.uilib.component.CtInfoChip
import com.stambulo.caretrack.uilib.component.CtStatusIndicator
import com.stambulo.caretrack.uilib.component.CtStatusTone
import com.stambulo.caretrack.uilib.component.CtSurfaceCard

@Composable
fun TrackerCard(
    tracker: TrackerListItemUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CtSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(CareTrackTokens.spacing.large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CtDeviceIllustration(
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
                CtStatusIndicator(
                    label = tracker.connectionLabel,
                    tone = tracker.connectionState.statusTone(),
                )
                Text(
                    text = tracker.lastSeenLabel,
                    style = CareTrackTokens.typography.caption,
                    color = CareTrackTokens.colors.textMuted,
                    maxLines = 1,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
                ) {
                    CtInfoChip(
                        text = stringResource(R.string.battery_value, tracker.batteryLabel),
                    )
                    CtInfoChip(
                        text = stringResource(R.string.tracking_mode_value, tracker.trackingModeLabel),
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
        }
    }
}

@DrawableRes
private fun DeviceIllustration.drawableResource(): Int =
    when (this) {
        DeviceIllustration.Lavender -> R.drawable.ct_device_lavender
        DeviceIllustration.Mint -> R.drawable.ct_device_mint
        DeviceIllustration.Peach -> R.drawable.ct_device_peach
    }

private fun TrackerConnectionUiState.statusTone(): CtStatusTone =
    when (this) {
        TrackerConnectionUiState.Online -> CtStatusTone.Positive
        TrackerConnectionUiState.ConnectionLost -> CtStatusTone.Warning
        TrackerConnectionUiState.Offline -> CtStatusTone.Negative
    }
