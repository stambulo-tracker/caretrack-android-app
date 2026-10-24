package com.stambulo.caretrack.data.repository

import com.stambulo.caretrack.data.network.LocationDto
import com.stambulo.caretrack.feature.trackerdetails.LocationFreshness
import com.stambulo.caretrack.feature.trackerdetails.locationFreshness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceLocationTest {
    @Test fun `latest valid timestamp wins regardless of delivery order`() {
        val points =
            listOf(
                LocationDto("phone", 47.0, 28.0, 10f, 2_000),
                LocationDto("other", 48.0, 29.0, 10f, 9_000),
                LocationDto("phone", 999.0, 28.0, 10f, 8_000),
                LocationDto("phone", 46.0, 27.0, 10f, 1_000),
            )
        assertEquals(2_000L, points.latestLocationFor("phone")?.timestamp)
        assertEquals(47.0, points.latestLocationFor("phone")?.latitude)
    }

    @Test fun `invalid points are omitted and unknown accuracy stays unknown`() {
        assertNull(listOf(LocationDto("phone", Double.NaN, 28.0, null, 1)).latestLocationFor("phone"))
        assertNull(listOf(LocationDto("phone", 47.0, 28.0, null, 0)).latestLocationFor("phone"))
        val point = listOf(LocationDto("phone", 0.0, 0.0, -1f, 1)).latestLocationFor("phone")
        assertEquals(0.0, point?.latitude)
        assertNull(point?.accuracy)
    }

    @Test fun `freshness accounts for mode and does not imply live updates in idle`() {
        val point = DeviceLocation(47.0, 28.0, null, 1_000)
        val now = 1_000L + 20 * 60_000
        assertEquals(LocationFreshness.Fresh, locationFreshness(point, "COARSE", now))
        assertEquals(LocationFreshness.Stale, locationFreshness(point, "MEDIUM", now))
        assertEquals(LocationFreshness.Paused, locationFreshness(point, "IDLE", now))
        assertEquals(LocationFreshness.Fresh, locationFreshness(point, "PRECISE", 61_000))
        assertEquals(LocationFreshness.Stale, locationFreshness(point, "PRECISE", 61_001))
        assertEquals(LocationFreshness.Future, locationFreshness(point.copy(timestamp = now + 61_000), "COARSE", now))
    }
}
