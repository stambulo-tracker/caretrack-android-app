package com.stambulo.caretrack.data.repository

import com.stambulo.caretrack.data.network.TrackerApi
import com.stambulo.caretrack.data.network.TrackerDto
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultTrackerRepositoryTest {
    @Test
    fun `maps API response and keeps optional values nullable`() = runBlocking {
        val repository = DefaultTrackerRepository(
            FakeTrackerApi(
                listOf(
                    TrackerDto(
                        deviceId = "device-1",
                        name = "Tracker",
                        trackingMode = "IDLE",
                        connectionStatus = "OFFLINE",
                        lastSeenAt = 1_789_212_411_481,
                        batteryLevel = 100,
                    ),
                ),
            ),
        )

        assertEquals(
            listOf(Tracker("device-1", "Tracker", "IDLE", "OFFLINE", 1_789_212_411_481, 100)),
            repository.getTrackers().getOrThrow(),
        )
    }

    @Test
    fun `returns failure when API throws`() = runBlocking {
        val repository = DefaultTrackerRepository(object : TrackerApi {
            override suspend fun getTrackers(): List<TrackerDto> = error("Network unavailable")
        })

        assertTrue(repository.getTrackers().isFailure)
    }

    private class FakeTrackerApi(
        private val trackers: List<TrackerDto>,
    ) : TrackerApi {
        override suspend fun getTrackers(): List<TrackerDto> = trackers
    }
}
