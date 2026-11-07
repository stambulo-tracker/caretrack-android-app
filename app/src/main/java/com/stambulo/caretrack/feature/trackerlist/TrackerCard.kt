@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.uilib.component.CareTrackStatusIndicator
import com.stambulo.caretrack.uilib.component.CareTrackStatusTone
import com.stambulo.caretrack.uilib.component.CareTrackSurfaceCard

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackerCard(
    tracker: TrackerListItemUiModel,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    CareTrackSurfaceCard(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("tracker-card-${tracker.deviceId}")
                .then(
                    if (onClick != null &&
                        onLongClick != null
                    ) {
                        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                    } else {
                        Modifier
                    },
                ),
        onClick = if (onLongClick == null) onClick else null,
    ) {
        Column(modifier = Modifier.padding(CareTrackTokens.spacing.large)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(62.dp).heightIn(min = 90.dp), contentAlignment = Alignment.Center) {
                    TrackingModeIcon(tracker.trackingModeLabel.takeIf { tracker.isDetailsAvailable })
                }
                Spacer(Modifier.width(CareTrackTokens.spacing.large))
                Column(
                    modifier = Modifier.weight(1f).align(Alignment.Top).padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
                ) {
                    Text(
                        text = tracker.name,
                        style = CareTrackTokens.typography.cardTitle,
                        color = CareTrackTokens.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CareTrackStatusIndicator(tracker.connectionLabel, tracker.connectionState.statusTone())
                    Text(
                        text = tracker.lastSeenLabel,
                        style = CareTrackTokens.typography.caption,
                        color = CareTrackTokens.colors.textMuted,
                    )
                }
            }
            if (tracker.isDetailsAvailable) TrackingCardFooter(tracker)
        }
    }
}

@Composable
private fun TrackingCardFooter(tracker: TrackerListItemUiModel) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 78.dp).heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.medium),
    ) {
        Text(
            text = trackingFrequencyLabel(tracker.trackingModeLabel),
            modifier = Modifier.weight(1f),
            style = CareTrackTokens.typography.chip,
            color = CareTrackTokens.colors.positive,
            textAlign = TextAlign.Center,
        )
        Text(
            text = tracker.batteryLabel,
            modifier = Modifier.widthIn(min = 50.dp),
            style = CareTrackTokens.typography.chip,
            color = CareTrackTokens.colors.textSecondary,
            textAlign = TextAlign.End,
        )
    }
}

private fun TrackerConnectionUiState.statusTone(): CareTrackStatusTone =
    when (this) {
        TrackerConnectionUiState.Online -> CareTrackStatusTone.Positive
        TrackerConnectionUiState.ConnectionLost -> CareTrackStatusTone.Warning
        TrackerConnectionUiState.Offline -> CareTrackStatusTone.Negative
    }
