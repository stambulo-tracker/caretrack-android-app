package com.stambulo.caretrack.feature.devicemap

import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.feature.trackerdetails.LocationFreshness
import com.stambulo.caretrack.feature.trackerdetails.locationFreshness
import com.stambulo.caretrack.feature.trackerlist.TrackerConnectionUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel

enum class MapPositionKind { Missing, Current, LastKnown }

internal fun mapPositionKind(
    device: TrackerListItemUiModel?,
    point: DeviceLocation?,
    nowMillis: Long,
): MapPositionKind =
    when {
        device == null || point == null -> MapPositionKind.Missing
        device.connectionState != TrackerConnectionUiState.Online -> MapPositionKind.LastKnown
        point.timestamp > nowMillis -> MapPositionKind.LastKnown
        locationFreshness(point, device.trackingModeLabel, nowMillis) == LocationFreshness.Fresh ->
            MapPositionKind.Current
        else -> MapPositionKind.LastKnown
    }
