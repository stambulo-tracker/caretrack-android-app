package com.stambulo.caretrack.feature.trackerlist

import com.stambulo.caretrack.data.repository.TrackingMode

enum class ModeCommandPhase { Sending, Waiting, Confirmed, Failed, TimedOut }

data class ModeCommandState(
    val mode: TrackingMode,
    val phase: ModeCommandPhase,
) {
    val isBusy: Boolean get() = phase == ModeCommandPhase.Sending || phase == ModeCommandPhase.Waiting
}
