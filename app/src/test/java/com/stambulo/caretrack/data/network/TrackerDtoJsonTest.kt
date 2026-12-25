package com.stambulo.caretrack.data.network

import com.stambulo.caretrack.data.network.v2.TrackerV2DeviceDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackerDtoJsonTest {
    @Test
    fun `decodes v2 tracker fields including optional battery`() {
        val tracker =
            Json.decodeFromString<TrackerV2DeviceDto>(
                """
                {
                  "deviceId":"device-1",
                  "name":"Phone",
                  "batteryLevel":null,
                  "lastSeenAt":"2026-12-25T12:34:56.123456Z",
                  "online":true,
                  "lastLocationAt":"2026-12-25T12:34:55.000001Z"
                }
                """.trimIndent(),
            )

        assertEquals("device-1", tracker.deviceId)
        assertEquals(true, tracker.online)
        assertEquals("2026-12-25T12:34:56.123456Z", tracker.lastSeenAt)
        assertNull(tracker.batteryLevel)
    }

    @Test
    fun `history page accepts omitted next cursor`() {
        val page =
            Json.decodeFromString<com.stambulo.caretrack.data.network.v2.TrackerV2HistoryPageDto>(
                """{"locations":[]}""",
            )
        assertEquals(emptyList<com.stambulo.caretrack.data.network.v2.TrackerV2LocationDto>(), page.locations)
        assertNull(page.nextCursor)
    }
}
