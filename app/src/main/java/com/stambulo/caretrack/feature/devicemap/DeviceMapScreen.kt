@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.devicemap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.stambulo.caretrack.R
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationCard
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationState
import com.stambulo.caretrack.feature.trackerlist.TrackerConnectionUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel
import com.stambulo.caretrack.uilib.component.CareTrackScreen
import com.stambulo.caretrack.uilib.component.CareTrackStatusIndicator
import com.stambulo.caretrack.uilib.component.CareTrackStatusTone
import kotlinx.coroutines.delay
import java.time.Clock

@Composable
internal fun DeviceMapScreen(
    device: TrackerListItemUiModel?,
    locationState: DeviceLocationState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onHistory: () -> Unit,
    mapContent: @Composable (DeviceLocation, MapPositionKind, Modifier) -> Unit,
    isBackendAvailable: Boolean = true,
    clock: Clock = Clock.systemUTC(),
) {
    var nowMillis by remember(clock) { mutableLongStateOf(clock.millis()) }
    LaunchedEffect(clock) {
        while (true) {
            nowMillis = clock.millis()
            delay(MAP_FRESHNESS_TICK_MS)
        }
    }
    val positionKind = mapPositionKind(device, locationState.point, nowMillis)
    val panelHeight = (LocalConfiguration.current.screenHeightDp.dp * PANEL_FRACTION).coerceIn(96.dp, 240.dp)
    CareTrackScreen {
        Column(Modifier.fillMaxSize()) {
            MapHeader(device?.name, onBack, onHistory)
            if (!isBackendAvailable) {
                CareTrackStatusIndicator(stringResource(R.string.backend_unavailable), CareTrackStatusTone.Negative)
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val point = locationState.point
                when {
                    device == null -> Text(stringResource(R.string.device_missing_title))
                    point == null -> Text(stringResource(R.string.map_no_position))
                    point.latitude !in -MAX_MAP_LATITUDE..MAX_MAP_LATITUDE -> {
                        Text(stringResource(R.string.map_polar_position))
                    }
                    else -> mapContent(point, positionKind, Modifier.fillMaxSize())
                }
            }
            MapAttribution()
            if (device != null) {
                Box(Modifier.heightIn(max = panelHeight).verticalScroll(rememberScrollState())) {
                    DeviceLocationCard(
                        locationState.copy(evaluatedAtMillis = nowMillis),
                        device.trackingModeLabel,
                        onRetry,
                        isLastKnown = positionKind == MapPositionKind.LastKnown,
                        isDisconnected = device.connectionState != TrackerConnectionUiState.Online,
                    )
                }
            }
        }
    }
}

@Composable
private fun MapHeader(
    name: String?,
    onBack: () -> Unit,
    onHistory: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(CareTrackTokens.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
    ) {
        val back = stringResource(R.string.device_back)
        TextButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = back }) {
            Text("‹", style = CareTrackTokens.typography.screenTitle)
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.device_tab_map), style = CareTrackTokens.typography.sectionTitle)
            name?.let { Text(it, style = CareTrackTokens.typography.caption) }
        }
        TextButton(onClick = onHistory) {
            Text(stringResource(R.string.device_history))
        }
    }
}

@Composable
private fun MapAttribution() {
    val uriHandler = LocalUriHandler.current
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = { uriHandler.openUri("https://www.openstreetmap.org/copyright") }) {
            Text("© OpenStreetMap contributors", style = CareTrackTokens.typography.caption)
        }
        TextButton(onClick = { uriHandler.openUri("https://openfreemap.org/") }) {
            Text("OpenFreeMap", style = CareTrackTokens.typography.caption)
        }
    }
}

private const val MAX_MAP_LATITUDE = 85.051129
private const val PANEL_FRACTION = 0.3f
private const val MAP_FRESHNESS_TICK_MS = 1_000L
