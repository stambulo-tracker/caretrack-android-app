package com.stambulo.caretrack.feature.trackerlist

import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.data.repository.Tracker
import com.stambulo.caretrack.data.repository.TrackerRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DevicesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `initial response shows only online devices`() =
        runTest(mainDispatcherRule.dispatcher) {
            val vm = DevicesViewModel(FakeRepository(Result.success(listOf(tracker("up"), tracker("down", "OFFLINE")))))
            try {
                runCurrent()
                assertEquals(listOf("up"), vm.visibleIds())
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `online device becomes connection lost and can recover`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(listOf(tracker("a"))))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                repository.result = Result.success(listOf(tracker("a", "OFFLINE")))
                vm.pollNowForTest()
                runCurrent()
                val lost = vm.visibleDevices().single()
                assertEquals(TrackerConnectionUiState.ConnectionLost, lost.connectionState)
                assertEquals("Связь потеряна", lost.connectionLabel)
                assertFalse(lost.isDetailsAvailable)
                assertEquals("Нет данных", lost.batteryLabel)
                repository.result = Result.success(listOf(tracker("a")))
                vm.pollNowForTest()
                runCurrent()
                assertEquals(TrackerConnectionUiState.Online, vm.visibleDevices().single().connectionState)
                assertTrue(vm.visibleDevices().single().isDetailsAvailable)
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `initially offline device appears after becoming online`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(listOf(tracker("a", "OFFLINE"))))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                assertTrue(vm.visibleIds().isEmpty())
                repository.result = Result.success(listOf(tracker("a")))
                vm.pollNowForTest()
                runCurrent()
                assertEquals(listOf("a"), vm.visibleIds())
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `successful refresh discards offline session history`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(listOf(tracker("a"))))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                repository.result = Result.success(listOf(tracker("a", "OFFLINE"), tracker("b")))
                vm.pollNowForTest()
                runCurrent()
                assertEquals(listOf("a", "b"), vm.visibleIds())
                vm.refresh()
                runCurrent()
                assertEquals(listOf("b"), vm.visibleIds())
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `failed refresh retains devices and connection history`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(listOf(tracker("a"))))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                repository.result = Result.failure(IllegalStateException("offline"))
                vm.refresh()
                runCurrent()
                assertEquals(listOf("a"), vm.visibleIds())
                assertTrue(vm.visibleDevices().single().isDetailsAvailable)
                assertFalse((vm.uiState.value as DevicesUiState.Content).isBackendAvailable)
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `refresh indicator remains active until request result is published`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(listOf(tracker("a"))))
            val refreshResponse = CompletableDeferred<Result<List<Tracker>>>()
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                repository.deferredResult = refreshResponse
                vm.refresh()
                runCurrent()
                assertTrue(vm.uiState.value.isRefreshing)

                refreshResponse.complete(Result.success(listOf(tracker("b"))))
                runCurrent()

                assertFalse(vm.uiState.value.isRefreshing)
                assertEquals(listOf("b"), vm.visibleIds())
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `backend failure does not change device status`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(listOf(tracker("a"))))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                repository.result = Result.failure(IllegalStateException("offline"))
                repository.healthResult = Result.failure(IllegalStateException("health route down"))
                vm.pollNowForTest()
                runCurrent()
                assertEquals(TrackerConnectionUiState.Online, vm.visibleDevices().single().connectionState)
                assertFalse((vm.uiState.value as DevicesUiState.Content).isBackendAvailable)
                assertEquals(0, repository.healthChecks)
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `repeated polling does not duplicate devices`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(listOf(tracker("a"))))
            val vm = DevicesViewModel(repository, pollingIntervalMs = 12_000)
            try {
                runCurrent()
                advanceTimeBy(36_000)
                runCurrent()
                assertEquals(listOf("a"), vm.visibleIds())
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `empty list supports pull refresh`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(emptyList()))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                assertEquals(DevicesUiState.Empty(), vm.uiState.value)
                repository.result = Result.success(listOf(tracker("a")))
                vm.refresh()
                runCurrent()
                assertEquals(listOf("a"), vm.visibleIds())
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `refresh waits for an in flight polling request and then replaces its result`() =
        runTest(mainDispatcherRule.dispatcher) {
            val pollingResponse = CompletableDeferred<Result<List<Tracker>>>()
            val repository = QueuedRepository(pollingResponse, Result.success(listOf(tracker("new"))))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                assertEquals(1, repository.calls)
                vm.refresh()
                runCurrent()
                assertEquals(1, repository.calls)
                pollingResponse.complete(Result.success(listOf(tracker("old"))))
                runCurrent()
                assertEquals(listOf("new"), vm.visibleIds())
                assertEquals(2, repository.calls)
            } finally {
                vm.onStop()
            }
        }

    private fun tracker(
        id: String,
        status: String = "ONLINE",
    ) = Tracker(id, id, "IDLE", status, null, 80)

    private fun DevicesViewModel.visibleIds() = visibleDevices().map { it.deviceId }

    private fun DevicesViewModel.visibleDevices(): List<TrackerListItemUiModel> =
        (uiState.value as? DevicesUiState.Content)?.devices.orEmpty()

    private fun DevicesViewModel.pollNowForTest() {
        onStop()
        onStart()
    }

    private class FakeRepository(
        var result: Result<List<Tracker>>,
    ) : TrackerRepository {
        override suspend fun getLatestLocation(deviceId: String): Result<DeviceLocation?> = Result.success(null)

        override suspend fun markObserved(deviceId: String): Result<Unit> = Result.success(Unit)

        override suspend fun sendTrackingMode(
            deviceId: String,
            mode: com.stambulo.caretrack.data.repository.TrackingMode,
        ): Result<Unit> = error("Unexpected command")

        var deferredResult: CompletableDeferred<Result<List<Tracker>>>? = null
        var healthResult: Result<Unit> = Result.success(Unit)
        var healthChecks = 0

        override suspend fun getTrackers() = deferredResult?.await() ?: result

        override suspend fun checkHealth(): Result<Unit> {
            healthChecks += 1
            return healthResult
        }
    }

    private class QueuedRepository(
        private val first: CompletableDeferred<Result<List<Tracker>>>,
        private val second: Result<List<Tracker>>,
    ) : TrackerRepository {
        override suspend fun getLatestLocation(deviceId: String): Result<DeviceLocation?> = Result.success(null)

        override suspend fun markObserved(deviceId: String): Result<Unit> = Result.success(Unit)

        override suspend fun sendTrackingMode(
            deviceId: String,
            mode: com.stambulo.caretrack.data.repository.TrackingMode,
        ): Result<Unit> = error("Unexpected command")

        var calls = 0

        override suspend fun getTrackers(): Result<List<Tracker>> =
            when (++calls) {
                1 -> first.await()
                else -> second
            }

        override suspend fun checkHealth() = Result.success(Unit)
    }
}
