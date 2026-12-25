package com.stambulo.caretrack.data.network.v2

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackerApiV2AdapterTest {
    @Test
    fun `maps v2 devices to repository DTO including status and timestamps`() =
        runTest {
            val api =
                FakeTrackerApiV2(
                    trackers =
                        listOf(
                            TrackerV2DeviceDto(
                                deviceId = "device-1",
                                name = "Phone",
                                batteryLevel = null,
                                lastSeenAt = "2026-12-25T12:34:56.123456Z",
                                online = true,
                                lastLocationAt = "2026-12-25T12:34:55.000001Z",
                            ),
                        ),
                )

            val tracker = TrackerApiV2Adapter(api).getTrackers().single()

            assertEquals("device-1", tracker.deviceId)
            assertEquals("Phone", tracker.name)
            assertEquals(true, tracker.online)
            assertEquals(1_798_202_096_123L, tracker.lastSeenAt)
            assertEquals(1_798_202_095_000L, tracker.lastLocationAt)
            assertNull(tracker.batteryLevel)
        }

    @Test
    fun `maps latest v2 location to the existing location DTO`() =
        runTest {
            val api =
                FakeTrackerApiV2(
                    page =
                        TrackerV2HistoryPageDto(
                            locations =
                                listOf(
                                    TrackerV2LocationDto(
                                        id = "point-1",
                                        latitude = 47.0,
                                        longitude = 28.0,
                                        accuracy = null,
                                        measuredAt = "2026-12-25T12:34:55.000001Z",
                                    ),
                                ),
                        ),
                )

            val location = TrackerApiV2Adapter(api).getLocations("device-1").single()

            assertEquals("device-1", location.deviceId)
            assertEquals(47.0, location.latitude!!, 0.0)
            assertEquals(28.0, location.longitude!!, 0.0)
            assertNull(location.accuracy)
            assertEquals(1_798_202_095_000L, location.timestamp)
            assertEquals(1, api.requestedLimit)
        }

    @Test
    fun `health and delete delegate to v2 API`() =
        runTest {
            val api = FakeTrackerApiV2()
            val adapter = TrackerApiV2Adapter(api)

            adapter.checkHealth()
            adapter.deleteTracker("device-1")

            assertEquals("device-1", api.deletedDeviceId)
        }

    @Test
    fun `invalid timestamp is classified as invalid server response`() =
        runTest {
            val api =
                FakeTrackerApiV2(
                    trackers =
                        listOf(
                            TrackerV2DeviceDto(
                                deviceId = "device-1",
                                name = "Phone",
                                batteryLevel = null,
                                lastSeenAt = "not-a-timestamp",
                                online = false,
                                lastLocationAt = "2026-12-25T12:34:55Z",
                            ),
                        ),
                )

            try {
                TrackerApiV2Adapter(api).getTrackers()
                throw AssertionError("Invalid timestamp must be rejected")
            } catch (error: TrackerApiV2Exception.InvalidResponse) {
                assertEquals("Tracker Server returned an invalid timestamp", error.message)
            }
        }

    private class FakeTrackerApiV2(
        private val trackers: List<TrackerV2DeviceDto> = emptyList(),
        private val page: TrackerV2HistoryPageDto = TrackerV2HistoryPageDto(emptyList()),
    ) : TrackerApiV2 {
        var requestedLimit: Int? = null
        var deletedDeviceId: String? = null

        override suspend fun health() = TrackerV2HealthDto("UP")

        override suspend fun getTrackers() = trackers

        override suspend fun getLocations(
            deviceId: String,
            limit: Int,
            cursor: String?,
        ): TrackerV2HistoryPageDto {
            requestedLimit = limit
            return page
        }

        override suspend fun renameTracker(
            deviceId: String,
            name: String,
        ) = Unit

        override suspend fun deleteTracker(deviceId: String) {
            deletedDeviceId = deviceId
        }
    }
}
