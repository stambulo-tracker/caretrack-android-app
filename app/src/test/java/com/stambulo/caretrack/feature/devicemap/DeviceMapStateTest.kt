package com.stambulo.caretrack.feature.devicemap

import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.feature.trackerdetails.locationFreshnessWindow
import com.stambulo.caretrack.feature.trackerlist.TrackerConnectionUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceMapStateTest {
    private val now = 1_800_000_000_000L
    private val point = DeviceLocation(0.0, 0.0, null, now)
    private val device =
        TrackerListItemUiModel("phone", "Phone", TrackerConnectionUiState.Online, "Онлайн", "", "", "PRECISE")

    @Test fun `freshness threshold is inclusive and future points are never current`() {
        listOf("COARSE", "MEDIUM", "PRECISE").forEach { mode ->
            val tracker = device.copy(trackingModeLabel = mode)
            val oldestFresh = point.copy(timestamp = now - locationFreshnessWindow(mode))
            assertEquals(MapPositionKind.Current, mapPositionKind(tracker, oldestFresh, now))
            val stale = oldestFresh.copy(timestamp = oldestFresh.timestamp - 1)
            assertEquals(MapPositionKind.LastKnown, mapPositionKind(tracker, stale, now))
        }
        assertEquals(MapPositionKind.LastKnown, mapPositionKind(device, point.copy(timestamp = now + 1), now))
    }

    @Test fun `disconnected devices always use last known position and recovery needs fresh data`() {
        listOf(TrackerConnectionUiState.ConnectionLost, TrackerConnectionUiState.Offline).forEach { status ->
            assertEquals(MapPositionKind.LastKnown, mapPositionKind(device.copy(connectionState = status), point, now))
        }
        assertEquals(MapPositionKind.Current, mapPositionKind(device, point, now))
        assertEquals(MapPositionKind.LastKnown, mapPositionKind(device, point, now + 60_001))
        val updated = point.copy(timestamp = now + 60_001)
        assertEquals(MapPositionKind.Current, mapPositionKind(device, updated, now + 60_001))
    }

    @Test fun `missing coordinates or missing device never creates a marker`() {
        assertEquals(MapPositionKind.Missing, mapPositionKind(device, null, now))
        assertEquals(MapPositionKind.Missing, mapPositionKind(null, point, now))
    }
}
