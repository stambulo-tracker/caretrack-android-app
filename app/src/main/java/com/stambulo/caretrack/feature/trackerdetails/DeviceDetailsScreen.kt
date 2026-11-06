@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stambulo.caretrack.R
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.feature.trackerlist.DevicesUiState
import com.stambulo.caretrack.feature.trackerlist.ModeCommandState
import com.stambulo.caretrack.feature.trackerlist.TrackerConnectionUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel
import com.stambulo.caretrack.feature.trackerlist.TrackingModeIcon
import com.stambulo.caretrack.feature.trackerlist.findDevice
import com.stambulo.caretrack.uilib.component.CareTrackScreen
import com.stambulo.caretrack.uilib.component.CareTrackStateKind
import com.stambulo.caretrack.uilib.component.CareTrackStatePane
import com.stambulo.caretrack.uilib.component.CareTrackStatusIndicator
import com.stambulo.caretrack.uilib.component.CareTrackStatusTone
import com.stambulo.caretrack.uilib.component.CareTrackSurfaceCard
import com.stambulo.caretrack.data.repository.TrackingMode as CommandMode

@Composable
fun DeviceDetailsScreen(
    deviceId: String,
    state: DevicesUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modeCommand: ModeCommandState? = null,
    onTrackingModeChange: (CommandMode) -> Unit = {},
    locationState: DeviceLocationState = DeviceLocationState(deviceId),
    onLocationRetry: () -> Unit = {},
    onOpenMap: () -> Unit = {},
) {
    val device = state.findDevice(deviceId)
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
                DeviceHeader(device, onBack)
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
                item {
                    TrackingModes(
                        device.trackingModeLabel,
                        state.isBackendAvailable && device.isDetailsAvailable && modeCommand?.isBusy != true,
                        modeCommand,
                        onTrackingModeChange,
                    )
                }
                item { DeviceLocationCard(locationState, device.trackingModeLabel, onLocationRetry) }
            }
        }
        DetailsBottomNavigation(onBack, onOpenMap, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun DeviceHeader(
    device: TrackerListItemUiModel?,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().testTag("device-details-header"),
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
        device?.let {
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
                Text(
                    it.batteryLabel,
                    style = CareTrackTokens.typography.caption,
                )
            }
        }
    }
}

@Composable
private fun DetailsBottomNavigation(
    onBack: () -> Unit,
    onOpenMap: () -> Unit,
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
                            if (index <= 1) {
                                Modifier.clickable(role = Role.Button, onClick = if (active) onBack else onOpenMap)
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
    val modeDescription = stringResource(R.string.device_confirmed_mode, device.trackingModeLabel)
    CareTrackSurfaceCard(modifier = Modifier.fillMaxWidth().testTag("device-overview")) {
        Column {
            Row(
                modifier = Modifier.padding(CareTrackTokens.spacing.large),
                horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.large),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackingModeIcon(
                    device.trackingModeLabel,
                    modifier =
                        Modifier.size(44.dp).testTag("device-confirmed-mode").semantics {
                            contentDescription = modeDescription
                        },
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
                ) {
                    CareTrackStatusIndicator(
                        device.connectionLabel,
                        when (device.connectionState) {
                            TrackerConnectionUiState.Online -> CareTrackStatusTone.Positive
                            TrackerConnectionUiState.Offline -> CareTrackStatusTone.Negative
                            TrackerConnectionUiState.ConnectionLost -> CareTrackStatusTone.Warning
                        },
                    )
                    Text(
                        device.lastSeenLabel,
                        style = CareTrackTokens.typography.caption,
                        color = CareTrackTokens.colors.textMuted,
                    )
                    Text(
                        device.appVersion?.let { stringResource(R.string.device_version_value, it) }
                            ?: stringResource(R.string.device_version_unknown),
                        style = CareTrackTokens.typography.caption,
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

private enum class TrackingMode(
    val label: String,
    val description: Int,
) {
    IDLE("IDLE", R.string.device_mode_idle),
    COARSE("COARSE", R.string.device_mode_coarse),
    MEDIUM("MEDIUM", R.string.device_mode_medium),
    PRECISE("PRECISE", R.string.device_mode_precise),
}

@Composable
private fun TrackingModes(
    currentMode: String,
    enabled: Boolean,
    command: ModeCommandState?,
    onModeChange: (CommandMode) -> Unit,
) {
    DetailsSection(stringResource(R.string.device_tracking_mode)) {
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
        ) {
            TrackingMode.entries.forEach { mode ->
                TrackingModeOption(mode, mode.name == currentMode, enabled, onModeChange, Modifier.weight(1f))
            }
        }
        if (TrackingMode.entries.none { it.name == currentMode }) {
            Text(
                stringResource(R.string.tracking_mode_value, currentMode),
                style = CareTrackTokens.typography.caption,
                color = CareTrackTokens.colors.textMuted,
            )
        }
        command?.let { ModeCommandStatus(it, currentMode) }
    }
}

@Composable
private fun TrackingModeOption(
    mode: TrackingMode,
    active: Boolean,
    enabled: Boolean,
    onModeChange: (CommandMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val color = if (active) CareTrackTokens.colors.positive else CareTrackTokens.colors.textSecondary
    val background =
        if (active) {
            CareTrackTokens.colors.positiveContainer
        } else {
            CareTrackTokens.colors.background
        }
    val outline =
        if (active) {
            Modifier.border(2.dp, CareTrackTokens.colors.positiveBorder, shape)
        } else {
            Modifier
        }
    Column(
        modifier =
            modifier
                .selectable(
                    selected = active,
                    enabled = enabled && !active,
                    role = Role.RadioButton,
                    onClick = { onModeChange(CommandMode.valueOf(mode.name)) },
                ).heightIn(min = 116.dp)
                .background(
                    background,
                    shape,
                ).then(
                    outline,
                ).semantics {
                    selected = active
                    contentDescription = mode.name
                }.padding(vertical = CareTrackTokens.spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small),
    ) {
        TrackingModeIcon(mode.name, modifier = Modifier.size(32.dp), color = color)
        Text(mode.label, style = CareTrackTokens.typography.chip, color = color)
        Text(
            stringResource(mode.description),
            style = CareTrackTokens.typography.caption,
            color = CareTrackTokens.colors.textMuted,
            textAlign = TextAlign.Center,
        )
    }
}
