package com.stambulo.caretrack.data.repository

enum class TrackingMode(
    val command: String,
) {
    IDLE("STOP"),
    COARSE("COARSE"),
    MEDIUM("MEDIUM"),
    PRECISE("PRECISE"),
}
