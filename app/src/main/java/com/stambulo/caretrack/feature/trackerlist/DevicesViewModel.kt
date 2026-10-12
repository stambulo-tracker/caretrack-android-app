package com.stambulo.caretrack.feature.trackerlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stambulo.caretrack.data.repository.Tracker
import com.stambulo.caretrack.data.repository.TrackerRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

class DevicesViewModel(
    private val repository: TrackerRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val pollingIntervalMs: Long = POLLING_INTERVAL_MS,
) : ViewModel() {
    private val _uiState = MutableStateFlow<DevicesUiState>(DevicesUiState.Loading)
    val uiState: StateFlow<DevicesUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var isSyncing = false

    init {
        onStart()
    }

    fun onStart() {
        startPolling()
    }

    fun onStop() {
        stopPolling()
    }

    fun retry() {
        _uiState.value = DevicesUiState.Loading
        syncNow()
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob =
            viewModelScope.launch {
                while (isActive) {
                    performSync()
                    delay(pollingIntervalMs)
                }
            }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun syncNow() {
        viewModelScope.launch {
            performSync()
        }
    }

    private suspend fun performSync() {
        if (isSyncing) return
        isSyncing = true
        try {
            val isHealthOk = repository.checkHealth().isSuccess
            if (!isHealthOk) {
                val currentState = _uiState.value
                _uiState.value =
                    if (currentState is DevicesUiState.Content) {
                        currentState.copy(isBackendAvailable = false)
                    } else {
                        DevicesUiState.Error(isBackendAvailable = false)
                    }
                return
            }

            repository.getTrackers().fold(
                onSuccess = { trackers ->
                    if (trackers.isEmpty()) {
                        _uiState.value = DevicesUiState.Empty
                    } else {
                        _uiState.value =
                            DevicesUiState.Content(
                                devices = trackers.map(::toUiModel),
                                isBackendAvailable = true,
                            )
                    }
                },
                onFailure = {
                    val currentState = _uiState.value
                    _uiState.value =
                        if (currentState is DevicesUiState.Content) {
                            currentState.copy(isBackendAvailable = false)
                        } else {
                            DevicesUiState.Error(isBackendAvailable = false)
                        }
                },
            )
        } finally {
            isSyncing = false
        }
    }

    companion object {
        fun factory(repository: TrackerRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(DevicesViewModel::class.java))
                    return DevicesViewModel(repository) as T
                }
            }
    }

    private fun toUiModel(tracker: Tracker): TrackerListItemUiModel =
        TrackerListItemUiModel(
            deviceId = tracker.deviceId,
            name = tracker.name?.takeIf(String::isNotBlank) ?: tracker.deviceId,
            connectionState = tracker.connectionStatus.toConnectionState(),
            connectionLabel = tracker.connectionStatus.toConnectionLabel(),
            lastSeenLabel = tracker.lastSeenAt?.let(::formatLastSeen) ?: "Нет данных",
            batteryLabel = tracker.batteryLevel?.let { "$it%" } ?: "Нет данных",
            trackingModeLabel = tracker.trackingMode?.takeIf(String::isNotBlank) ?: "Нет данных",
            illustration = tracker.deviceId.toIllustration(),
        )

    private fun formatLastSeen(timestamp: Long): String {
        val instant = Instant.ofEpochMilli(timestamp)
        val elapsed = Duration.between(instant, clock.instant())
        val minutes = elapsed.toMinutes()
        return when {
            minutes in 0..0 -> "Обновлено только что"
            minutes in 1..<MINUTES_PER_HOUR -> "Обновлено $minutes мин. назад"
            minutes in MINUTES_PER_HOUR..<MINUTES_PER_DAY -> "Был в сети ${minutes / MINUTES_PER_HOUR} ч. назад"
            else -> "Был в сети ${lastSeenFormatter.format(instant.atZone(clock.zone))}"
        }
    }
}

private val lastSeenFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("ru"))
private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
private const val POLLING_INTERVAL_MS = 12_000L

private fun String?.toConnectionState(): TrackerConnectionUiState =
    when (this?.uppercase()) {
        "ONLINE" -> TrackerConnectionUiState.Online
        "OFFLINE" -> TrackerConnectionUiState.Offline
        else -> TrackerConnectionUiState.ConnectionLost
    }

private fun String?.toConnectionLabel(): String =
    when (this?.uppercase()) {
        "ONLINE" -> "Онлайн"
        "OFFLINE" -> "Офлайн"
        "CONNECTION_LOST" -> "Связь потеряна"
        else -> this?.takeIf(String::isNotBlank) ?: "Нет данных"
    }

private fun String.toIllustration(): DeviceIllustration =
    DeviceIllustration.entries[(hashCode() and Int.MAX_VALUE) % DeviceIllustration.entries.size]
