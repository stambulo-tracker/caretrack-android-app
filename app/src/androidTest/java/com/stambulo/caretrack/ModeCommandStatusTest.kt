package com.stambulo.caretrack

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.stambulo.caretrack.data.repository.TrackingMode
import com.stambulo.caretrack.feature.trackerdetails.ModeCommandStatus
import com.stambulo.caretrack.feature.trackerlist.ModeCommandPhase
import com.stambulo.caretrack.feature.trackerlist.ModeCommandState
import com.stambulo.caretrack.uilib.theme.CareTrackTheme
import org.junit.Rule
import org.junit.Test

class ModeCommandStatusTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun timerTicksWhileWaitingAndDisappearsOnConfirmationAndErrors() {
        val state = mutableStateOf(ModeCommandState(TrackingMode.COARSE, ModeCommandPhase.Waiting, "IDLE"))
        compose.setContent { CareTrackTheme { ModeCommandStatus(state.value, "IDLE") } }
        compose.onNodeWithText("IDLE → COARSE").assertIsDisplayed()
        val initial = timerText()
        compose.waitUntil(timeoutMillis = 3_000) { timerText() != initial }
        compose.runOnIdle { state.value = state.value.copy(phase = ModeCommandPhase.Confirmed) }
        compose.onNodeWithText("COARSE ✓").assertIsDisplayed()
        compose.onNodeWithTag("mode-command-elapsed").assertDoesNotExist()
        listOf(ModeCommandPhase.Failed, ModeCommandPhase.TimedOut).forEach { phase ->
            compose.runOnIdle { state.value = state.value.copy(phase = phase) }
            compose.onNodeWithTag("mode-command-elapsed").assertDoesNotExist()
            compose.onNodeWithText("COARSE ✓").assertDoesNotExist()
        }
    }

    private fun timerText() =
        compose
            .onNodeWithTag("mode-command-elapsed")
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .single()
            .text
}
