package com.stambulo.caretrack.data.network.v2

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.serialization.JsonConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import java.net.SocketTimeoutException

sealed class TrackerApiV2Exception(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    class Network(
        cause: Throwable,
    ) : TrackerApiV2Exception("Tracker Server network request failed", cause)

    class Timeout(
        cause: Throwable,
    ) : TrackerApiV2Exception("Tracker Server request timed out", cause)

    class Http(
        val statusCode: Int,
    ) : TrackerApiV2Exception("Tracker Server returned HTTP $statusCode")

    class Deserialization(
        cause: Throwable,
    ) : TrackerApiV2Exception("Tracker Server response could not be decoded", cause)

    class InvalidResponse(
        message: String,
    ) : TrackerApiV2Exception(message)
}

internal fun classifyTrackerApiV2Exception(error: Throwable): Throwable =
    when (error) {
        is CancellationException -> error
        is TrackerApiV2Exception -> error
        is HttpRequestTimeoutException,
        is ConnectTimeoutException,
        is SocketTimeoutException,
        -> TrackerApiV2Exception.Timeout(error)
        is ResponseException -> TrackerApiV2Exception.Http(error.response.status.value)
        is JsonConvertException, is SerializationException -> TrackerApiV2Exception.Deserialization(error)
        is NoTransformationFoundException ->
            TrackerApiV2Exception.InvalidResponse("Tracker Server returned an unsupported response")
        is IllegalArgumentException ->
            TrackerApiV2Exception.InvalidResponse("Tracker Server returned an invalid response")
        else -> TrackerApiV2Exception.Network(error)
    }
