package com.stambulo.caretrack.data.network

import com.stambulo.caretrack.data.repository.DefaultTrackerRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteTrackerApiTest {
    @Test
    fun `delete encodes path and accepts empty 204`() =
        runTest {
            val client =
                HttpClient(
                    MockEngine { request ->
                        assertEquals(HttpMethod.Delete, request.method)
                        assertEquals("/trackers/a%2Fb%20c", request.url.encodedPath)
                        respond("", HttpStatusCode.NoContent)
                    },
                ) { defaultRequest { url("https://example.com/") } }
            try {
                assertTrue(DefaultTrackerRepository(KtorTrackerApi(client)).deleteTracker("a/b c").isSuccess)
            } finally {
                client.close()
            }
        }

    @Test
    fun `delete reports unexpected status`() =
        runTest {
            val client =
                HttpClient(MockEngine { respond("", HttpStatusCode.OK) }) {
                    defaultRequest { url("https://example.com/") }
                }
            try {
                assertTrue(DefaultTrackerRepository(KtorTrackerApi(client)).deleteTracker("device").isFailure)
            } finally {
                client.close()
            }
        }
}
