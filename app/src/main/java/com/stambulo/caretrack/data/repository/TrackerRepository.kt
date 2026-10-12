package com.stambulo.caretrack.data.repository

import com.stambulo.caretrack.data.network.TrackerApi
import com.stambulo.caretrack.data.network.TrackerDto

data class Tracker(
    val deviceId: String,
    val name: String?,
    val trackingMode: String?,
    val connectionStatus: String?,
    val lastSeenAt: Long?,
    val batteryLevel: Int?,
)

interface TrackerRepository {
    suspend fun getTrackers(): Result<List<Tracker>>

    suspend fun checkHealth(): Result<Unit>
}

class DefaultTrackerRepository(
    private val api: TrackerApi,
) : TrackerRepository {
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
    )
}
