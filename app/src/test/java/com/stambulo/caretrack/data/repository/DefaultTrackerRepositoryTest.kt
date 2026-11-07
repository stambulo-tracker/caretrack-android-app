package com.stambulo.caretrack.data.repository

import com.stambulo.caretrack.data.network.LocationDto
import com.stambulo.caretrack.data.network.TrackerApi
import com.stambulo.caretrack.data.network.TrackerDto
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultTrackerRepositoryTest {
    @Test
    fun `preserves backend app version`() =
        runBlocking {
            val repository =
                DefaultTrackerRepository(FakeTrackerApi(listOf(TrackerDto(deviceId = "phone", appVersion = "3.2.1"))))

            assertEquals(
                "3.2.1",
                repository
                    .getTrackers()
                    .getOrThrow()
                    .single()
                    .appVersion,
            )
        }

    @Test
    fun `maps API response and keeps optional values nullable`() =
        runBlocking {
            val repository =
                DefaultTrackerRepository(
                    FakeTrackerApi(
                        listOf(
                            TrackerDto(
                                deviceId = "device-1",
                                name = "Tracker",
                                trackingMode = "IDLE",
                                connectionStatus = "OFFLINE",
                                lastSeenAt = 1_789_212_411_481,
                                lastLocationAt = 1_789_212_400_000,
                                batteryLevel = 100,
                            ),
                        ),
                    ),
                )

            assertEquals(
                listOf(
                    Tracker(
                        "device-1",
                        "Tracker",
                        "IDLE",
                        "OFFLINE",
                        1_789_212_411_481,
                        100,
                        lastLocationAt = 1_789_212_400_000,
                    ),
                ),
                repository.getTrackers().getOrThrow(),
            )
        }

    @Test
    fun `returns failure when API throws`() =
        runBlocking {
            val repository =
                DefaultTrackerRepository(
                    object : TrackerApi {
                        override suspend fun getLocations(deviceId: String): List<LocationDto> = emptyList()

                        override suspend fun markObserved(deviceId: String) = Unit

                        override suspend fun sendTrackingMode(
                            deviceId: String,
                            mode: com.stambulo.caretrack.data.repository.TrackingMode,
                        ): Unit = error("Unexpected command")

                        override suspend fun getTrackers(): List<TrackerDto> = error("Network unavailable")

                        override suspend fun checkHealth(): Unit = error("Network unavailable")
                    },
                )

            assertTrue(repository.getTrackers().isFailure)
        }

    @Test
    fun `returns an empty success result for an empty API response`() =
        runBlocking {
            val repository = DefaultTrackerRepository(FakeTrackerApi(emptyList()))

            assertEquals(emptyList<Tracker>(), repository.getTrackers().getOrThrow())
        }

    @Test
    fun `ignores malformed trackers without device ids`() =
        runBlocking {
            val repository =
                DefaultTrackerRepository(
                    FakeTrackerApi(
                        listOf(
                            TrackerDto(deviceId = null, name = "Missing"),
                            TrackerDto(deviceId = "   ", name = "Blank"),
                            TrackerDto(deviceId = "device-1", name = "Valid"),
                        ),
                    ),
                )

            assertEquals(
                listOf(Tracker("device-1", "Valid", null, null, null, null)),
                repository.getTrackers().getOrThrow(),
            )
        }

    @Test
    fun `returns health success when API checkHealth succeeds`() =
        runBlocking {
            val repository = DefaultTrackerRepository(FakeTrackerApi(emptyList()))

            assertTrue(repository.checkHealth().isSuccess)
        }

    @Test
    fun `returns health failure when API checkHealth throws`() =
        runBlocking {
            val repository =
                DefaultTrackerRepository(
                    object : TrackerApi {
                        override suspend fun getLocations(deviceId: String): List<LocationDto> = emptyList()

                        override suspend fun markObserved(deviceId: String) = Unit

                        override suspend fun sendTrackingMode(
                            deviceId: String,
                            mode: com.stambulo.caretrack.data.repository.TrackingMode,
                        ): Unit = error("Unexpected command")

                        override suspend fun getTrackers(): List<TrackerDto> = emptyList()

                        override suspend fun checkHealth(): Unit = error("Backend down")
                    },
                )

            assertTrue(repository.checkHealth().isFailure)
        }

    private class FakeTrackerApi(
        private val trackers: List<TrackerDto>,
    ) : TrackerApi {
        override suspend fun getLocations(deviceId: String): List<LocationDto> = emptyList()

        override suspend fun markObserved(deviceId: String) = Unit

        override suspend fun sendTrackingMode(
            deviceId: String,
            mode: com.stambulo.caretrack.data.repository.TrackingMode,
        ): Unit = error("Unexpected command")

        override suspend fun getTrackers(): List<TrackerDto> = trackers

        override suspend fun checkHealth() = Unit
    }
}
