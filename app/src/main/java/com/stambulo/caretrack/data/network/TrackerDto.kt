package com.stambulo.caretrack.data.network

import kotlinx.serialization.Serializable

@Serializable
data class TrackerDto(
    val deviceId: String? = null,
    val name: String? = null,
    val trackingMode: String? = null,
    val connectionStatus: String? = null,
    val lastSeenAt: Long? = null,
    val lastLocationAt: Long? = null,
    val lastObservedAt: Long? = null,
    val batteryLevel: Int? = null,
    val appVersion: String? = null,
)
