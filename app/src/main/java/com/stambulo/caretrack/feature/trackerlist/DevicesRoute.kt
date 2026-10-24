@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.stambulo.caretrack.data.repository.TrackingMode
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
) {
    var selectedDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    val deviceId = selectedDeviceId
    DisposableEffect(deviceId) {
        onObservedDeviceChange(deviceId)
        onDispose { onObservedDeviceChange(null) }
    }
    BackHandler(enabled = deviceId != null) { selectedDeviceId = null }
    if (deviceId == null) {
        DevicesScreen(
            state = state,
            onDeviceClick = { selectedDeviceId = it },
            onRetry = onRetry,
            onRefresh = onRefresh,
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
        )
    }
}

fun DevicesUiState.findDevice(deviceId: String): TrackerListItemUiModel? =
    (this as? DevicesUiState.Content)?.devices?.firstOrNull { it.deviceId == deviceId }
