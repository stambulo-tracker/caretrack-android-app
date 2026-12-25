package com.stambulo.caretrack.feature.trackerdetails

import com.stambulo.caretrack.data.repository.DeviceLocation

data class DeviceLocationState(
    val deviceId: String? = null,
    val point: DeviceLocation? = null,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val evaluatedAtMillis: Long = 0,
)

enum class LocationFreshness { Fresh, Stale, Future }

fun locationFreshness(
    point: DeviceLocation,
    online: Boolean,
    nowMillis: Long,
): LocationFreshness =
    when {
        point.timestamp > nowMillis -> LocationFreshness.Future
        online && nowMillis - point.timestamp <= FRESHNESS_WINDOW_MS -> LocationFreshness.Fresh
        else -> LocationFreshness.Stale
    }

private const val FRESHNESS_WINDOW_MS = 25 * 60_000L
