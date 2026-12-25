package com.stambulo.caretrack.data.repository

import com.stambulo.caretrack.data.network.LocationDto
import com.stambulo.caretrack.data.network.LocationHistoryPageDto
import com.stambulo.caretrack.data.network.TrackerApi
import com.stambulo.caretrack.data.network.TrackerDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultTrackerRepositoryTest {
    @Test
    fun `maps v2 tracker fields and omits malformed device ids`() =
        runBlocking {
            val repository =
                DefaultTrackerRepository(
                    FakeTrackerApi(
                        trackers =
                            listOf(
                                TrackerDto(
                                    deviceId = "device-1",
                                    name = "Tracker",
                                    online = true,
                                    lastSeenAt = 123,
                                    batteryLevel = null,
                                ),
                                TrackerDto(deviceId = "", online = false),
                            ),
                    ),
                )

            assertEquals(
                listOf(Tracker("device-1", "Tracker", true, 123, null, null)),
                repository.getTrackers().getOrThrow(),
            )
        }

    @Test
    fun `maps location history and passes pagination cursor through`() =
        runBlocking {
            val api =
                FakeTrackerApi(
                    page =
                        LocationHistoryPageDto(
                            locations = listOf(LocationDto("device-1", 47.0, 28.0, null, 456)),
                            nextCursor = "opaque%2Fcursor",
                        ),
                )
            val page = DefaultTrackerRepository(api).getLocationHistory("device-1", "cursor").getOrThrow()

            assertEquals("opaque%2Fcursor", page.nextCursor)
            assertEquals(456, page.locations.single().timestamp)
            assertEquals("cursor", api.cursor)
        }

    @Test
    fun `propagates cancellation instead of wrapping as failure`() =
        runBlocking {
            val repository = DefaultTrackerRepository(FakeTrackerApi(failure = CancellationException("cancelled")))
            try {
                repository.getTrackers()
                throw AssertionError("Cancellation should be rethrown")
            } catch (cancelled: CancellationException) {
                assertEquals("cancelled", cancelled.message)
            }
        }

    @Test
    fun `returns health success when api check succeeds`() =
        runBlocking {
            assertTrue(DefaultTrackerRepository(FakeTrackerApi()).checkHealth().isSuccess)
        }

    private class FakeTrackerApi(
        private val trackers: List<TrackerDto> = emptyList(),
        private val page: LocationHistoryPageDto = LocationHistoryPageDto(emptyList(), null),
        private val failure: Exception? = null,
    ) : TrackerApi {
        var cursor: String? = null

        override suspend fun getTrackers(): List<TrackerDto> {
            failure?.let { throw it }
            return trackers
        }

        override suspend fun getLocations(deviceId: String): List<LocationDto> = page.locations

        override suspend fun getLocationHistory(
            deviceId: String,
            cursor: String?,
            limit: Int,
        ): LocationHistoryPageDto {
            this.cursor = cursor
            return page
        }

        override suspend fun checkHealth() = Unit
    }
}
