package com.stambulo.caretrack.feature.trackerlist

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceSortingTest {
    @Test
    fun `online devices lead by name and inactive devices use latest GPS timestamp`() {
        val devices =
            listOf(
                device("null-z", "Zulu", TrackerConnectionUiState.ConnectionLost, null),
                device("tie-beta", "Beta", TrackerConnectionUiState.Offline, 200),
                device("online-z", "Zulu", TrackerConnectionUiState.Online, null),
                device("tie-alpha-z", "alpha", TrackerConnectionUiState.ConnectionLost, 200),
                device("inactive-new", "Newest", TrackerConnectionUiState.Offline, 300),
                device("online-b", "Alpha", TrackerConnectionUiState.Online, 1),
                device("null-a", "Alpha", TrackerConnectionUiState.Offline, null),
                device("tie-alpha-a", "Alpha", TrackerConnectionUiState.Offline, 200),
                device("online-a", "alpha", TrackerConnectionUiState.Online, null),
            )

        assertEquals(
            listOf(
                "online-a",
                "online-b",
                "online-z",
                "inactive-new",
                "tie-alpha-a",
                "tie-alpha-z",
                "tie-beta",
                "null-a",
                "null-z",
            ),
            devices.sortedWith(trackerDisplayComparator).map { it.deviceId },
        )
    }

    private fun device(
        id: String,
        name: String,
        state: TrackerConnectionUiState,
        lastLocationAt: Long?,
    ) = TrackerListItemUiModel(
        deviceId = id,
        name = name,
        connectionState = state,
        connectionLabel = state.name,
        lastSeenLabel = "now",
        batteryLabel = "50%",
        trackingModeLabel = "IDLE",
        lastLocationAt = lastLocationAt,
    )
}
