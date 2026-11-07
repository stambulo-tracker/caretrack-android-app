@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    deleting: Set<String> = emptySet(),
    deleteError: String? = null,
    deletedDevice: String? = null,
    onDelete: (String) -> Unit = {},
    onClearDeleteError: () -> Unit = {},
    onClearDeletedDevice: () -> Unit = {},
    mapContent: @Composable (DeviceLocation, MapPositionKind, Modifier) -> Unit = { point, kind, modifier ->
        DevicePositionMap(point, modifier, positionKind = kind)
    },
) {
    val context = LocalContext.current
    var selectedDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteName by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(state, deleteId) {
        val id = deleteId ?: return@LaunchedEffect
        if (state.findDevice(id)?.connectionState == TrackerConnectionUiState.Online) {
            deleteId = null
            onClearDeleteError()
        }
    }
    LaunchedEffect(deletedDevice) {
        if (deletedDevice != null) {
            if (selectedDeviceId == deletedDevice) selectedDeviceId = null
            if (deleteId == deletedDevice) deleteId = null
            onClearDeletedDevice()
        }
    }
    deleteId?.let { id ->
        val busy = id in deleting
        AlertDialog(
            onDismissRequest = { if (!busy) { deleteId = null; onClearDeleteError() } },
            title = { Text("Удалить трекер?") },
            text = { Text("$deleteName\n\nУдалятся история координат и команды. Устройство может снова появиться после следующего heartbeat." +
                if (deleteError == id) "\n\nНе удалось удалить трекер. Попробуйте ещё раз." else "") },
            confirmButton = { TextButton(onClick = { onDelete(id) }, enabled = !busy) { Text("Удалить") } },
            dismissButton = { TextButton(onClick = { deleteId = null; onClearDeleteError() }, enabled = !busy) { Text("Отмена") } },
        )
    }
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
            onDeviceLongClick = {
                val device = state.findDevice(it)
                if (device != null && device.connectionState != TrackerConnectionUiState.Online) {
                    deleteId = it
                    deleteName = device.name
                    onClearDeleteError()
                }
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
