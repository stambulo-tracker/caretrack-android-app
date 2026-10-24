package com.stambulo.caretrack.feature.trackerlist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceSelectionTest {
    private val google = device("google-id", "Google", "78%")
    private val oppo = device("oppo-id", "OPPO", "24%")

    @Test
    fun `selects Google and OPPO by stable id regardless of order or name`() {
        val state = DevicesUiState.Content(listOf(oppo, google))
        assertEquals(google, state.findDevice("google-id"))
        assertEquals(oppo, state.findDevice("oppo-id"))
        val renamed = google.copy(name = "OPPO")
        assertEquals(renamed, DevicesUiState.Content(listOf(oppo, renamed)).findDevice("google-id"))
        assertNull(state.findDevice("Google"))
    }

    @Test
    fun `missing device never falls back to another tracker`() {
        assertNull(DevicesUiState.Content(listOf(oppo)).findDevice("google-id"))
        assertNull(DevicesUiState.Empty().findDevice("google-id"))
        assertNull(DevicesUiState.Loading().findDevice("google-id"))
        assertNull(DevicesUiState.Error().findDevice("google-id"))
    }

    @Test
    fun `backend outage preserves device status and data`() {
        val state = DevicesUiState.Content(listOf(google), isBackendAvailable = false)
        assertEquals(google, state.findDevice("google-id"))
        assertEquals(TrackerConnectionUiState.Online, state.findDevice("google-id")?.connectionState)
    }

    private fun device(
        id: String,
        name: String,
        battery: String,
    ) = TrackerListItemUiModel(
        deviceId = id,
        name = name,
        connectionState = TrackerConnectionUiState.Online,
        connectionLabel = "Онлайн",
        lastSeenLabel = "Нет данных",
        batteryLabel = battery,
        trackingModeLabel = "PRECISE",
    )
}
