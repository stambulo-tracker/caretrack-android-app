package com.stambulo.caretrack.data.network.v2

import kotlinx.serialization.Serializable

@Serializable
data class TrackerV2DeviceDto(
    val deviceId: String,
    val name: String,
    val batteryLevel: Int?,
    val lastSeenAt: String,
    val online: Boolean,
    val lastLocationAt: String,
)

@Serializable
data class TrackerV2LocationDto(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float? = null,
    val measuredAt: String,
)

@Serializable
data class TrackerV2HistoryPageDto(
    val locations: List<TrackerV2LocationDto>,
    val nextCursor: String? = null,
)

@Serializable
data class TrackerV2RenameDto(
    val name: String,
)

@Serializable
data class TrackerV2HealthDto(
    val status: String,
)
