package com.stambulo.caretrack.data.network

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackerDtoJsonTest {
    @Test
    fun `decodes the observed trackers API response`() {
        val trackers =
            Json.decodeFromString<List<TrackerDto>>(
                """
                [{
                  "deviceId":"47377389-b268-4d3c-81c8-340740afdce9",
                  "name":"Google sdk_gphone16k_x86_64",
                  "trackingMode":"IDLE",
                  "connectionStatus":"OFFLINE",
                  "lastSeenAt":1789212411481,
                  "lastLocationAt":1789212400000,
                  "lastObservedAt":null,
                  "batteryLevel":100,
                  "appVersion":"1.0"
                }]
                """.trimIndent(),
            )

        assertEquals(1, trackers.size)
        assertEquals("47377389-b268-4d3c-81c8-340740afdce9", trackers.single().deviceId)
        assertEquals("OFFLINE", trackers.single().connectionStatus)
        assertEquals(100, trackers.single().batteryLevel)
        assertEquals(1_789_212_400_000, trackers.single().lastLocationAt)
        assertNull(trackers.single().lastObservedAt)
    }

    @Test
    fun `missing last location timestamp remains compatible`() {
        val tracker = Json.decodeFromString<TrackerDto>("""{"deviceId":"old-server"}""")

        assertNull(tracker.lastLocationAt)
    }
}
