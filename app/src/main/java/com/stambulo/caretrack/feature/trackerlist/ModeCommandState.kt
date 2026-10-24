package com.stambulo.caretrack.feature.trackerlist

import com.stambulo.caretrack.data.repository.TrackingMode

enum class ModeCommandPhase { Sending, Waiting, Confirmed, Failed, TimedOut }

data class ModeCommandState(
    val mode: TrackingMode,
    val phase: ModeCommandPhase,
    val previousMode: String? = null,
    val requestedAtMillis: Long = System.nanoTime() / NANOS_PER_MILLI,
) {
    val isBusy: Boolean get() = phase == ModeCommandPhase.Sending || phase == ModeCommandPhase.Waiting

    fun elapsedSeconds(nowMillis: Long = System.nanoTime() / NANOS_PER_MILLI): Long =
        (nowMillis - requestedAtMillis).coerceAtLeast(0) / MILLIS_PER_SECOND
}

private const val NANOS_PER_MILLI = 1_000_000L
private const val MILLIS_PER_SECOND = 1_000L
