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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.stambulo.caretrack.R
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.uilib.component.CtMetric
import com.stambulo.caretrack.uilib.component.CtScreen
import com.stambulo.caretrack.uilib.component.CtStateKind
import com.stambulo.caretrack.uilib.component.CtStatePane
import com.stambulo.caretrack.uilib.component.CtStatusIndicator
import com.stambulo.caretrack.uilib.component.CtStatusTone
import com.stambulo.caretrack.uilib.theme.CareTrackTheme

@Composable
fun DevicesScreen(
    state: DevicesUiState,
    modifier: Modifier = Modifier,
    onDeviceClick: (String) -> Unit = {},
    onRetry: () -> Unit = {},
) {
    CtScreen(modifier = modifier) {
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

            when (state) {
                DevicesUiState.Loading ->
                    item {
                        CtStatePane(
                            title = stringResource(R.string.devices_loading_title),
                            message = stringResource(R.string.devices_loading_message),
                            kind = CtStateKind.Loading,
                        )
                    }

                DevicesUiState.Empty ->
                    item {
                        CtStatePane(
                            title = stringResource(R.string.devices_empty_title),
                            message = stringResource(R.string.devices_empty_message),
                            kind = CtStateKind.Empty,
                        )
                    }

                is DevicesUiState.Error -> errorDeviceItem(state, onRetry)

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
                        )
                    }
                }
            }
        }
    }
}

private val errorDeviceItem: LazyListScope.(DevicesUiState.Error, () -> Unit) -> Unit = { state, onRetry ->
    item {
        CtStatePane(
            title = stringResource(R.string.devices_error_title),
            message = state.message ?: stringResource(R.string.devices_error_message),
            kind = CtStateKind.Error,
            actionLabel = stringResource(R.string.retry),
            onAction = onRetry,
        )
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
        CtStatusIndicator(
            label = stringResource(R.string.backend_unavailable),
            tone = CtStatusTone.Negative,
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
            CtMetric(
                value = summary.total.toString(),
                label = stringResource(R.string.devices_total),
                modifier = Modifier.weight(1f),
            )
            SummaryDivider()
            CtMetric(
                value = summary.online.toString(),
                label = stringResource(R.string.devices_online),
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(start = CareTrackTokens.spacing.large),
                tone = CtStatusTone.Positive,
            )
            SummaryDivider()
            CtMetric(
                value = summary.notOnline.toString(),
                label = stringResource(R.string.devices_not_online),
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(start = CareTrackTokens.spacing.large),
                tone = CtStatusTone.Negative,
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

private val previewDevices =
    listOf(
        TrackerListItemUiModel(
            deviceId = "galaxy-s24",
            name = "Galaxy S24",
            connectionState = TrackerConnectionUiState.Online,
            connectionLabel = "Онлайн",
            lastSeenLabel = "Обновлено 2 мин. назад",
            batteryLabel = "78%",
            trackingModeLabel = "PRECISE",
            illustration = DeviceIllustration.Lavender,
        ),
        TrackerListItemUiModel(
            deviceId = "pixel-8",
            name = "Pixel 8",
            connectionState = TrackerConnectionUiState.ConnectionLost,
            connectionLabel = "Связь потеряна",
            lastSeenLabel = "Обновлено 8 мин. назад",
            batteryLabel = "62%",
            trackingModeLabel = "COARSE",
            illustration = DeviceIllustration.Mint,
        ),
        TrackerListItemUiModel(
            deviceId = "redmi-note",
            name = "Redmi Note",
            connectionState = TrackerConnectionUiState.Offline,
            connectionLabel = "Офлайн",
            lastSeenLabel = "Был в сети 3 ч. назад",
            batteryLabel = "24%",
            trackingModeLabel = "MEDIUM",
            illustration = DeviceIllustration.Peach,
        ),
    )

@Preview(name = "Devices — Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun DevicesLightPreview() {
    CareTrackTheme(darkTheme = false) {
        DevicesScreen(DevicesUiState.Content(previewDevices))
    }
}

@Preview(name = "Devices — Dark", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun DevicesDarkPreview() {
    CareTrackTheme(darkTheme = true) {
        DevicesScreen(DevicesUiState.Content(previewDevices))
    }
}

@Preview(name = "Devices — Loading", showBackground = true, widthDp = 412)
@Composable
private fun DevicesLoadingPreview() {
    CareTrackTheme {
        DevicesScreen(DevicesUiState.Loading)
    }
}

@Preview(name = "Devices — Empty", showBackground = true, widthDp = 412)
@Composable
private fun DevicesEmptyPreview() {
    CareTrackTheme {
        DevicesScreen(DevicesUiState.Empty)
    }
}

@Preview(name = "Devices — Error", showBackground = true, widthDp = 412)
@Composable
private fun DevicesErrorPreview() {
    CareTrackTheme {
        DevicesScreen(DevicesUiState.Error())
    }
}

@Preview(
    name = "Devices — Backend Unavailable",
    showBackground = true,
    widthDp = 412,
    heightDp = 915,
)
@Composable
private fun DevicesBackendUnavailablePreview() {
    CareTrackTheme {
        DevicesScreen(DevicesUiState.Content(devices = previewDevices, isBackendAvailable = false))
    }
}
