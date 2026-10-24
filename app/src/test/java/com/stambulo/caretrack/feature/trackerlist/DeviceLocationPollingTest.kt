package com.stambulo.caretrack.feature.trackerlist

import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.data.repository.Tracker
import com.stambulo.caretrack.data.repository.TrackerRepository
import com.stambulo.caretrack.data.repository.TrackingMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceLocationPollingTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test fun `retains last point on error and stops requests in background`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = LocationRepository()
            val model = DevicesViewModel(repository)
            model.observeDevice("first")
            runCurrent()
            assertEquals(repository.point, model.locationState.value.point)
            repository.result = Result.failure(IllegalStateException("offline"))
            advanceTimeBy(12_000)
            runCurrent()
            assertTrue(model.locationState.value.hasError)
            assertEquals(repository.point, model.locationState.value.point)
            model.onStop()
            val requests = repository.requests
            advanceTimeBy(30_000)
            runCurrent()
            assertEquals(requests, repository.requests)
            model.onStart()
            runCurrent()
            assertEquals(requests + 1, repository.requests)
            model.onStop()
        }

    @Test fun `switching devices clears old coordinates while next request is pending`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = LocationRepository()
            val model = DevicesViewModel(repository)
            model.observeDevice("first")
            runCurrent()
            val pending = CompletableDeferred<Result<DeviceLocation?>>()
            repository.pending = pending
            model.observeDevice("second")
            runCurrent()
            assertEquals("second", model.locationState.value.deviceId)
            assertNull(model.locationState.value.point)
            pending.complete(Result.success(null))
            runCurrent()
            assertNull(model.locationState.value.point)
            assertEquals(false, model.locationState.value.isLoading)
            model.onStop()
        }

    private class LocationRepository : TrackerRepository {
        val point = DeviceLocation(47.0, 28.0, 10f, 1_000)
        var result: Result<DeviceLocation?> = Result.success(point)
        var pending: CompletableDeferred<Result<DeviceLocation?>>? = null
        var requests = 0

        override suspend fun getLatestLocation(deviceId: String): Result<DeviceLocation?> {
            requests++
            return pending?.await() ?: result
        }

        override suspend fun getTrackers(): Result<List<Tracker>> = Result.success(emptyList())

        override suspend fun checkHealth(): Result<Unit> = Result.success(Unit)

        override suspend fun markObserved(deviceId: String): Result<Unit> = Result.success(Unit)

        override suspend fun sendTrackingMode(
            deviceId: String,
            mode: TrackingMode,
        ): Result<Unit> = Result.success(Unit)
    }
}
