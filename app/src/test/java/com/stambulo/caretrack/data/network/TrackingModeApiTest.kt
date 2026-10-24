package com.stambulo.caretrack.data.network

import com.stambulo.caretrack.data.network.LocationDto
import com.stambulo.caretrack.data.repository.DefaultTrackerRepository
import com.stambulo.caretrack.data.repository.TrackingMode
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingModeApiTest {
    @Test
    fun `observation posts to selected device`() =
        runTest {
            val engine =
                MockEngine { request ->
                    assertEquals(HttpMethod.Post, request.method)
                    assertEquals("/trackers/phone%20one/observed", request.url.encodedPath)
                    respond("{}", HttpStatusCode.OK)
                }
            val client = HttpClient(engine) { defaultRequest { url("https://example.com/") } }
            try {
                KtorTrackerApi(client).markObserved("phone one")
            } finally {
                client.close()
            }
        }

    @Test
    fun `posts all command types to the selected device`() =
        runTest {
            val paths = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    assertEquals(HttpMethod.Post, request.method)
                    paths += request.url.encodedPath
                    respond("{}", HttpStatusCode.Created)
                }
            val client = HttpClient(engine) { defaultRequest { url("https://example.com/") } }
            try {
                val api = KtorTrackerApi(client)
                TrackingMode.entries.forEach { api.sendTrackingMode("phone one", it) }
                assertEquals(
                    listOf("STOP", "COARSE", "MEDIUM", "PRECISE").map { "/trackers/phone%20one/command/$it" },
                    paths,
                )
            } finally {
                client.close()
            }
        }

    @Test
    fun `http failure is returned without claiming command delivery`() =
        runTest {
            val client =
                HttpClient(MockEngine { respond("error", HttpStatusCode.InternalServerError) }) {
                    expectSuccess = true
                    defaultRequest { url("https://example.com/") }
                }
            try {
                val repository = DefaultTrackerRepository(KtorTrackerApi(client))
                assertTrue(repository.sendTrackingMode("phone", TrackingMode.IDLE).isFailure)
            } finally {
                client.close()
            }
        }

    @Test(expected = CancellationException::class)
    fun `repository propagates cancellation`() =
        runTest {
            val api =
                object : TrackerApi {
                    override suspend fun getLocations(deviceId: String): List<LocationDto> = emptyList()

                    override suspend fun markObserved(deviceId: String) = Unit

                    override suspend fun getTrackers(): List<TrackerDto> = emptyList()

                    override suspend fun checkHealth() = Unit

                    override suspend fun sendTrackingMode(
                        deviceId: String,
                        mode: TrackingMode,
                    ): Unit = throw CancellationException()
                }
            DefaultTrackerRepository(api).sendTrackingMode("phone", TrackingMode.IDLE)
            Unit
        }
}
