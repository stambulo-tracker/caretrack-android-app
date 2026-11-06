@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.stambulo.caretrack.R
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.data.repository.TrackingMode
import com.stambulo.caretrack.feature.devicemap.DeviceMapScreen
import com.stambulo.caretrack.feature.devicemap.DevicePositionMap
import com.stambulo.caretrack.feature.devicemap.MapPositionKind
import com.stambulo.caretrack.feature.trackerdetails.DeviceDetailsScreen
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationState

@Composable
fun DevicesRoute(
    state: DevicesUiState,
    onRetry: () -> Unit,
    onRefresh: () -> Unit = {},
    modeCommands: Map<String, ModeCommandState> = emptyMap(),
    onTrackingModeChange: (String, TrackingMode) -> Unit = { _, _ -> },
    onObservedDeviceChange: (String?) -> Unit = {},
    locationState: DeviceLocationState = DeviceLocationState(),
    onLocationRetry: () -> Unit = {},
    mapContent: @Composable (DeviceLocation, MapPositionKind, Modifier) -> Unit = { point, kind, modifier ->
        DevicePositionMap(point, modifier, positionKind = kind)
    },
) {
    val context = LocalContext.current
    var selectedDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var mapOpen by rememberSaveable { mutableStateOf(false) }
    var mapFromList by rememberSaveable { mutableStateOf(false) }
    val deviceId = selectedDeviceId
    DisposableEffect(deviceId) {
        onObservedDeviceChange(deviceId)
        onDispose { onObservedDeviceChange(null) }
    }
    BackHandler(enabled = deviceId != null) {
        if (mapOpen && !mapFromList) mapOpen = false else selectedDeviceId = null
    }
    if (deviceId == null) {
        DevicesScreen(
            state = state,
            onDeviceClick = {
                selectedDeviceId = it
                mapFromList = state.findDevice(it)?.isDetailsAvailable != true
                mapOpen = mapFromList
            },
            onRetry = onRetry,
            onRefresh = onRefresh,
        )
    } else if (mapOpen) {
        DeviceMapScreen(
            device = state.findDevice(deviceId),
            locationState = locationState.takeIf { it.deviceId == deviceId } ?: DeviceLocationState(deviceId),
            onBack = { if (mapFromList) selectedDeviceId = null else mapOpen = false },
            onRetry = onLocationRetry,
            onHistory = {
                Toast.makeText(context, R.string.history_not_implemented, Toast.LENGTH_SHORT).show()
            },
            mapContent = mapContent,
            isBackendAvailable = state.isBackendAvailable,
        )
    } else {
        DeviceDetailsScreen(
            deviceId = deviceId,
            state = state,
            onBack = { selectedDeviceId = null },
            onRetry = onRetry,
            modeCommand = modeCommands[deviceId],
            onTrackingModeChange = { onTrackingModeChange(deviceId, it) },
            locationState = locationState.takeIf { it.deviceId == deviceId } ?: DeviceLocationState(deviceId),
            onLocationRetry = onLocationRetry,
            onOpenMap = { mapOpen = true },
        )
    }
}

fun DevicesUiState.findDevice(deviceId: String): TrackerListItemUiModel? =
    (this as? DevicesUiState.Content)?.devices?.firstOrNull { it.deviceId == deviceId }
