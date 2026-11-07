package com.stambulo.caretrack.data.repository

import com.stambulo.caretrack.data.network.TrackerApi
import com.stambulo.caretrack.data.network.TrackerDto
import kotlinx.coroutines.CancellationException

data class Tracker(
    val deviceId: String,
    val name: String?,
    val trackingMode: String?,
    val connectionStatus: String?,
    val lastSeenAt: Long?,
    val batteryLevel: Int?,
    val appVersion: String? = null,
    val lastLocationAt: Long? = null,
)

interface TrackerRepository {
    suspend fun deleteTracker(deviceId: String): Result<Unit> = Result.failure(UnsupportedOperationException())

    suspend fun getTrackers(): Result<List<Tracker>>

    suspend fun getLatestLocation(deviceId: String): Result<DeviceLocation?>

    suspend fun checkHealth(): Result<Unit>

    suspend fun markObserved(deviceId: String): Result<Unit>

    suspend fun sendTrackingMode(
        deviceId: String,
        mode: TrackingMode,
    ): Result<Unit>
}

class DefaultTrackerRepository(
    private val api: TrackerApi,
) : TrackerRepository {
    @Suppress("TooGenericExceptionCaught")
    override suspend fun deleteTracker(deviceId: String): Result<Unit> =
        try {
            api.deleteTracker(deviceId)
            Result.success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun getLatestLocation(deviceId: String): Result<DeviceLocation?> =
        try {
            Result.success(api.getLocations(deviceId).latestLocationFor(deviceId))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun markObserved(deviceId: String): Result<Unit> =
        try {
            api.markObserved(deviceId)
            Result.success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun sendTrackingMode(
        deviceId: String,
        mode: TrackingMode,
    ): Result<Unit> =
        try {
            api.sendTrackingMode(deviceId, mode)
            Result.success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }

    override suspend fun getTrackers(): Result<List<Tracker>> =
        runCatching {
            api.getTrackers().mapNotNull(TrackerDto::toTrackerOrNull)
        }

    override suspend fun checkHealth(): Result<Unit> =
        runCatching {
            api.checkHealth()
        }
}

private fun TrackerDto.toTrackerOrNull(): Tracker? {
    val id = deviceId?.takeIf(String::isNotBlank) ?: return null
    return Tracker(
        deviceId = id,
        name = name,
        trackingMode = trackingMode,
        connectionStatus = connectionStatus,
        lastSeenAt = lastSeenAt,
        batteryLevel = batteryLevel,
        appVersion = appVersion,
        lastLocationAt = lastLocationAt,
    )
}
