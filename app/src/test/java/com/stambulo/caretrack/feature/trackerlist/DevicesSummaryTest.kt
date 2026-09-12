package com.stambulo.caretrack.feature.trackerlist

import org.junit.Assert.assertEquals
import org.junit.Test

class DevicesSummaryTest {
    @Test
    fun `summary separates online devices from all not-online states`() {
        val devices =
            listOf(
                device("1", TrackerConnectionUiState.Online),
                device("2", TrackerConnectionUiState.ConnectionLost),
                device("3", TrackerConnectionUiState.Offline),
            )

        assertEquals(DevicesSummary(total = 3, online = 1, notOnline = 2), DevicesSummary.from(devices))
    }

    @Test
    fun `summary supports an empty list`() {
        assertEquals(DevicesSummary(total = 0, online = 0, notOnline = 0), DevicesSummary.from(emptyList()))
    }

    private fun device(
        id: String,
        state: TrackerConnectionUiState,
    ) = TrackerListItemUiModel(
        deviceId = id,
        name = id,
        connectionState = state,
        connectionLabel = state.name,
        lastSeenLabel = "now",
        batteryLabel = "50%",
        trackingModeLabel = "IDLE",
    )
}
