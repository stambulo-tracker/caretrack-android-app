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
) {
    val isDetailsAvailable: Boolean
        get() = connectionState == TrackerConnectionUiState.Online
}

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
    val isBackendAvailable: Boolean get() = true

    data class Loading(
        val isRefreshing: Boolean = false,
    ) : DevicesUiState

    data class Empty(
        override val isBackendAvailable: Boolean = true,
        val isRefreshing: Boolean = false,
    ) : DevicesUiState

    data class Error(
        val message: String? = null,
        override val isBackendAvailable: Boolean = false,
        val isRefreshing: Boolean = false,
    ) : DevicesUiState

    data class Content(
        val devices: List<TrackerListItemUiModel>,
        override val isBackendAvailable: Boolean = true,
        val isRefreshing: Boolean = false,
    ) : DevicesUiState
}
