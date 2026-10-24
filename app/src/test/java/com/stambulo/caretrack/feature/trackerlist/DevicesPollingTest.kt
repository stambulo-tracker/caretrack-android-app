package com.stambulo.caretrack.feature.trackerlist

import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.data.repository.Tracker
import com.stambulo.caretrack.data.repository.TrackerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DevicesPollingTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `polling preserves selected tracker during outage and recovers then detects removal`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = PollingRepository()
            val viewModel = DevicesViewModel(repository, pollingIntervalMs = 100)
            try {
                runCurrent()
                val selected = viewModel.uiState.value.findDevice("google-id")
                assertDeviceState(viewModel, TrackerConnectionUiState.Online, isDetailsAvailable = true)

                repository.available = false
                advanceTimeBy(100)
                runCurrent()
                assertFalse(viewModel.uiState.value.isBackendAvailable)
                assertEquals(selected, viewModel.uiState.value.findDevice("google-id"))

                repository.available = true
                repository.trackers =
                    repository.trackers.map {
                        it.copy(
                            connectionStatus = "OFFLINE",
                            batteryLevel = 25,
                            trackingMode = "PRECISE",
                        )
                    }
                advanceTimeBy(100)
                runCurrent()
                assertTrue(viewModel.uiState.value.isBackendAvailable)
                assertDeviceState(viewModel, TrackerConnectionUiState.ConnectionLost, isDetailsAvailable = false)
                assertEquals(
                    "Нет данных",
                    viewModel.uiState.value
                        .findDevice("google-id")
                        ?.batteryLabel,
                )
                assertEquals(
                    "Нет данных",
                    viewModel.uiState.value
                        .findDevice("google-id")
                        ?.trackingModeLabel,
                )

                repository.available = false
                advanceTimeBy(100)
                runCurrent()
                assertFalse(viewModel.uiState.value.isBackendAvailable)
                assertDeviceState(viewModel, TrackerConnectionUiState.ConnectionLost, isDetailsAvailable = false)

                repository.available = true
                repository.trackers = repository.trackers.map { it.copy(connectionStatus = "ONLINE") }
                advanceTimeBy(100)
                runCurrent()
                assertTrue(viewModel.uiState.value.isBackendAvailable)
                assertDeviceState(viewModel, TrackerConnectionUiState.Online, isDetailsAvailable = true)

                repository.trackers = emptyList()
                advanceTimeBy(100)
                runCurrent()
                assertEquals(DevicesUiState.Empty(), viewModel.uiState.value)
                assertNull(viewModel.uiState.value.findDevice("google-id"))
            } finally {
                viewModel.onStop()
            }
        }

    private fun assertDeviceState(
        viewModel: DevicesViewModel,
        connectionState: TrackerConnectionUiState,
        isDetailsAvailable: Boolean,
    ) {
        val device = viewModel.uiState.value.findDevice("google-id")
        assertEquals(connectionState, device?.connectionState)
        assertEquals(isDetailsAvailable, device?.isDetailsAvailable)
    }

    private class PollingRepository : TrackerRepository {
        override suspend fun getLatestLocation(deviceId: String): Result<DeviceLocation?> = Result.success(null)

        override suspend fun markObserved(deviceId: String): Result<Unit> = Result.success(Unit)

        override suspend fun sendTrackingMode(
            deviceId: String,
            mode: com.stambulo.caretrack.data.repository.TrackingMode,
        ): Result<Unit> = error("Unexpected command")

        var available = true
        var trackers = listOf(Tracker("google-id", "Google", "IDLE", "ONLINE", null, 78))

        override suspend fun getTrackers(): Result<List<Tracker>> =
            if (available) Result.success(trackers) else Result.failure(IllegalStateException("Unavailable"))

        override suspend fun checkHealth(): Result<Unit> =
            if (available) Result.success(Unit) else Result.failure(IllegalStateException("Unavailable"))
    }
}
