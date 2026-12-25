@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.devicemap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.stambulo.caretrack.R
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel
import kotlinx.coroutines.delay
import java.time.Clock

@Composable
internal fun EmbeddedDeviceMap(
    device: TrackerListItemUiModel,
    locationState: DeviceLocationState,
    mapContent: @Composable (DeviceLocation, MapPositionKind, Modifier) -> Unit,
    clock: Clock = Clock.systemUTC(),
) {
    var nowMillis by remember(clock) { mutableLongStateOf(clock.millis()) }
    LaunchedEffect(clock) {
        while (true) {
            nowMillis = clock.millis()
            delay(MAP_FRESHNESS_TICK_MS)
        }
    }
    val point = locationState.point
    val positionKind = mapPositionKind(device, point, nowMillis)
    Column {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).testTag("device-map-square"),
            contentAlignment = Alignment.Center,
        ) {
            when {
                point == null && locationState.isLoading -> CircularProgressIndicator()
                point == null -> Text(stringResource(R.string.map_no_position))
                point.latitude !in -MAX_MAP_LATITUDE..MAX_MAP_LATITUDE -> {
                    Text(
                        stringResource(R.string.map_polar_position),
                        modifier = Modifier.padding(CareTrackTokens.spacing.large),
                    )
                }
                else -> mapContent(point, positionKind, Modifier.fillMaxSize())
            }
        }
        if (point != null && point.latitude in -MAX_MAP_LATITUDE..MAX_MAP_LATITUDE) {
            MapAttribution()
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
private const val MAP_FRESHNESS_TICK_MS = 1_000L
