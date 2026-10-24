package com.stambulo.caretrack.feature.trackerlist

import com.stambulo.caretrack.data.repository.TrackingMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ModeCommandStateTest {
    @Test
    fun `elapsed time is based on request start and survives phase changes`() {
        val sending = ModeCommandState(TrackingMode.COARSE, ModeCommandPhase.Sending, "IDLE", 1_000)
        val waiting = sending.copy(phase = ModeCommandPhase.Waiting)
        assertEquals(5L, waiting.elapsedSeconds(6_999))
        assertEquals("IDLE", waiting.previousMode)
        assertEquals(sending.requestedAtMillis, waiting.requestedAtMillis)
        assertEquals(0L, waiting.elapsedSeconds(500))
    }
}
