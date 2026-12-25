package com.stambulo.caretrack.data.repository

import com.stambulo.caretrack.data.network.LocationDto

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float?,
    val timestamp: Long,
    val id: String? = null,
)

internal fun List<LocationDto>.latestLocationFor(deviceId: String): DeviceLocation? =
    asSequence()
        .filter { it.deviceId == deviceId }
        .mapNotNull { dto ->
            val latitude = dto.latitude?.takeIf { it.isFinite() && it in -90.0..90.0 } ?: return@mapNotNull null
            val longitude = dto.longitude?.takeIf { it.isFinite() && it in -180.0..180.0 } ?: return@mapNotNull null
            val timestamp = dto.timestamp?.takeIf { it > 0 } ?: return@mapNotNull null
            DeviceLocation(latitude, longitude, dto.accuracy?.takeIf { it.isFinite() && it >= 0 }, timestamp, dto.id)
        }.maxByOrNull { it.timestamp }
