package com.stambulo.caretrack.data.network

import com.stambulo.caretrack.data.network.v2.KtorTrackerApiV2
import com.stambulo.caretrack.data.network.v2.TrackerApiV2Adapter
import com.stambulo.caretrack.data.network.v2.createTrackerApiV2HttpClient
import io.ktor.client.HttpClient

interface TrackerApi {
    suspend fun deleteTracker(deviceId: String): Unit = error("Delete is not implemented")

    suspend fun renameTracker(
        deviceId: String,
        name: String,
    ): Unit = error("Rename is not implemented")

    suspend fun getTrackers(): List<TrackerDto>

    suspend fun getLocations(deviceId: String): List<LocationDto>

    suspend fun getLocationHistory(
        deviceId: String,
        cursor: String?,
        limit: Int,
    ): LocationHistoryPageDto = LocationHistoryPageDto(getLocations(deviceId), null)

    suspend fun checkHealth()
}

class KtorTrackerApi(
    private val client: HttpClient,
) : TrackerApi {
    private val delegate = TrackerApiV2Adapter(KtorTrackerApiV2(client))

    override suspend fun deleteTracker(deviceId: String) = delegate.deleteTracker(deviceId)

    override suspend fun renameTracker(
        deviceId: String,
        name: String,
    ) = delegate.renameTracker(deviceId, name)

    override suspend fun getTrackers(): List<TrackerDto> = delegate.getTrackers()

    override suspend fun getLocations(deviceId: String): List<LocationDto> = delegate.getLocations(deviceId)

    override suspend fun getLocationHistory(
        deviceId: String,
        cursor: String?,
        limit: Int,
    ): LocationHistoryPageDto = delegate.getLocationHistory(deviceId, cursor, limit)

    override suspend fun checkHealth() = delegate.checkHealth()
}

fun createCareTrackHttpClient(): HttpClient = createTrackerApiV2HttpClient()
