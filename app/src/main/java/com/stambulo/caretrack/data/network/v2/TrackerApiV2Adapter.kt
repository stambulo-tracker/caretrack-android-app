package com.stambulo.caretrack.data.network.v2

import com.stambulo.caretrack.data.network.LocationDto
import com.stambulo.caretrack.data.network.LocationHistoryPageDto
import com.stambulo.caretrack.data.network.TrackerApi
import com.stambulo.caretrack.data.network.TrackerDto
import java.time.Instant
import java.time.format.DateTimeParseException

/** Bridges the v2 wire models into the existing repository contract. */
class TrackerApiV2Adapter(
    private val api: TrackerApiV2,
) : TrackerApi {
    override suspend fun getTrackers(): List<TrackerDto> =
        api.getTrackers().map { device ->
            TrackerDto(
                deviceId = device.deviceId,
                name = device.name,
                online = device.online,
                lastSeenAt = device.lastSeenAt.toEpochMillis(),
                lastLocationAt = device.lastLocationAt.toEpochMillis(),
                batteryLevel = device.batteryLevel,
            )
        }

    override suspend fun getLocations(deviceId: String): List<LocationDto> =
        getLocationHistory(deviceId, cursor = null, limit = LATEST_LOCATION_LIMIT).locations

    override suspend fun getLocationHistory(
        deviceId: String,
        cursor: String?,
        limit: Int,
    ): LocationHistoryPageDto {
        val page = api.getLocations(deviceId = deviceId, limit = limit, cursor = cursor)
        return LocationHistoryPageDto(
            locations =
                page.locations
                    .map { location ->
                        LocationDto(
                            deviceId = deviceId,
                            latitude = location.latitude,
                            longitude = location.longitude,
                            accuracy = location.accuracy,
                            timestamp = location.measuredAt.toEpochMillis(),
                            id = location.id,
                        )
                    },
            nextCursor = page.nextCursor,
        )
    }

    override suspend fun checkHealth() {
        val health = api.health()
        if (health.status != HEALTH_UP) {
            throw TrackerApiV2Exception.InvalidResponse("Tracker Server health status is not UP")
        }
    }

    override suspend fun deleteTracker(deviceId: String) = api.deleteTracker(deviceId)

    override suspend fun renameTracker(
        deviceId: String,
        name: String,
    ) = api.renameTracker(deviceId, name)
}

private const val LATEST_LOCATION_LIMIT = 1
private const val HEALTH_UP = "UP"

private fun String.toEpochMillis(): Long =
    try {
        Instant.parse(this).toEpochMilli()
    } catch (_: DateTimeParseException) {
        throw TrackerApiV2Exception.InvalidResponse("Tracker Server returned an invalid timestamp")
    }
