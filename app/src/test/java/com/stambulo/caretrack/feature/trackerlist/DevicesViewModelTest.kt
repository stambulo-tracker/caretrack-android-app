package com.stambulo.caretrack.feature.trackerlist

import com.stambulo.caretrack.data.repository.Tracker
import com.stambulo.caretrack.data.repository.TrackerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class DevicesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `loads tracker content and maps backend values for display`() =
        runTest(mainDispatcherRule.dispatcher) {
            val now = Instant.parse("2026-09-12T12:00:00Z")
            val viewModel =
                DevicesViewModel(
                    repository =
                        FakeTrackerRepository(
                            Result.success(
                                listOf(
                                    Tracker(
                                        deviceId = "device-1",
                                        name = "Tracker One",
                                        trackingMode = "IDLE",
                                        connectionStatus = "ONLINE",
                                        lastSeenAt = now.minusSeconds(30 * 60).toEpochMilli(),
                                        batteryLevel = 80,
                                    ),
                                ),
                            ),
                        ),
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                )

            try {
                runCurrent()

                assertEquals(
                    DevicesUiState.Content(
                        listOf(
                            TrackerListItemUiModel(
                                deviceId = "device-1",
                                name = "Tracker One",
                                connectionState = TrackerConnectionUiState.Online,
                                connectionLabel = "Онлайн",
                                lastSeenLabel = "Обновлено 30 мин. назад",
                                batteryLabel = "80%",
                                trackingModeLabel = "IDLE",
                                illustration =
                                    DeviceIllustration.entries[
                                        ("device-1".hashCode() and Int.MAX_VALUE) %
                                            DeviceIllustration.entries.size,
                                    ],
                            ),
                        ),
                    ),
                    viewModel.uiState.value,
                )
            } finally {
                viewModel.stopForTest()
            }
        }

    @Test
    fun `emits empty state for an empty successful response`() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = DevicesViewModel(FakeTrackerRepository(Result.success(emptyList())))

            try {
                runCurrent()

                assertEquals(DevicesUiState.Empty, viewModel.uiState.value)
            } finally {
                viewModel.stopForTest()
            }
        }

    @Test
    fun `emits error then reloads successfully after retry`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository =
                FakeTrackerRepository(
                    Result.failure(IllegalStateException("Network unavailable")),
                )
            val viewModel = DevicesViewModel(repository)

            try {
                runCurrent()
                assertEquals(DevicesUiState.Error(), viewModel.uiState.value)

                repository.result =
                    Result.success(
                        listOf(Tracker("device-1", "Tracker", "IDLE", "OFFLINE", null, null)),
                    )
                viewModel.retry()
                runCurrent()

                assertEquals(2, repository.calls)
                val state = viewModel.uiState.value as DevicesUiState.Content
                assertEquals(TrackerConnectionUiState.Offline, state.devices.single().connectionState)
                assertEquals(true, state.isBackendAvailable)
            } finally {
                viewModel.stopForTest()
            }
        }

    @Test
    fun `uses unavailable labels for missing optional values and formats old last seen time`() =
        runTest(mainDispatcherRule.dispatcher) {
            val now = Instant.parse("2026-09-12T12:00:00Z")
            val viewModel =
                DevicesViewModel(
                    repository =
                        FakeTrackerRepository(
                            Result.success(
                                listOf(
                                    Tracker(
                                        "device-1",
                                        null,
                                        null,
                                        null,
                                        now.minusSeconds(24 * 60 * 60).toEpochMilli(),
                                        null,
                                    ),
                                ),
                            ),
                        ),
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                )

            try {
                runCurrent()

                val device = (viewModel.uiState.value as DevicesUiState.Content).devices.single()
                assertEquals("device-1", device.name)
                assertEquals(TrackerConnectionUiState.ConnectionLost, device.connectionState)
                assertEquals("Нет данных", device.connectionLabel)
                assertEquals("Нет данных", device.batteryLabel)
                assertEquals("Нет данных", device.trackingModeLabel)
                assertEquals("Был в сети 11 сент., 12:00", device.lastSeenLabel)
            } finally {
                viewModel.stopForTest()
            }
        }

    private fun DevicesViewModel.stopForTest() {
        onStop()
    }

    private class FakeTrackerRepository(
        var result: Result<List<Tracker>>,
    ) : TrackerRepository {
        var calls = 0
        var healthResult: Result<Unit> = Result.success(Unit)

        override suspend fun getTrackers(): Result<List<Tracker>> {
            calls += 1
            return result
        }

        override suspend fun checkHealth(): Result<Unit> = healthResult
    }
}
