@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.stambulo.caretrack.feature.trackerdetails.DeviceDetailsScreen

@Composable
fun DevicesRoute(
    state: DevicesUiState,
    onRetry: () -> Unit,
    onRefresh: () -> Unit = {},
) {
    var selectedDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    val deviceId = selectedDeviceId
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
        )
    }
}

fun DevicesUiState.findDevice(deviceId: String): TrackerListItemUiModel? =
    (this as? DevicesUiState.Content)?.devices?.firstOrNull { it.deviceId == deviceId }
