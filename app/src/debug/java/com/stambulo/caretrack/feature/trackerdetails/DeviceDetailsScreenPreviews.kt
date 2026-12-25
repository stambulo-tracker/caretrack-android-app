@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.feature.trackerlist.DeviceIllustration
import com.stambulo.caretrack.feature.trackerlist.DevicesUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerConnectionUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel
import com.stambulo.caretrack.uilib.theme.CareTrackTheme
import java.time.Instant

private const val PREVIEW_DEVICE_ID = "demo-galaxy-s24"
private const val PREVIEW_AGE_MILLIS = 15_000L

// Fixed synthetic data for tooling; this position is not a measurement from a real device.
private val previewLocation =
    DeviceLocation(
        latitude = 48.8584,
        longitude = 2.2945,
        accuracy = 12f,
        timestamp = Instant.parse("2026-12-01T12:00:00Z").toEpochMilli(),
    )

private val previewDevice =
    TrackerListItemUiModel(
        deviceId = PREVIEW_DEVICE_ID,
        name = "Galaxy S24",
        connectionState = TrackerConnectionUiState.Online,
        connectionLabel = "Онлайн",
        lastSeenLabel = "Обновлено 15 сек. назад",
        batteryLabel = "78%",
        illustration = DeviceIllustration.Lavender,
        lastLocationAt = previewLocation.timestamp,
    )

@Preview(name = "Device Details — Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun DeviceDetailsLightPreview() {
    DeviceDetailsPreview(darkTheme = false)
}

@Preview(name = "Device Details — Dark", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun DeviceDetailsDarkPreview() {
    DeviceDetailsPreview(darkTheme = true)
}

@Composable
private fun DeviceDetailsPreview(darkTheme: Boolean) {
    CareTrackTheme(darkTheme = darkTheme) {
        DeviceDetailsScreen(
            deviceId = PREVIEW_DEVICE_ID,
            state = DevicesUiState.Content(listOf(previewDevice)),
            onBack = {},
            onRetry = {},
            locationState =
                DeviceLocationState(
                    deviceId = PREVIEW_DEVICE_ID,
                    point = previewLocation,
                    isLoading = false,
                    evaluatedAtMillis = previewLocation.timestamp + PREVIEW_AGE_MILLIS,
                ),
            mapContent = { _, _, modifier ->
                Box(modifier.background(CareTrackTokens.colors.background), contentAlignment = Alignment.Center) {
                    Text("Карта — preview", color = CareTrackTokens.colors.textMuted)
                }
            },
        )
    }
}
