package com.stambulo.caretrack.feature.trackerlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.data.repository.Tracker
import com.stambulo.caretrack.data.repository.TrackerRepository
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

@Suppress("TooManyFunctions")
class DevicesViewModel(
    private val repository: TrackerRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val pollingIntervalMs: Long = POLLING_INTERVAL_MS,
) : ViewModel() {
    private val _uiState = MutableStateFlow<DevicesUiState>(DevicesUiState.Loading())
    val uiState: StateFlow<DevicesUiState> = _uiState.asStateFlow()

    private var listGeneration = 0L
    private val _deleting = MutableStateFlow<Set<String>>(emptySet())
    val deleting = _deleting.asStateFlow()
    private val _deleteError = MutableStateFlow<String?>(null)
    val deleteError = _deleteError.asStateFlow()
    private val _deletedDevice = MutableStateFlow<String?>(null)
    val deletedDevice = _deletedDevice.asStateFlow()

    fun clearDeletedDevice() {
        _deletedDevice.value = null
    }

    fun clearDeleteError() {
        _deleteError.value = null
    }

    fun deleteTracker(deviceId: String) {
        if (_uiState.value.findDevice(deviceId)?.connectionState == null ||
            _uiState.value.findDevice(deviceId)?.connectionState == TrackerConnectionUiState.Online
        ) {
            return
        }
        if (deviceId in _deleting.value) return
        _deleteError.value = null
        _deleting.value = _deleting.value + deviceId
        viewModelScope.launch {
            try {
                repository.deleteTracker(deviceId).fold(
                    onSuccess = {
                        listGeneration++
                        visibleDevices.remove(deviceId)
                        publishContent(isBackendAvailable = true)
                        _deletedDevice.value = deviceId
                        viewModelScope.launch { performSync(isManualRefresh = true) }
                    },
                    onFailure = { _deleteError.value = deviceId },
                )
            } finally {
                _deleting.value = _deleting.value - deviceId
            }
        }
    }

    private var pollingJob: Job? = null
    private val requestMutex = Mutex()
    private val visibleDevices = linkedMapOf<String, TrackerListItemUiModel>()
    private var hasLoadedSession = false
    private var refreshJob: Job? = null
    private var observedDeviceId: String? = null
    private var isForeground = true
    private val _locationState = MutableStateFlow(DeviceLocationState())
    val locationState = _locationState.asStateFlow()
    private var locationJob: Job? = null
    private val _historyState = MutableStateFlow(DeviceHistoryState())
    val historyState = _historyState.asStateFlow()

    fun loadHistory(
        deviceId: String,
        loadMore: Boolean = false,
    ) {
        val current = _historyState.value
        if (current.isLoading) return
        if (loadMore && (current.deviceId != deviceId || current.nextCursor == null)) return
        val cursor = if (loadMore && current.deviceId == deviceId) current.nextCursor else null
        if (!loadMore || current.deviceId != deviceId) {
            _historyState.value = DeviceHistoryState(deviceId = deviceId, isLoading = true)
        } else {
            _historyState.value = current.copy(isLoading = true, hasError = false)
        }
        viewModelScope.launch {
            repository.getLocationHistory(deviceId, cursor).fold(
                onSuccess = { page ->
                    val previous =
                        _historyState.value
                            .takeIf { it.deviceId == deviceId }
                            ?.locations
                            .orEmpty()
                    _historyState.value =
                        DeviceHistoryState(
                            deviceId = deviceId,
                            locations =
                                (previous + page.locations).distinctBy {
                                    it.id ?: "${it.timestamp}:${it.latitude}:${it.longitude}"
                                },
                            nextCursor = page.nextCursor,
                        )
                },
                onFailure = { _historyState.value = _historyState.value.copy(isLoading = false, hasError = true) },
            )
        }
    }

    fun renameTracker(
        deviceId: String,
        name: String,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.renameTracker(deviceId, name.trim())
            result.onSuccess { refresh() }
            onComplete(result.isSuccess)
        }
    }

    fun observeDevice(deviceId: String?) {
        if (deviceId != _locationState.value.deviceId) _locationState.value = DeviceLocationState(deviceId = deviceId)
        observedDeviceId = deviceId
        locationJob?.cancel()
        if (deviceId == null || !isForeground) return
        startLocationPolling(deviceId)
    }

    fun retryLocation() {
        val deviceId = observedDeviceId ?: return
        if (isForeground) startLocationPolling(deviceId)
    }

    private fun startLocationPolling(deviceId: String) {
        locationJob?.cancel()
        locationJob =
            viewModelScope.launch {
                while (isActive) {
                    _locationState.value = _locationState.value.copy(isLoading = true)
                    val result = repository.getLatestLocation(deviceId)
                    _locationState.value =
                        result.fold(
                            onSuccess = {
                                DeviceLocationState(deviceId, it, isLoading = false, evaluatedAtMillis = clock.millis())
                            },
                            onFailure = {
                                _locationState.value.copy(
                                    isLoading = false,
                                    hasError = true,
                                    evaluatedAtMillis = clock.millis(),
                                )
                            },
                        )
                    delay(pollingIntervalMs)
                }
            }
    }

    init {
        onStart()
    }

    fun onStart() {
        isForeground = true
        observeDevice(observedDeviceId)
        startPolling()
    }

    fun onStop() {
        isForeground = false
        locationJob?.cancel()
        locationJob = null
        stopPolling()
    }

    fun retry() {
        if (!hasLoadedSession) _uiState.value = DevicesUiState.Loading()
        viewModelScope.launch { performSync(isManualRefresh = false) }
    }

    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch { performSync(isManualRefresh = true) }
    }

    private fun startPolling() {
        if (pollingJob?.isActive == true) return
        pollingJob?.cancel()
        pollingJob =
            viewModelScope.launch {
                while (isActive) {
                    if (refreshJob?.isActive != true) performSync(isManualRefresh = false)
                    delay(pollingIntervalMs)
                }
            }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private suspend fun performSync(isManualRefresh: Boolean) {
        var locked = false
        try {
            if (isManualRefresh) {
                setRefreshing(true)
                requestMutex.lock()
                locked = true
            } else {
                locked = requestMutex.tryLock()
                if (!locked) return
            }
            // The list endpoint checks the data path itself; /health alone cannot validate it.
            val generation = listGeneration
            repository.getTrackers().fold(
                onSuccess = { trackers ->
                    if (generation != listGeneration) return@fold
                    visibleDevices.clear()
                    trackers
                        .map(::toUiModel)
                        .sortedWith(trackerDisplayComparator)
                        .forEach { visibleDevices[it.deviceId] = it }
                    hasLoadedSession = true
                    publishContent(isBackendAvailable = true)
                },
                onFailure = { if (generation == listGeneration) publishBackendError() },
            )
        } finally {
            if (isManualRefresh) setRefreshing(false)
            if (locked) requestMutex.unlock()
        }
    }

    private fun setRefreshing(isRefreshing: Boolean) {
        _uiState.value =
            when (val current = _uiState.value) {
                is DevicesUiState.Content -> current.copy(isRefreshing = isRefreshing)
                is DevicesUiState.Empty -> current.copy(isRefreshing = isRefreshing)
                is DevicesUiState.Error -> current.copy(isRefreshing = isRefreshing)
                is DevicesUiState.Loading -> current.copy(isRefreshing = isRefreshing)
            }
    }

    private fun publishContent(isBackendAvailable: Boolean) {
        val isRefreshing = _uiState.value.isRefreshing
        _uiState.value =
            if (visibleDevices.isEmpty()) {
                DevicesUiState.Empty(isBackendAvailable = isBackendAvailable, isRefreshing = isRefreshing)
            } else {
                DevicesUiState.Content(
                    devices = visibleDevices.values.toList(),
                    isBackendAvailable = isBackendAvailable,
                    isRefreshing = isRefreshing,
                )
            }
    }

    private fun publishBackendError() {
        _uiState.value =
            when (val current = _uiState.value) {
                is DevicesUiState.Content -> current.copy(isBackendAvailable = false)
                is DevicesUiState.Empty -> current.copy(isBackendAvailable = false)
                else -> DevicesUiState.Error(isBackendAvailable = false, isRefreshing = current.isRefreshing)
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
            connectionState = if (tracker.online) TrackerConnectionUiState.Online else TrackerConnectionUiState.Offline,
            connectionLabel = if (tracker.online) "Онлайн" else "Офлайн",
            lastSeenLabel = tracker.lastSeenAt?.let(::formatLastSeen) ?: "Нет данных",
            batteryLabel = tracker.batteryLevel?.let { "$it%" } ?: "Нет данных",
            illustration = tracker.deviceId.toIllustration(),
            lastLocationAt = tracker.lastLocationAt,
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

data class DeviceHistoryState(
    val deviceId: String? = null,
    val locations: List<DeviceLocation> = emptyList(),
    val nextCursor: String? = null,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
)

private val lastSeenFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("ru"))
private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
private const val POLLING_INTERVAL_MS = 12_000L

private fun String.toIllustration(): DeviceIllustration =
    DeviceIllustration.entries[(hashCode() and Int.MAX_VALUE) % DeviceIllustration.entries.size]
