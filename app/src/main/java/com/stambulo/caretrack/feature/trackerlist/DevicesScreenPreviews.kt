@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.stambulo.caretrack.uilib.theme.CareTrackTheme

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
        DevicesScreen(DevicesUiState.Loading())
    }
}

@Preview(name = "Devices — Empty", showBackground = true, widthDp = 412)
@Composable
private fun DevicesEmptyPreview() {
    CareTrackTheme {
        DevicesScreen(DevicesUiState.Empty())
    }
}

@Preview(name = "Devices — Error", showBackground = true, widthDp = 412)
@Composable
private fun DevicesErrorPreview() {
    CareTrackTheme {
        DevicesScreen(DevicesUiState.Error())
    }
}

@Preview(name = "Devices — Backend Unavailable", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun DevicesBackendUnavailablePreview() {
    CareTrackTheme {
        DevicesScreen(DevicesUiState.Content(devices = previewDevices, isBackendAvailable = false))
    }
}
