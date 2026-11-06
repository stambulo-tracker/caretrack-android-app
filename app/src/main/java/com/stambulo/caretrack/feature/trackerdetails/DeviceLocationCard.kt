@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.stambulo.caretrack.R
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.uilib.component.CareTrackStatusIndicator
import com.stambulo.caretrack.uilib.component.CareTrackStatusTone
import com.stambulo.caretrack.uilib.component.CareTrackSurfaceCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun DeviceLocationCard(
    state: DeviceLocationState,
    mode: String,
    onRetry: () -> Unit,
    onOpenMap: (() -> Unit)? = null,
    isLastKnown: Boolean = false,
    isDisconnected: Boolean = false,
) {
    CareTrackSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(CareTrackTokens.spacing.large),
            verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
        ) {
            Text(
                stringResource(if (isLastKnown) R.string.location_last_known else R.string.location_title),
                style = CareTrackTokens.typography.sectionTitle,
            )
            if (state.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            val point = state.point
            if (point != null) {
                LocationCoordinates(point)
                if (isLastKnown) {
                    Text(stringResource(R.string.location_last_known_warning), color = CareTrackTokens.colors.negative)
                    if (isDisconnected) {
                        Text(
                            stringResource(R.string.location_device_disconnected),
                            color = CareTrackTokens.colors.negative,
                        )
                    }
                } else {
                    LocationFreshnessStatus(point, mode, state.evaluatedAtMillis)
                }
            } else if (!state.isLoading && !state.hasError) {
                Text(stringResource(R.string.location_empty), style = CareTrackTokens.typography.body)
            } else if (state.isLoading) {
                Text(stringResource(R.string.location_loading), style = CareTrackTokens.typography.caption)
            }
            if (point != null && onOpenMap != null) {
                TextButton(onClick = onOpenMap) { Text(stringResource(R.string.device_open_map)) }
            }
            if (state.hasError) {
                Text(
                    stringResource(if (point == null) R.string.location_error else R.string.location_cached_error),
                    color = CareTrackTokens.colors.warning,
                    style = CareTrackTokens.typography.caption,
                )
                TextButton(onClick = onRetry, enabled = !state.isLoading) { Text(stringResource(R.string.retry)) }
            }
        }
    }
}

@Composable
private fun LocationCoordinates(point: DeviceLocation) {
    val coordinates = String.format(Locale.US, "%.6f, %.6f", point.latitude, point.longitude)
    Text(
        stringResource(R.string.location_coordinates, coordinates),
        style = CareTrackTokens.typography.body,
    )
    val time =
        DateTimeFormatter
            .ofPattern("d MMM yyyy, HH:mm:ss", Locale.forLanguageTag("ru"))
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(point.timestamp))
    Text(stringResource(R.string.location_timestamp, time), style = CareTrackTokens.typography.caption)
    Text(
        point.accuracy?.let { stringResource(R.string.location_accuracy, it.roundToInt()) }
            ?: stringResource(R.string.location_accuracy_unknown),
        style = CareTrackTokens.typography.caption,
        color = CareTrackTokens.colors.textMuted,
    )
}

@Composable
private fun LocationFreshnessStatus(
    point: DeviceLocation,
    mode: String,
    nowMillis: Long,
) {
    val freshness = locationFreshness(point, mode, nowMillis)
    val (label, tone) =
        when (freshness) {
            LocationFreshness.Fresh -> R.string.location_fresh to CareTrackStatusTone.Positive
            LocationFreshness.Stale -> R.string.location_stale to CareTrackStatusTone.Warning
            LocationFreshness.Paused -> R.string.location_paused to CareTrackStatusTone.Neutral
            LocationFreshness.Future -> R.string.location_future to CareTrackStatusTone.Warning
        }
    CareTrackStatusIndicator(stringResource(label), tone)
    val explanation =
        when (freshness) {
            LocationFreshness.Paused -> stringResource(R.string.location_idle_note)
            LocationFreshness.Future -> stringResource(R.string.location_clock_note)
            else -> stringResource(R.string.location_freshness_note, locationFreshnessWindow(mode) / MINUTE_MS)
        }
    Text(explanation, style = CareTrackTokens.typography.caption, color = CareTrackTokens.colors.textMuted)
}

private const val MINUTE_MS = 60_000L
