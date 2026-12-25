@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.feature.devicemap.DeviceMapScreen
import com.stambulo.caretrack.feature.devicemap.DevicePositionMap
import com.stambulo.caretrack.feature.devicemap.MapPositionKind
import com.stambulo.caretrack.feature.trackerdetails.DeviceDetailsScreen
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationState

@Suppress("LongMethod")
@Composable
fun DevicesRoute(
    state: DevicesUiState,
    onRetry: () -> Unit,
    onRefresh: () -> Unit = {},
    onObservedDeviceChange: (String?) -> Unit = {},
    locationState: DeviceLocationState = DeviceLocationState(),
    historyState: DeviceHistoryState = DeviceHistoryState(),
    onLoadHistory: (String, Boolean) -> Unit = { _, _ -> },
    onRename: (String, String, (Boolean) -> Unit) -> Unit = { _, _, done -> done(false) },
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
    var selectedDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    val deleteConfirmation = rememberDeleteConfirmationState()
    DeviceDeletionHandler(
        state,
        deleteConfirmation,
        deleting,
        deleteError,
        deletedDevice,
        onDelete,
        onClearDeleteError,
    ) {
        if (selectedDeviceId == it) selectedDeviceId = null
        onClearDeletedDevice()
    }
    var mapOpen by rememberSaveable { mutableStateOf(false) }
    var historyOpen by rememberSaveable { mutableStateOf(false) }
    var mapFromList by rememberSaveable { mutableStateOf(false) }
    val deviceId = selectedDeviceId
    ObserveDevice(deviceId, onObservedDeviceChange)
    BackHandler(enabled = deviceId != null) {
        if (historyOpen) {
            historyOpen = false
        } else if (mapOpen && !mapFromList) {
            mapOpen = false
        } else {
            selectedDeviceId = null
        }
    }
    if (deviceId == null) {
        DevicesList(
            state = state,
            onDeviceClick = { id, opensMap ->
                selectedDeviceId = id
                mapFromList = opensMap
                mapOpen = mapFromList
            },
            onDeleteRequest = { id, name -> deleteConfirmation.show(id, name, onClearDeleteError) },
            onRetry = onRetry,
            onRefresh = onRefresh,
        )
    } else if (historyOpen) {
        DeviceHistoryScreen(
            name = state.findDevice(deviceId)?.name,
            history = historyState.takeIf { it.deviceId == deviceId } ?: DeviceHistoryState(deviceId),
            onBack = { historyOpen = false },
            onLoadMore = { onLoadHistory(deviceId, true) },
            onRetry = { onLoadHistory(deviceId, false) },
        )
    } else if (mapOpen) {
        DeviceMapScreen(
            device = state.findDevice(deviceId),
            locationState = locationState.forDevice(deviceId),
            onBack = { if (mapFromList) selectedDeviceId = null else mapOpen = false },
            onRetry = onLocationRetry,
            onHistory = {
                historyOpen = true
                onLoadHistory(deviceId, false)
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
            locationState = locationState.forDevice(deviceId),
            onLocationRetry = onLocationRetry,
            onOpenMap = { mapOpen = true },
            onOpenHistory = {
                historyOpen = true
                onLoadHistory(deviceId, false)
            },
            onRename = { name, done -> onRename(deviceId, name, done) },
        )
    }
}

@Composable
private fun ObserveDevice(
    deviceId: String?,
    onObservedDeviceChange: (String?) -> Unit,
) {
    DisposableEffect(deviceId) {
        onObservedDeviceChange(deviceId)
        onDispose { onObservedDeviceChange(null) }
    }
}

@Composable
private fun DevicesList(
    state: DevicesUiState,
    onDeviceClick: (String, Boolean) -> Unit,
    onDeleteRequest: (String, String) -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
) {
    DevicesScreen(
        state = state,
        onDeviceClick = { onDeviceClick(it, state.findDevice(it)?.isOnline != true) },
        onDeviceLongClick = {
            val device = state.findDevice(it)
            if (device != null && device.connectionState != TrackerConnectionUiState.Online) {
                onDeleteRequest(it, device.name)
            }
        },
        onRetry = onRetry,
        onRefresh = onRefresh,
    )
}

private class DeleteConfirmationState(
    private val savedId: MutableState<String?>,
    private val savedName: MutableState<String>,
) {
    var id by savedId
    var name by savedName

    fun show(
        deviceId: String,
        deviceName: String,
        onShow: () -> Unit,
    ) {
        id = deviceId
        name = deviceName
        onShow()
    }

    fun dismiss() {
        id = null
    }
}

@Composable
private fun rememberDeleteConfirmationState(): DeleteConfirmationState {
    val id = rememberSaveable { mutableStateOf<String?>(null) }
    val name = rememberSaveable { mutableStateOf("") }
    return remember(id, name) { DeleteConfirmationState(id, name) }
}

@Composable
private fun DeviceDeletionHandler(
    state: DevicesUiState,
    confirmation: DeleteConfirmationState,
    deleting: Set<String>,
    deleteError: String?,
    deletedDevice: String?,
    onDelete: (String) -> Unit,
    onClearDeleteError: () -> Unit,
    onDeleted: (String) -> Unit,
) {
    LaunchedEffect(state, confirmation.id) {
        val id = confirmation.id ?: return@LaunchedEffect
        if (state.findDevice(id)?.connectionState == TrackerConnectionUiState.Online) {
            confirmation.dismiss()
            onClearDeleteError()
        }
    }
    LaunchedEffect(deletedDevice) {
        if (deletedDevice != null) {
            if (confirmation.id == deletedDevice) confirmation.dismiss()
            onDeleted(deletedDevice)
        }
    }
    confirmation.id?.let { id ->
        DeleteConfirmationDialog(
            deviceName = confirmation.name,
            hasError = deleteError == id,
            busy = id in deleting,
            onConfirm = { onDelete(id) },
            onDismiss = {
                confirmation.dismiss()
                onClearDeleteError()
            },
        )
    }
}

@Composable
private fun DeleteConfirmationDialog(
    deviceName: String,
    hasError: Boolean,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Удалить трекер?") },
        text = {
            val errorMessage =
                if (hasError) {
                    "\n\nНе удалось удалить трекер. Попробуйте ещё раз."
                } else {
                    ""
                }
            Text(
                "$deviceName\n\nУдалятся история координат и команды. " +
                    "Устройство может снова появиться после следующего heartbeat.$errorMessage",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !busy) { Text("Удалить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Отмена") }
        },
    )
}

fun DevicesUiState.findDevice(deviceId: String): TrackerListItemUiModel? =
    (this as? DevicesUiState.Content)?.devices?.firstOrNull { it.deviceId == deviceId }

private fun DeviceLocationState.forDevice(deviceId: String): DeviceLocationState =
    takeIf { it.deviceId == deviceId } ?: DeviceLocationState(deviceId)
