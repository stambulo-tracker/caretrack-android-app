package com.stambulo.caretrack.feature.trackerlist

import com.stambulo.caretrack.R
import com.stambulo.caretrack.data.repository.TrackingMode
import org.junit.Assert.assertEquals
import org.junit.Test

class TrackingModeUiTest {
    @Test
    fun `all API modes have approved UI names and intervals`() {
        assertEquals(
            listOf(
                Triple(TrackingMode.IDLE, "STOP", R.string.device_mode_stop),
                Triple(TrackingMode.COARSE, "ECO", R.string.device_mode_eco),
                Triple(TrackingMode.MEDIUM, "COARSE", R.string.device_mode_coarse),
                Triple(TrackingMode.PRECISE, "PRECISE", R.string.device_mode_precise),
            ),
            trackingModeUiValues.map { Triple(it.mode, it.label, it.intervalLabel) },
        )
    }

    @Test
    fun `UI choices retain existing API command values`() {
        assertEquals(
            listOf("STOP", "COARSE", "MEDIUM", "PRECISE"),
            trackingModeUiValues.map { it.mode.command },
        )
    }
}
