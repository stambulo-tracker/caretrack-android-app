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
class TrackingModeCommandTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test fun `waits for confirmed mode and ignores duplicate taps`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = CommandRepository()
            val model = DevicesViewModel(repository)
            runCurrent()
            model.changeTrackingMode("device", TrackingMode.PRECISE)
            model.changeTrackingMode("device", TrackingMode.COARSE)
            runCurrent()
            assertEquals(1, repository.commands)
            assertEquals(listOf("observed", "command"), repository.events)
            assertEquals(ModeCommandPhase.Waiting, model.modeCommands.value["device"]?.phase)
            assertEquals(
                "IDLE",
                model.uiState.value
                    .findDevice("device")
                    ?.trackingModeLabel,
            )
            repository.mode = "PRECISE"
            advanceTimeBy(3_000)
            runCurrent()
            assertEquals(ModeCommandPhase.Confirmed, model.modeCommands.value["device"]?.phase)
            assertEquals(
                "PRECISE",
                model.uiState.value
                    .findDevice("device")
                    ?.trackingModeLabel,
            )
            model.onStop()
        }

    @Test fun `send failure preserves actual mode and allows retry`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = CommandRepository().apply { fail = true }
            val model = DevicesViewModel(repository)
            runCurrent()
            model.changeTrackingMode("device", TrackingMode.COARSE)
            runCurrent()
            assertEquals(ModeCommandPhase.Failed, model.modeCommands.value["device"]?.phase)
            assertEquals(
                "IDLE",
                model.uiState.value
                    .findDevice("device")
                    ?.trackingModeLabel,
            )
            repository.fail = false
            model.changeTrackingMode("device", TrackingMode.COARSE)
            runCurrent()
            assertEquals(2, repository.commands)
            advanceTimeBy(90_000)
            runCurrent()
            assertEquals(ModeCommandPhase.TimedOut, model.modeCommands.value["device"]?.phase)
            model.onStop()
        }

    @Test fun `idle maps to stop command`() {
        assertEquals("STOP", TrackingMode.IDLE.command)
        assertEquals("PRECISE", TrackingMode.PRECISE.command)
    }

    private class CommandRepository : TrackerRepository {
        override suspend fun getLatestLocation(deviceId: String): Result<DeviceLocation?> = Result.success(null)

        val events = mutableListOf<String>()

        override suspend fun markObserved(deviceId: String): Result<Unit> {
            events += "observed"
            return Result.success(Unit)
        }

        var mode = "IDLE"
        var commands = 0
        var fail = false

        override suspend fun getTrackers(): Result<List<Tracker>> {
            val tracker = Tracker("device", "Phone", mode, "ONLINE", System.currentTimeMillis(), null)
            return Result.success(listOf(tracker))
        }

        override suspend fun checkHealth() = Result.success(Unit)

        override suspend fun sendTrackingMode(
            deviceId: String,
            mode: TrackingMode,
        ): Result<Unit> {
            commands++
            events += "command"
            return if (fail) Result.failure(IllegalStateException("network")) else Result.success(Unit)
        }
    }
}
