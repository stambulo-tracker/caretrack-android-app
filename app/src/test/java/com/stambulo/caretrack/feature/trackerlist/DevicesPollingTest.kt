package com.stambulo.caretrack.feature.trackerlist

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
                assertEquals(TrackerConnectionUiState.Online, selected?.connectionState)

                repository.available = false
                advanceTimeBy(100)
                runCurrent()
                assertFalse(viewModel.uiState.value.isBackendAvailable)
                assertEquals(selected, viewModel.uiState.value.findDevice("google-id"))

                repository.available = true
                repository.trackers = repository.trackers.map { it.copy(batteryLevel = 25, trackingMode = "PRECISE") }
                advanceTimeBy(100)
                runCurrent()
                assertTrue(viewModel.uiState.value.isBackendAvailable)
                assertEquals(
                    "25%",
                    viewModel.uiState.value
                        .findDevice("google-id")
                        ?.batteryLabel,
                )
                assertEquals(
                    "PRECISE",
                    viewModel.uiState.value
                        .findDevice("google-id")
                        ?.trackingModeLabel,
                )

                repository.trackers = emptyList()
                advanceTimeBy(100)
                runCurrent()
                assertEquals(DevicesUiState.Empty, viewModel.uiState.value)
                assertNull(viewModel.uiState.value.findDevice("google-id"))
            } finally {
                viewModel.onStop()
            }
        }

    private class PollingRepository : TrackerRepository {
        var available = true
        var trackers = listOf(Tracker("google-id", "Google", "IDLE", "ONLINE", null, 78))

        override suspend fun getTrackers(): Result<List<Tracker>> = Result.success(trackers)

        override suspend fun checkHealth(): Result<Unit> =
            if (available) Result.success(Unit) else Result.failure(IllegalStateException("Unavailable"))
    }
}
