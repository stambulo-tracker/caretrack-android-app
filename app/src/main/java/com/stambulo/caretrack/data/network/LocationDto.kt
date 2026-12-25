package com.stambulo.caretrack.data.network

import kotlinx.serialization.Serializable

@Serializable
data class LocationDto(
    val deviceId: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracy: Float? = null,
    val timestamp: Long? = null,
    val id: String? = null,
)

data class LocationHistoryPageDto(
    val locations: List<LocationDto>,
    val nextCursor: String?,
)
