package com.stambulo.caretrack.data.network

import com.stambulo.caretrack.data.repository.DefaultTrackerRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationApiTest {
    @Test fun `uses selected device endpoint and decodes nullable accuracy`() =
        runTest {
            val client =
                HttpClient(
                    MockEngine { request ->
                        assertEquals("/locations/phone%20one", request.url.encodedPath)
                        respond(
                            """[{"deviceId":"phone one","latitude":47.0,"longitude":28.0,"timestamp":1234}]""",
                            HttpStatusCode.OK,
                            headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    },
                ) {
                    defaultRequest { url("https://example.com/") }
                    install(ContentNegotiation) { json() }
                }
            try {
                val point = DefaultTrackerRepository(KtorTrackerApi(client)).getLatestLocation("phone one").getOrThrow()
                assertEquals(1_234L, point?.timestamp)
                assertEquals(null, point?.accuracy)
            } finally {
                client.close()
            }
        }

    @Test fun `http errors remain errors rather than empty location data`() =
        runTest {
            val client =
                HttpClient(MockEngine { respond("error", HttpStatusCode.InternalServerError) }) {
                    expectSuccess = true
                    defaultRequest { url("https://example.com/") }
                }
            try {
                assertTrue(DefaultTrackerRepository(KtorTrackerApi(client)).getLatestLocation("phone").isFailure)
            } finally {
                client.close()
            }
        }
}
