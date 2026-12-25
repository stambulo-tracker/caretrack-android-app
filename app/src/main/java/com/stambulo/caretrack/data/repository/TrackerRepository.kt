package com.stambulo.caretrack.data.repository

import com.stambulo.caretrack.data.network.TrackerApi
import com.stambulo.caretrack.data.network.TrackerDto
import kotlinx.coroutines.CancellationException

data class Tracker(
    val deviceId: String,
    val name: String?,
    val online: Boolean,
    val lastSeenAt: Long?,
    val batteryLevel: Int?,
    val lastLocationAt: Long? = null,
)

data class LocationHistoryPage(
    val locations: List<DeviceLocation>,
    val nextCursor: String?,
)

interface TrackerRepository {
    suspend fun deleteTracker(deviceId: String): Result<Unit> = Result.failure(UnsupportedOperationException())

    suspend fun renameTracker(
        deviceId: String,
        name: String,
    ): Result<Unit> = Result.failure(UnsupportedOperationException())

    suspend fun getTrackers(): Result<List<Tracker>>

    suspend fun getLatestLocation(deviceId: String): Result<DeviceLocation?>

    suspend fun getLocationHistory(
        deviceId: String,
        cursor: String?,
    ): Result<LocationHistoryPage> = getLatestLocation(deviceId).map { LocationHistoryPage(listOfNotNull(it), null) }

    suspend fun checkHealth(): Result<Unit>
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
    override suspend fun renameTracker(
        deviceId: String,
        name: String,
    ): Result<Unit> =
        try {
            api.renameTracker(deviceId, name)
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
    override suspend fun getLocationHistory(
        deviceId: String,
        cursor: String?,
    ): Result<LocationHistoryPage> =
        try {
            val page = api.getLocationHistory(deviceId, cursor, HISTORY_PAGE_SIZE)
            Result.success(
                LocationHistoryPage(
                    page.locations.mapNotNull { listOf(it).latestLocationFor(deviceId) },
                    page.nextCursor,
                ),
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun getTrackers(): Result<List<Tracker>> =
        try {
            Result.success(
                api.getTrackers().mapNotNull(TrackerDto::toTrackerOrNull),
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun checkHealth(): Result<Unit> =
        try {
            api.checkHealth()
            Result.success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
}

private fun TrackerDto.toTrackerOrNull(): Tracker? {
    val id = deviceId?.takeIf(String::isNotBlank) ?: return null
    return Tracker(
        deviceId = id,
        name = name,
        online = online == true,
        lastSeenAt = lastSeenAt,
        batteryLevel = batteryLevel,
        lastLocationAt = lastLocationAt,
    )
}

private const val HISTORY_PAGE_SIZE = 100
