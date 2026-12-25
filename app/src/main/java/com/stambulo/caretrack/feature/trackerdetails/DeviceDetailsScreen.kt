@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stambulo.caretrack.R
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.feature.trackerlist.DevicesUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerConnectionUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel
import com.stambulo.caretrack.feature.trackerlist.findDevice
import com.stambulo.caretrack.uilib.component.CareTrackScreen
import com.stambulo.caretrack.uilib.component.CareTrackStateKind
import com.stambulo.caretrack.uilib.component.CareTrackStatePane
import com.stambulo.caretrack.uilib.component.CareTrackStatusIndicator
import com.stambulo.caretrack.uilib.component.CareTrackStatusTone
import com.stambulo.caretrack.uilib.component.CareTrackSurfaceCard

@Composable
fun DeviceDetailsScreen(
    deviceId: String,
    state: DevicesUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    locationState: DeviceLocationState = DeviceLocationState(deviceId),
    onLocationRetry: () -> Unit = {},
    onOpenMap: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onRename: (String, (Boolean) -> Unit) -> Unit = { _, done -> done(false) },
) {
    val device = state.findDevice(deviceId)
    var renameOpen by remember(deviceId) { mutableStateOf(false) }
    var renameError by remember(deviceId) { mutableStateOf(false) }
    CareTrackScreen {
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = CareTrackTokens.spacing.extraLarge,
                    top = CareTrackTokens.spacing.extraLarge,
                    end = CareTrackTokens.spacing.extraLarge,
                    bottom = 100.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                DeviceHeader(device, onBack) { renameOpen = true }
            }
            if (!state.isBackendAvailable) {
                item {
                    CareTrackStatusIndicator(stringResource(R.string.backend_unavailable), CareTrackStatusTone.Negative)
                }
            }
            if (device == null) {
                item { UnavailableDevice(state, onRetry) }
            } else {
                item { DeviceOverview(device, onOpenMap) }
                item { DeviceLocationCard(locationState, device.isOnline, onLocationRetry) }
            }
        }
        DetailsBottomNavigation(onBack, onOpenMap, onOpenHistory, Modifier.align(Alignment.BottomCenter))
        if (renameOpen && device != null) {
            RenameDeviceDialog(
                initialName = device.name,
                hasError = renameError,
                onDismiss = {
                    renameOpen = false
                    renameError = false
                },
                onConfirm = { name ->
                    onRename(name) { success ->
                        renameError = !success
                        if (success) renameOpen = false
                    }
                },
            )
        }
    }
}

@Composable
private fun DeviceHeader(
    device: TrackerListItemUiModel?,
    onBack: () -> Unit,
    onRename: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag("device-details-header"),
        verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.extraSmall),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
        ) {
            val backLabel = stringResource(R.string.device_back)
            TextButton(
                onClick = onBack,
                modifier = Modifier.semantics { contentDescription = backLabel },
            ) { Text("‹", style = CareTrackTokens.typography.screenTitle) }
            Text(
                device?.name ?: stringResource(R.string.device_details_title),
                modifier = Modifier.weight(1f),
                style = CareTrackTokens.typography.sectionTitle,
                color = CareTrackTokens.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        device?.let {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onRename) { Text("Изменить") }
                Row(
                    modifier = Modifier.testTag("device-details-battery"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.extraSmall),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_battery),
                        contentDescription = stringResource(R.string.battery_title),
                        modifier = Modifier.size(CareTrackTokens.sizes.iconMedium),
                        tint = CareTrackTokens.colors.textSecondary,
                    )
                    Text(it.batteryLabel, style = CareTrackTokens.typography.caption)
                }
            }
        }
    }
}

@Composable
private fun DetailsBottomNavigation(
    onBack: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs =
        listOf(
            "▣" to R.string.device_tab_devices,
            "◇" to R.string.device_tab_map,
            "◷" to R.string.device_history,
            "⚙" to R.string.device_tab_settings,
        )
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(CareTrackTokens.colors.surface)
                .padding(CareTrackTokens.spacing.small),
        horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
    ) {
        tabs.forEachIndexed { index, (icon, label) ->
            val active = index == 0
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .background(
                            if (active) CareTrackTokens.colors.positiveContainer else CareTrackTokens.colors.surface,
                            RoundedCornerShape(18.dp),
                        ).then(
                            if (index <= 2) {
                                Modifier.clickable(
                                    role = Role.Button,
                                    onClick =
                                        when (index) {
                                            0 -> onBack
                                            1 -> onOpenMap
                                            else -> onOpenHistory
                                        },
                                )
                            } else {
                                Modifier.semantics {
                                    disabled()
                                    role = Role.Button
                                }
                            },
                        ).padding(vertical = CareTrackTokens.spacing.small),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val color = if (active) CareTrackTokens.colors.positive else CareTrackTokens.colors.textMuted
                Text(icon, style = CareTrackTokens.typography.cardTitle, color = color)
                Text(stringResource(label), style = CareTrackTokens.typography.chip, color = color)
            }
        }
    }
}

@Composable
private fun RenameDeviceDialog(
    initialName: String,
    hasError: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Переименовать устройство") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                )
                if (hasError) Text("Не удалось сохранить название. Повторите попытку.")
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun UnavailableDevice(
    state: DevicesUiState,
    onRetry: () -> Unit,
) {
    when (state) {
        is DevicesUiState.Loading ->
            CareTrackStatePane(
                title = stringResource(R.string.devices_loading_title),
                message = stringResource(R.string.devices_loading_message),
                kind = CareTrackStateKind.Loading,
            )
        is DevicesUiState.Error ->
            CareTrackStatePane(
                title = stringResource(R.string.devices_error_title),
                message = stringResource(R.string.devices_error_message),
                kind = CareTrackStateKind.Error,
                actionLabel = stringResource(R.string.retry),
                onAction = onRetry,
            )
        else ->
            CareTrackStatePane(
                title = stringResource(R.string.device_missing_title),
                message = stringResource(R.string.device_missing_message),
                kind = CareTrackStateKind.Empty,
            )
    }
}

@Composable
private fun DeviceOverview(
    device: TrackerListItemUiModel,
    onOpenMap: () -> Unit,
) {
    CareTrackSurfaceCard(modifier = Modifier.fillMaxWidth().testTag("device-overview")) {
        Column {
            Row(
                modifier = Modifier.padding(CareTrackTokens.spacing.large),
                horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.large),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
                ) {
                    CareTrackStatusIndicator(
                        device.connectionLabel,
                        when (device.connectionState) {
                            TrackerConnectionUiState.Online -> CareTrackStatusTone.Positive
                            TrackerConnectionUiState.Offline -> CareTrackStatusTone.Negative
                        },
                    )
                    Text(
                        device.lastSeenLabel,
                        style = CareTrackTokens.typography.caption,
                        color = CareTrackTokens.colors.textMuted,
                    )
                }
            }
            TextButton(onClick = onOpenMap, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.device_open_map))
            }
        }
    }
}

@Composable
private fun DetailsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    CareTrackSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(CareTrackTokens.spacing.large),
            verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.large),
        ) {
            Text(title, style = CareTrackTokens.typography.sectionTitle, color = CareTrackTokens.colors.textPrimary)
            content()
        }
    }
}
