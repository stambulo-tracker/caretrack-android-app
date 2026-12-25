package com.stambulo.caretrack.data.network.v2

import com.stambulo.caretrack.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.appendPathSegments
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

interface TrackerApiV2 {
    suspend fun health(): TrackerV2HealthDto

    suspend fun getTrackers(): List<TrackerV2DeviceDto>

    suspend fun getLocations(
        deviceId: String,
        limit: Int = 100,
        cursor: String? = null,
    ): TrackerV2HistoryPageDto

    suspend fun renameTracker(
        deviceId: String,
        name: String,
    )

    suspend fun deleteTracker(deviceId: String)
}

class KtorTrackerApiV2(
    private val client: HttpClient,
) : TrackerApiV2 {
    override suspend fun health(): TrackerV2HealthDto =
        request {
            val response = client.get { url { appendPathSegments("health") } }
            response.requireStatus(HttpStatusCode.OK)
            response.body()
        }

    override suspend fun getTrackers(): List<TrackerV2DeviceDto> =
        request {
            val response = client.get { url { appendPathSegments("api", "v2", "trackers") } }
            response.requireStatus(HttpStatusCode.OK)
            response.body()
        }

    override suspend fun getLocations(
        deviceId: String,
        limit: Int,
        cursor: String?,
    ): TrackerV2HistoryPageDto =
        request {
            val response =
                client.get {
                    url { appendPathSegments("api", "v2", "trackers", deviceId, "locations", encodeSlash = true) }
                    parameter("limit", limit)
                    cursor?.let { parameter("cursor", it) }
                }
            response.requireStatus(HttpStatusCode.OK)
            response.body()
        }

    override suspend fun renameTracker(
        deviceId: String,
        name: String,
    ): Unit =
        request {
            val response =
                client.patch {
                    url { appendPathSegments("api", "v2", "trackers", deviceId, encodeSlash = true) }
                    contentType(ContentType.Application.Json)
                    setBody(TrackerV2RenameDto(name))
                }
            response.requireStatus(HttpStatusCode.OK)
        }

    override suspend fun deleteTracker(deviceId: String): Unit =
        request {
            val response =
                client.delete {
                    url { appendPathSegments("api", "v2", "trackers", deviceId, encodeSlash = true) }
                }
            response.requireStatus(HttpStatusCode.NoContent)
        }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun <T> request(block: suspend () -> T): T =
        try {
            block()
        } catch (error: Exception) {
            val classified = classifyTrackerApiV2Exception(error)
            if (classified is CancellationException) throw classified
            throw classified
        }
}

private fun io.ktor.client.statement.HttpResponse.requireStatus(expected: HttpStatusCode) {
    if (status != expected) {
        if (status.value !in MIN_SUCCESS_HTTP_STATUS..MAX_SUCCESS_HTTP_STATUS) {
            throw TrackerApiV2Exception.Http(status.value)
        }
        throw TrackerApiV2Exception.InvalidResponse("Tracker Server returned unexpected HTTP status ${status.value}")
    }
}

private const val MIN_SUCCESS_HTTP_STATUS = 200
private const val MAX_SUCCESS_HTTP_STATUS = 299

fun createTrackerApiV2HttpClient(baseUrl: String = BuildConfig.TRACKER_API_V2_BASE_URL): HttpClient =
    HttpClient(OkHttp) {
        expectSuccess = false
        defaultRequest { url(baseUrl) }
        install(HttpTimeout) {
            requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
            connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS
            socketTimeoutMillis = SOCKET_TIMEOUT_MILLIS
        }
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

private const val CONNECT_TIMEOUT_MILLIS = 10_000L
private const val REQUEST_TIMEOUT_MILLIS = 30_000L
private const val SOCKET_TIMEOUT_MILLIS = 30_000L
