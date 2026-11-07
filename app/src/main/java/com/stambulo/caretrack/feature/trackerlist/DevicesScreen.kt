@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stambulo.caretrack.R
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.uilib.component.CareTrackMetric
import com.stambulo.caretrack.uilib.component.CareTrackScreen
import com.stambulo.caretrack.uilib.component.CareTrackStateKind
import com.stambulo.caretrack.uilib.component.CareTrackStatePane
import com.stambulo.caretrack.uilib.component.CareTrackStatusIndicator
import com.stambulo.caretrack.uilib.component.CareTrackStatusTone

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun DevicesScreen(
    state: DevicesUiState,
    modifier: Modifier = Modifier,
    onDeviceClick: (String) -> Unit = {},
    onDeviceLongClick: (String) -> Unit = {},
    onRetry: () -> Unit = {},
    onRefresh: () -> Unit = {},
) {
    CareTrackScreen(modifier = modifier) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing(),
            onRefresh = onRefresh,
        ) {
            LazyColumn(
                contentPadding =
                    PaddingValues(
                        start = CareTrackTokens.spacing.extraLarge,
                        top = CareTrackTokens.spacing.large,
                        end = CareTrackTokens.spacing.extraLarge,
                        bottom = CareTrackTokens.spacing.extraLarge,
                    ),
                verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.medium),
            ) {
                item {
                    DevicesHeader()
                }

                if (!state.isBackendAvailable) {
                    item {
                        BackendUnavailableBanner()
                    }
                }

                devicesStateItems(
                    state = state,
                    onDeviceClick = onDeviceClick,
                    onDeviceLongClick = onDeviceLongClick,
                    onRetry = onRetry,
                )
            }
        }
    }
}

private fun DevicesUiState.isRefreshing(): Boolean =
    when (this) {
        is DevicesUiState.Content -> isRefreshing
        is DevicesUiState.Empty -> isRefreshing
        is DevicesUiState.Error -> isRefreshing
        is DevicesUiState.Loading -> isRefreshing
    }

private fun LazyListScope.devicesStateItems(
    state: DevicesUiState,
    onDeviceClick: (String) -> Unit,
    onDeviceLongClick: (String) -> Unit,
    onRetry: () -> Unit,
) {
    when (state) {
        is DevicesUiState.Loading ->
            item {
                CareTrackStatePane(
                    title = stringResource(R.string.devices_loading_title),
                    message = stringResource(R.string.devices_loading_message),
                    kind = CareTrackStateKind.Loading,
                )
            }

        is DevicesUiState.Empty ->
            item {
                CareTrackStatePane(
                    title = stringResource(R.string.devices_empty_title),
                    message = stringResource(R.string.devices_empty_message),
                    kind = CareTrackStateKind.Empty,
                )
            }

        is DevicesUiState.Error ->
            item {
                CareTrackStatePane(
                    title = stringResource(R.string.devices_error_title),
                    message = state.message ?: stringResource(R.string.devices_error_message),
                    kind = CareTrackStateKind.Error,
                    actionLabel = stringResource(R.string.retry),
                    onAction = onRetry,
                )
            }

        is DevicesUiState.Content -> {
            item {
                DevicesSummaryCard(DevicesSummary.from(state.devices))
            }
            items(
                items = state.devices,
                key = { it.deviceId },
            ) { tracker ->
                TrackerCard(
                    tracker = tracker,
                    onClick = { onDeviceClick(tracker.deviceId) },
                    onLongClick =
                        if (tracker.connectionState != TrackerConnectionUiState.Online) {
                            { onDeviceLongClick(tracker.deviceId) }
                        } else {
                            { }
                        },
                )
            }
        }
    }
}

@Composable
private fun BackendUnavailableBanner(modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(
                    color = CareTrackTokens.colors.negativeContainer,
                    shape = RoundedCornerShape(CareTrackTokens.radii.extraLarge),
                ).padding(horizontal = 18.dp, vertical = CareTrackTokens.spacing.large),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        CareTrackStatusIndicator(
            label = stringResource(R.string.backend_unavailable),
            tone = CareTrackStatusTone.Negative,
        )
    }
}

@Composable
private fun DevicesHeader() {
    Column {
        Text(
            text = stringResource(R.string.app_name),
            style = CareTrackTokens.typography.screenTitle,
            color = CareTrackTokens.colors.textPrimary,
        )
        Text(
            text = stringResource(R.string.devices_subtitle),
            style = CareTrackTokens.typography.body,
            color = CareTrackTokens.colors.textMuted,
        )
        Spacer(Modifier.height(CareTrackTokens.spacing.large))
    }
}

@Composable
private fun DevicesSummaryCard(summary: DevicesSummary) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(
                    color = CareTrackTokens.colors.positiveContainer,
                    shape = RoundedCornerShape(CareTrackTokens.radii.extraLarge),
                ).padding(horizontal = 18.dp, vertical = CareTrackTokens.spacing.large),
    ) {
        Text(
            text = stringResource(R.string.devices_summary_title),
            style = CareTrackTokens.typography.label,
            color = CareTrackTokens.colors.textSecondary,
        )
        Spacer(Modifier.height(CareTrackTokens.spacing.small))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CareTrackMetric(
                value = summary.total.toString(),
                label = stringResource(R.string.devices_total),
                modifier = Modifier.weight(1f),
            )
            SummaryDivider()
            CareTrackMetric(
                value = summary.online.toString(),
                label = stringResource(R.string.devices_online),
                modifier = Modifier.weight(1f).padding(start = CareTrackTokens.spacing.large),
                tone = CareTrackStatusTone.Positive,
            )
            SummaryDivider()
            CareTrackMetric(
                value = summary.notOnline.toString(),
                label = stringResource(R.string.devices_not_online),
                modifier = Modifier.weight(1f).padding(start = CareTrackTokens.spacing.large),
                tone = CareTrackStatusTone.Negative,
            )
        }
    }
}

@Composable
private fun SummaryDivider() {
    Box(
        modifier =
            Modifier
                .width(1.dp)
                .height(44.dp)
                .background(CareTrackTokens.colors.positiveBorder.copy(alpha = 0.24f)),
    )
}
