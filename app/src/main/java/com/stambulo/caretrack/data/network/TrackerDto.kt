package com.stambulo.caretrack.data.network

import kotlinx.serialization.Serializable

@Serializable
data class TrackerDto(
    val deviceId: String? = null,
    val name: String? = null,
    val online: Boolean? = null,
    val lastSeenAt: Long? = null,
    val lastLocationAt: Long? = null,
    val batteryLevel: Int? = null,
)
