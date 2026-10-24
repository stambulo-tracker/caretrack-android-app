package com.stambulo.caretrack.feature.trackerdetails

import com.stambulo.caretrack.data.repository.DeviceLocation

data class DeviceLocationState(
    val deviceId: String? = null,
    val point: DeviceLocation? = null,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val evaluatedAtMillis: Long = 0,
)

enum class LocationFreshness { Fresh, Stale, Paused, Future }

fun locationFreshness(
    point: DeviceLocation,
    mode: String,
    nowMillis: Long,
): LocationFreshness =
    when {
        point.timestamp > nowMillis + FUTURE_TOLERANCE_MS -> LocationFreshness.Future
        mode == "IDLE" -> LocationFreshness.Paused
        nowMillis - point.timestamp <= locationFreshnessWindow(mode) -> LocationFreshness.Fresh
        else -> LocationFreshness.Stale
    }

fun locationFreshnessWindow(mode: String): Long =
    when (mode) {
        "COARSE" -> COARSE_WINDOW_MS
        "MEDIUM" -> MEDIUM_WINDOW_MS
        "PRECISE" -> MINUTE_MS
        else -> DEFAULT_WINDOW_MS
    }

private const val MINUTE_MS = 60_000L
private const val FUTURE_TOLERANCE_MS = MINUTE_MS
private const val COARSE_WINDOW_MS = 60 * MINUTE_MS
private const val MEDIUM_WINDOW_MS = 10 * MINUTE_MS
private const val DEFAULT_WINDOW_MS = 5 * MINUTE_MS
