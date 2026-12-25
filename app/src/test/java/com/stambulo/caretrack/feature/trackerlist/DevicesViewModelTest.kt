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
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
class DevicesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `initial response includes recently offline devices`() =
        runTest(mainDispatcherRule.dispatcher) {
            val vm = DevicesViewModel(FakeRepository(Result.success(listOf(tracker("up"), tracker("down", "OFFLINE")))))
            try {
                runCurrent()
                assertEquals(listOf("up", "down"), vm.visibleIds())
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `online device becomes offline and can recover`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(listOf(tracker("a"))))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                repository.result = Result.success(listOf(tracker("a", "OFFLINE")))
                vm.pollNowForTest()
                runCurrent()
                val lost = vm.visibleDevices().single()
                assertEquals(TrackerConnectionUiState.Offline, lost.connectionState)
                assertEquals("Офлайн", lost.connectionLabel)
                assertFalse(lost.isOnline)
                assertEquals("80%", lost.batteryLabel)
                repository.result = Result.success(listOf(tracker("a")))
                vm.pollNowForTest()
                runCurrent()
                assertEquals(TrackerConnectionUiState.Online, vm.visibleDevices().single().connectionState)
                assertTrue(vm.visibleDevices().single().isOnline)
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `initially offline device remains visible and can recover`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(listOf(tracker("a", "OFFLINE"))))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                assertEquals(listOf("a"), vm.visibleIds())
                assertEquals(TrackerConnectionUiState.Offline, vm.visibleDevices().single().connectionState)
                assertEquals("Офлайн", vm.visibleDevices().single().connectionLabel)
                repository.result = Result.success(listOf(tracker("a")))
                vm.pollNowForTest()
                runCurrent()
                assertEquals(listOf("a"), vm.visibleIds())
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `successful refresh retains recently offline devices`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(listOf(tracker("a"))))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                repository.result = Result.success(listOf(tracker("a", "OFFLINE"), tracker("b")))
                vm.pollNowForTest()
                runCurrent()
                assertEquals(listOf("b", "a"), vm.visibleIds())
                vm.refresh()
                runCurrent()
                assertEquals(listOf("b", "a"), vm.visibleIds())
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
                assertTrue(vm.visibleDevices().single().isOnline)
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

    @Test
    fun `does not apply a second retention cutoff to server list results`() =
        runTest(mainDispatcherRule.dispatcher) {
            val now = System.currentTimeMillis()
            val repository =
                FakeRepository(
                    Result.success(
                        listOf(
                            tracker("older", "OFFLINE", now - Duration.ofDays(120).toMillis()),
                            tracker("unknown", "OFFLINE", null),
                            tracker("online", "ONLINE", now),
                            tracker("future", "ONLINE", now + 1),
                        ),
                    ),
                )
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                assertEquals(4, vm.visibleIds().size)
                vm.pollNowForTest()
                runCurrent()
                assertEquals(4, vm.visibleIds().size)
                vm.refresh()
                runCurrent()
                assertEquals(4, vm.visibleIds().size)
                repository.result = Result.success(emptyList())
                vm.pollNowForTest()
                runCurrent()
                assertTrue(vm.visibleIds().isEmpty())
            } finally {
                vm.onStop()
            }
        }

    @Test
    fun `display order remains deterministic after polling returns another input order`() =
        runTest(mainDispatcherRule.dispatcher) {
            val now = System.currentTimeMillis()
            val trackers =
                listOf(
                    Tracker("offline-old", "Zulu", false, now, 80, lastLocationAt = 100),
                    Tracker("online-z", "Zulu", true, now, 80),
                    Tracker("offline-new", "Alpha", false, now, 80, lastLocationAt = 200),
                    Tracker("online-a", "alpha", true, now, 80),
                )
            val repository = FakeRepository(Result.success(trackers))
            val vm = DevicesViewModel(repository)
            try {
                runCurrent()
                val expected = listOf("online-a", "online-z", "offline-new", "offline-old")
                assertEquals(expected, vm.visibleIds())

                repository.result = Result.success(trackers.reversed())
                vm.pollNowForTest()
                runCurrent()
                assertEquals(expected, vm.visibleIds())
            } finally {
                vm.onStop()
            }
        }

    private fun tracker(
        id: String,
        status: String = "ONLINE",
        lastSeenAt: Long? = System.currentTimeMillis(),
    ) = Tracker(id, id, status == "ONLINE", lastSeenAt, 80)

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

        var calls = 0

        override suspend fun getTrackers(): Result<List<Tracker>> =
            when (++calls) {
                1 -> first.await()
                else -> second
            }

        override suspend fun checkHealth() = Result.success(Unit)
    }
}
