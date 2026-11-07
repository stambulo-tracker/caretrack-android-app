package com.stambulo.caretrack.feature.trackerlist

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stambulo.caretrack.BuildConfig
import com.stambulo.caretrack.data.repository.Tracker
import com.stambulo.caretrack.data.repository.TrackerRepository
import com.stambulo.caretrack.data.repository.TrackingMode
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationState
import io.ktor.client.plugins.ResponseException
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull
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
    private val _modeCommands = MutableStateFlow<Map<String, ModeCommandState>>(emptyMap())
    val modeCommands = _modeCommands.asStateFlow()
    private var observedDeviceId: String? = null
    private var observationJob: Job? = null
    private var isForeground = true
    private val _locationState = MutableStateFlow(DeviceLocationState())
    val locationState = _locationState.asStateFlow()
    private var locationJob: Job? = null

    fun observeDevice(deviceId: String?) {
        if (deviceId != _locationState.value.deviceId) _locationState.value = DeviceLocationState(deviceId = deviceId)
        observedDeviceId = deviceId
        locationJob?.cancel()
        observationJob?.cancel()
        observationJob = null
        if (deviceId == null || !isForeground) return
        startLocationPolling(deviceId)
        observationJob =
            viewModelScope.launch {
                while (isActive) {
                    repository.markObserved(deviceId)
                    delay(OBSERVATION_INTERVAL_MS)
                }
            }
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

    @Suppress("TooGenericExceptionCaught")
    fun changeTrackingMode(
        deviceId: String,
        mode: TrackingMode,
    ) {
        val device = _uiState.value.findDevice(deviceId)
        if (!_uiState.value.isBackendAvailable || device?.isDetailsAvailable != true) return
        if (device.trackingModeLabel == mode.name || _modeCommands.value[deviceId]?.isBusy == true) return
        _modeCommands.value = _modeCommands.value + (
            deviceId to ModeCommandState(mode, ModeCommandPhase.Sending, previousMode = device.trackingModeLabel)
        )
        viewModelScope.launch {
            try {
                val confirmed =
                    withTimeoutOrNull(COMMAND_TIMEOUT_MS) {
                        // Renew observation before enabling tracking to avoid Safety STOP using an old lease.
                        repository
                            .markObserved(deviceId)
                            .onFailure { logModeRequestFailure("observed", it) }
                            .getOrThrow()
                        repository
                            .sendTrackingMode(deviceId, mode)
                            .onFailure { logModeRequestFailure("command/${mode.command}", it) }
                            .getOrThrow()
                        setModeCommand(deviceId, mode, ModeCommandPhase.Waiting)
                        var matched = false
                        while (!matched) {
                            delay(COMMAND_POLL_MS)
                            matched = repository.getTrackers().getOrNull()?.any {
                                it.deviceId == deviceId && it.trackingMode == mode.name
                            } == true
                        }
                        true
                    } == true
                if (confirmed) {
                    performSync(isManualRefresh = false)
                    setModeCommand(deviceId, mode, ModeCommandPhase.Confirmed)
                } else {
                    setModeCommand(deviceId, mode, ModeCommandPhase.TimedOut)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                setModeCommand(deviceId, mode, ModeCommandPhase.Failed)
            }
        }
    }

    private fun setModeCommand(
        deviceId: String,
        mode: TrackingMode,
        phase: ModeCommandPhase,
    ) {
        val command = _modeCommands.value[deviceId] ?: ModeCommandState(mode, phase)
        _modeCommands.value = _modeCommands.value + (deviceId to command.copy(phase = phase))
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
        observationJob?.cancel()
        observationJob = null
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
                    val cutoff = clock.instant().minus(DEVICE_RETENTION).toEpochMilli()
                    visibleDevices.clear()
                    trackers
                        .filter { tracker ->
                            // Server heartbeat time may be ahead of the Observer clock.
                            tracker.lastSeenAt?.let { it > 0 && it >= cutoff } == true
                        }.map(::toUiModel)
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
            connectionState = tracker.connectionStatus.toConnectionState(),
            connectionLabel = tracker.connectionStatus.toConnectionLabel(),
            lastSeenLabel = tracker.lastSeenAt?.let(::formatLastSeen) ?: "Нет данных",
            batteryLabel = tracker.batteryLevel?.let { "$it%" } ?: "Нет данных",
            trackingModeLabel = tracker.trackingMode?.takeIf(String::isNotBlank) ?: "Нет данных",
            illustration = tracker.deviceId.toIllustration(),
            appVersion = tracker.appVersion?.takeIf(String::isNotBlank),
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

private val lastSeenFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("ru"))
private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
private val DEVICE_RETENTION = Duration.ofDays(30)
private const val POLLING_INTERVAL_MS = 12_000L
private const val COMMAND_POLL_MS = 3_000L
private const val COMMAND_TIMEOUT_MS = 90_000L
private const val OBSERVATION_INTERVAL_MS = 30_000L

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

private suspend fun logModeRequestFailure(
    stage: String,
    error: Throwable,
) {
    if (BuildConfig.DEBUG) {
        val response = (error as? ResponseException)?.response
        val status = response?.status?.value
        val detail = status?.let { "HTTP $it" } ?: error.javaClass.simpleName
        val reason =
            if (status == 500) {
                try {
                    val body = response.bodyAsText()
                    MODE_SERVER_ERROR
                        .findAll(body)
                        .map { it.value }
                        .distinct()
                        .joinToString()
                        .ifEmpty { "unclassified server error" }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    "response body unavailable"
                }
            } else {
                null
            }
        Log.w("CareTrackMode", "POST $stage failed ($detail) ${reason.orEmpty()}")
    }
}

private val MODE_SERVER_ERROR =
    Regex(
        "duplicate key|violates foreign key|violates not-null|permission denied|does not exist|out of range|" +
            "PSQLException|ExposedSQLException|SQLTransientConnectionException|IllegalStateException|" +
            """(?:column|relation|function|operator|type) [a-zA-Z0-9_."() ,=<>]+ does not exist""",
        RegexOption.IGNORE_CASE,
    )
