package com.stambulo.caretrack.data.network.v2

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class TrackerApiV2Test {
    @Test
    fun `health and tracker list use v2 routes and GET`() =
        runTest {
            var calls = 0
            val client =
                testClient { request ->
                    calls++
                    assertEquals(HttpMethod.Get, request.method)
                    when (request.url.encodedPath) {
                        "/health" -> respond(jsonBody("""{"status":"UP"}"""), HttpStatusCode.OK, jsonHeaders)
                        "/api/v2/trackers" -> respond(jsonBody("[]"), HttpStatusCode.OK, jsonHeaders)
                        else -> error("Unexpected route ${request.url.encodedPath}")
                    }
                }
            try {
                val api = KtorTrackerApiV2(client)
                assertEquals("UP", api.health().status)
                assertEquals(emptyList<TrackerV2DeviceDto>(), api.getTrackers())
                assertEquals(2, calls)
            } finally {
                client.close()
            }
        }

    @Test
    fun `tracker list decodes ISO timestamps and nullable battery`() =
        runTest {
            val client =
                testClient { _ ->
                    respond(
                        jsonBody(
                            """
                            [{
                              "deviceId":"d-1",
                              "name":"Phone",
                              "batteryLevel":null,
                              "lastSeenAt":"2026-12-25T12:34:56.123456Z",
                              "online":true,
                              "lastLocationAt":"2026-12-25T12:34:55.000001Z"
                            }]
                            """.trimIndent(),
                        ),
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                }
            try {
                val tracker = KtorTrackerApiV2(client).getTrackers().single()
                assertEquals("d-1", tracker.deviceId)
                assertNull(tracker.batteryLevel)
                assertEquals("2026-12-25T12:34:56.123456Z", tracker.lastSeenAt)
                assertEquals("2026-12-25T12:34:55.000001Z", tracker.lastLocationAt)
            } finally {
                client.close()
            }
        }

    @Test
    fun `history encodes device path and cursor without changing its value`() =
        runTest {
            val cursor = "2026-12-25T12:00:00.123456Z|f8a0b673-6f0c-4e5f-aee5-8a86b7784590"
            val client =
                testClient { request ->
                    assertEquals(HttpMethod.Get, request.method)
                    assertEquals("/api/v2/trackers/a%2Fb%20c/locations", request.url.encodedPath)
                    assertEquals("100", request.url.parameters["limit"])
                    assertEquals(cursor, request.url.parameters["cursor"])
                    assertTrue(request.url.encodedQuery.contains("%7C"))
                    respond(
                        jsonBody(
                            """
                            {
                              "locations":[{
                                "id":"f8a0b673-6f0c-4e5f-aee5-8a86b7784590",
                                "latitude":47.0,
                                "longitude":28.0,
                                "accuracy":null,
                                "measuredAt":"2026-12-25T12:00:00.123456Z"
                              }],
                              "nextCursor":"next|opaque"
                            }
                            """.trimIndent(),
                        ),
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                }
            try {
                val page = KtorTrackerApiV2(client).getLocations("a/b c", cursor = cursor)
                assertNull(page.locations.single().accuracy)
                assertEquals("2026-12-25T12:00:00.123456Z", page.locations.single().measuredAt)
                assertEquals("next|opaque", page.nextCursor)
            } finally {
                client.close()
            }
        }

    @Test
    fun `history accepts empty list and missing next cursor`() =
        runTest {
            val client = testClient { _ -> respond(jsonBody("""{"locations":[]}"""), HttpStatusCode.OK, jsonHeaders) }
            try {
                val page = KtorTrackerApiV2(client).getLocations("empty")
                assertTrue(page.locations.isEmpty())
                assertNull(page.nextCursor)
            } finally {
                client.close()
            }
        }

    @Test
    fun `rename uses PATCH encoded path and JSON body`() =
        runTest {
            val client =
                testClient { request ->
                    assertEquals(HttpMethod.Patch, request.method)
                    assertEquals("/api/v2/trackers/device%2Fone", request.url.encodedPath)
                    assertEquals("{\"name\":\"Home\"}", requestBodyText(request))
                    respond(jsonBody("""{"status":"updated"}"""), HttpStatusCode.OK, jsonHeaders)
                }
            try {
                KtorTrackerApiV2(client).renameTracker("device/one", "Home")
            } finally {
                client.close()
            }
        }

    @Test
    fun `delete uses DELETE and accepts empty 204`() =
        runTest {
            val client =
                testClient { request ->
                    assertEquals(HttpMethod.Delete, request.method)
                    assertEquals("/api/v2/trackers/device%2Fone", request.url.encodedPath)
                    respond("", HttpStatusCode.NoContent)
                }
            try {
                KtorTrackerApiV2(client).deleteTracker("device/one")
            } finally {
                client.close()
            }
        }

    @Test
    fun `HTTP error statuses are classified without reading error bodies`() =
        runTest {
            val statuses =
                listOf(
                    HttpStatusCode.BadRequest,
                    HttpStatusCode.NotFound,
                    HttpStatusCode.InternalServerError,
                    HttpStatusCode.ServiceUnavailable,
                )
            statuses.forEach { expected ->
                val client = testClient { _ -> respond("sensitive synthetic body", expected) }
                try {
                    val error = expectFailure<TrackerApiV2Exception.Http> { KtorTrackerApiV2(client).getTrackers() }
                    assertEquals(expected.value, error.statusCode)
                } finally {
                    client.close()
                }
            }
        }

    @Test
    fun `network failure is classified`() =
        runTest {
            val client = testClient { throw IOException("synthetic failure") }
            try {
                val error = expectFailure<TrackerApiV2Exception.Network> { KtorTrackerApiV2(client).getTrackers() }
                assertTrue(error.cause is IOException)
            } finally {
                client.close()
            }
        }

    @Test
    fun `socket timeout is classified as timeout`() =
        runTest {
            val client = testClient { throw SocketTimeoutException("synthetic timeout") }
            try {
                expectFailure<TrackerApiV2Exception.Timeout> { KtorTrackerApiV2(client).getTrackers() }
            } finally {
                client.close()
            }
        }

    @Test
    fun `invalid JSON is classified as deserialization failure`() =
        runTest {
            val client = testClient { _ -> respond(jsonBody("{not json"), HttpStatusCode.OK, jsonHeaders) }
            try {
                expectFailure<TrackerApiV2Exception.Deserialization> { KtorTrackerApiV2(client).getTrackers() }
            } finally {
                client.close()
            }
        }

    @Test
    fun `malformed required response field is classified as deserialization failure`() =
        runTest {
            val client =
                testClient { _ ->
                    respond(jsonBody("""[{"deviceId":"missing-fields"}]"""), HttpStatusCode.OK, jsonHeaders)
                }
            try {
                expectFailure<TrackerApiV2Exception.Deserialization> { KtorTrackerApiV2(client).getTrackers() }
            } finally {
                client.close()
            }
        }

    @Test
    fun `unexpected successful status is classified as invalid response`() =
        runTest {
            val client = testClient { _ -> respond(jsonBody("[]"), HttpStatusCode.Accepted, jsonHeaders) }
            try {
                expectFailure<TrackerApiV2Exception.InvalidResponse> { KtorTrackerApiV2(client).getTrackers() }
            } finally {
                client.close()
            }
        }

    @Test
    fun `cancellation is propagated unchanged`() =
        runTest {
            val cancellation = CancellationException("synthetic cancellation")
            val client = testClient { throw cancellation }
            try {
                val error = expectFailure<CancellationException> { KtorTrackerApiV2(client).getTrackers() }
                assertEquals(cancellation.message, error.message)
            } finally {
                client.close()
            }
        }

    private fun testClient(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): HttpClient =
        HttpClient(MockEngine(handler)) {
            expectSuccess = false
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }

    private fun jsonBody(value: String) = value

    private fun requestBodyText(request: HttpRequestData): String = (request.body as TextContent).text

    private suspend inline fun <reified T : Throwable> expectFailure(crossinline block: suspend () -> Unit): T {
        try {
            block()
        } catch (error: Throwable) {
            if (error is T) return error
            throw AssertionError("Expected ${T::class.java.simpleName}, got ${error::class.java.simpleName}", error)
        }
        throw AssertionError("Expected ${T::class.java.simpleName}")
    }

    private val jsonHeaders = headersOf("Content-Type", ContentType.Application.Json.toString())
}
