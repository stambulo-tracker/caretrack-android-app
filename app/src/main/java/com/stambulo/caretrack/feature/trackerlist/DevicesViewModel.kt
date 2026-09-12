package com.stambulo.caretrack.feature.trackerlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stambulo.caretrack.data.repository.Tracker
import com.stambulo.caretrack.data.repository.TrackerRepository
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DevicesViewModel(
    private val repository: TrackerRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val _uiState = MutableStateFlow<DevicesUiState>(DevicesUiState.Loading)
    val uiState: StateFlow<DevicesUiState> = _uiState.asStateFlow()

    init {
        loadTrackers()
    }

    fun retry() = loadTrackers()

    private fun loadTrackers() {
        viewModelScope.launch {
            _uiState.value = DevicesUiState.Loading
            _uiState.value = repository.getTrackers().fold(
                onSuccess = { trackers ->
                    if (trackers.isEmpty()) {
                        DevicesUiState.Empty
                    } else {
                        DevicesUiState.Content(trackers.map(::toUiModel))
                    }
                },
                onFailure = { DevicesUiState.Error() },
            )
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

    private fun toUiModel(tracker: Tracker): TrackerListItemUiModel = TrackerListItemUiModel(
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
            minutes in 1..59 -> "Обновлено $minutes мин. назад"
            minutes in 60..(23 * 60 + 59) -> "Был в сети ${minutes / 60} ч. назад"
            else -> "Был в сети ${lastSeenFormatter.format(instant.atZone(clock.zone))}"
        }
    }
}

private val lastSeenFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("ru"))

private fun String?.toConnectionState(): TrackerConnectionUiState = when (this?.uppercase()) {
    "ONLINE" -> TrackerConnectionUiState.Online
    "OFFLINE" -> TrackerConnectionUiState.Offline
    else -> TrackerConnectionUiState.ConnectionLost
}

private fun String?.toConnectionLabel(): String = when (this?.uppercase()) {
    "ONLINE" -> "Онлайн"
    "OFFLINE" -> "Офлайн"
    "CONNECTION_LOST" -> "Связь потеряна"
    else -> this?.takeIf(String::isNotBlank) ?: "Нет данных"
}

private fun String.toIllustration(): DeviceIllustration =
    DeviceIllustration.entries[(hashCode() and Int.MAX_VALUE) % DeviceIllustration.entries.size]
