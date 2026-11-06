package com.stambulo.caretrack.feature.trackerlist

import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.data.repository.Tracker
import com.stambulo.caretrack.data.repository.TrackerRepository
import com.stambulo.caretrack.data.repository.TrackingMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceObservationTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test fun `observation renews only selected device while foreground`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = ObservationRepository()
            val model = DevicesViewModel(repository)
            runCurrent()
            assertEquals(emptyList<String>(), repository.observed)
            model.observeDevice("first")
            runCurrent()
            advanceTimeBy(30_000)
            runCurrent()
            assertEquals(listOf("first", "first"), repository.observed)
            model.observeDevice("second")
            runCurrent()
            assertEquals("second", repository.observed.last())
            model.onStop()
            val count = repository.observed.size
            advanceTimeBy(60_000)
            runCurrent()
            assertEquals(count, repository.observed.size)
            model.onStart()
            runCurrent()
            assertEquals(count + 1, repository.observed.size)
            assertEquals("second", repository.observed.last())
            model.observeDevice(null)
            advanceTimeBy(60_000)
            runCurrent()
            assertEquals(count + 1, repository.observed.size)
            model.onStop()
        }

    @Test fun `failed observation blocks mode command`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = ObservationRepository().apply { failObservation = true }
            val model = DevicesViewModel(repository)
            runCurrent()
            model.changeTrackingMode("first", TrackingMode.PRECISE)
            runCurrent()
            assertEquals(0, repository.commands)
            assertEquals(ModeCommandPhase.Failed, model.modeCommands.value["first"]?.phase)
            model.onStop()
        }

    private class ObservationRepository : TrackerRepository {
        override suspend fun getLatestLocation(deviceId: String): Result<DeviceLocation?> = Result.success(null)

        val observed = mutableListOf<String>()
        var commands = 0
        var failObservation = false

        override suspend fun markObserved(deviceId: String): Result<Unit> {
            observed += deviceId
            return if (failObservation) Result.failure(IllegalStateException("offline")) else Result.success(Unit)
        }

        override suspend fun getTrackers(): Result<List<Tracker>> =
            Result.success(listOf(Tracker("first", "Phone", "IDLE", "ONLINE", System.currentTimeMillis(), null)))

        override suspend fun checkHealth() = Result.success(Unit)

        override suspend fun sendTrackingMode(
            deviceId: String,
            mode: TrackingMode,
        ): Result<Unit> {
            commands++
            return Result.success(Unit)
        }
    }
}
