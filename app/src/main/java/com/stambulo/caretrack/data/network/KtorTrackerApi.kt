package com.stambulo.caretrack.data.network

import com.stambulo.caretrack.data.repository.TrackingMode
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.url
import io.ktor.http.HttpStatusCode
import io.ktor.http.appendPathSegments
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

interface TrackerApi {
    suspend fun deleteTracker(deviceId: String): Unit = throw UnsupportedOperationException()

    suspend fun getTrackers(): List<TrackerDto>

    suspend fun getLocations(deviceId: String): List<LocationDto>

    suspend fun checkHealth()

    suspend fun markObserved(deviceId: String)

    suspend fun sendTrackingMode(
        deviceId: String,
        mode: TrackingMode,
    )
}

class KtorTrackerApi(
    private val client: HttpClient,
) : TrackerApi {
    override suspend fun deleteTracker(deviceId: String) {
        val response = client.delete { url { appendPathSegments("trackers", deviceId, encodeSlash = true) } }
        check(response.status == HttpStatusCode.NoContent) { "Unexpected HTTP status: ${response.status}" }
    }

    override suspend fun getLocations(deviceId: String): List<LocationDto> =
        client.get { url { appendPathSegments("locations", deviceId) } }.body()

    override suspend fun markObserved(deviceId: String) {
        client.post { url { appendPathSegments("trackers", deviceId, "observed") } }
    }

    override suspend fun sendTrackingMode(
        deviceId: String,
        mode: TrackingMode,
    ) {
        client.post {
            url { appendPathSegments("trackers", deviceId, "command", mode.command) }
        }
    }

    override suspend fun getTrackers(): List<TrackerDto> = client.get("trackers").body()

    override suspend fun checkHealth() {
        client.get("health")
    }
}

fun createCareTrackHttpClient(): HttpClient =
    HttpClient(OkHttp) {
        expectSuccess = true

        defaultRequest {
            url("https://api.stambulo.com/")
        }

        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                },
            )
        }
    }
