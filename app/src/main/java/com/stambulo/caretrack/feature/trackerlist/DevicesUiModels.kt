package com.stambulo.caretrack.feature.trackerlist

enum class TrackerConnectionUiState {
    Online,
    ConnectionLost,
    Offline,
}

enum class DeviceIllustration {
    Lavender,
    Mint,
    Peach,
}

data class TrackerListItemUiModel(
    val deviceId: String,
    val name: String,
    val connectionState: TrackerConnectionUiState,
    val connectionLabel: String,
    val lastSeenLabel: String,
    val batteryLabel: String,
    val trackingModeLabel: String,
    val illustration: DeviceIllustration = DeviceIllustration.Lavender,
)

data class DevicesSummary(
    val total: Int,
    val online: Int,
    val notOnline: Int,
) {
    companion object {
        fun from(devices: List<TrackerListItemUiModel>): DevicesSummary =
            DevicesSummary(
                total = devices.size,
                online = devices.count { it.connectionState == TrackerConnectionUiState.Online },
                notOnline = devices.count { it.connectionState != TrackerConnectionUiState.Online },
            )
    }
}

sealed interface DevicesUiState {
    data object Loading : DevicesUiState

    data object Empty : DevicesUiState

    data class Error(
        val message: String? = null,
    ) : DevicesUiState

    data class Content(
        val devices: List<TrackerListItemUiModel>,
    ) : DevicesUiState
}
