package com.stambulo.caretrack.feature.trackerlist

import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.data.repository.Tracker
import com.stambulo.caretrack.data.repository.TrackerRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DevicesViewModelLoadingTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `keeps loading visible until the initial request succeeds`() =
        runTest(mainDispatcherRule.dispatcher) {
            val response = CompletableDeferred<Result<List<Tracker>>>()
            val viewModel = DevicesViewModel(DeferredTrackerRepository(response))

            runCurrent()
            assertEquals(DevicesUiState.Loading(), viewModel.uiState.value)

            response.complete(Result.success(listOf(tracker("first-device"))))
            runCurrent()

            assertEquals("first-device", viewModel.contentDeviceId())
            viewModel.onStop()
        }

    @Test
    fun `returns to loading while retry request is pending`() =
        runTest(mainDispatcherRule.dispatcher) {
            val initialResponse = CompletableDeferred<Result<List<Tracker>>>()
            val retryResponse = CompletableDeferred<Result<List<Tracker>>>()
            val viewModel =
                DevicesViewModel(
                    DeferredTrackerRepository(initialResponse, retryResponse),
                )

            initialResponse.complete(Result.success(listOf(tracker("first-device"))))
            runCurrent()
            assertEquals("first-device", viewModel.contentDeviceId())

            viewModel.retry()
            runCurrent()
            try {
                assertEquals("first-device", viewModel.contentDeviceId())

                retryResponse.complete(Result.success(listOf(tracker("updated-device"))))
                runCurrent()

                assertEquals("updated-device", viewModel.contentDeviceId())
            } finally {
                viewModel.onStop()
            }
        }

    private fun tracker(deviceId: String) =
        Tracker(
            deviceId = deviceId,
            name = deviceId,
            trackingMode = "IDLE",
            connectionStatus = "ONLINE",
            lastSeenAt = System.currentTimeMillis(),
            batteryLevel = null,
        )

    private fun DevicesViewModel.contentDeviceId(): String {
        val content = uiState.value as DevicesUiState.Content
        return content.devices.single().deviceId
    }

    private class DeferredTrackerRepository(
        vararg responses: CompletableDeferred<Result<List<Tracker>>>,
    ) : TrackerRepository {
        override suspend fun getLatestLocation(deviceId: String): Result<DeviceLocation?> = Result.success(null)

        override suspend fun markObserved(deviceId: String): Result<Unit> = Result.success(Unit)

        override suspend fun sendTrackingMode(
            deviceId: String,
            mode: com.stambulo.caretrack.data.repository.TrackingMode,
        ): Result<Unit> = error("Unexpected command")

        private val responses = responses.iterator()

        override suspend fun getTrackers(): Result<List<Tracker>> = responses.next().await()

        override suspend fun checkHealth(): Result<Unit> = Result.success(Unit)
    }
}
