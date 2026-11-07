@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stambulo.caretrack.R
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.feature.trackerlist.ModeCommandPhase
import com.stambulo.caretrack.feature.trackerlist.ModeCommandState
import com.stambulo.caretrack.feature.trackerlist.toTrackingModeUiLabel
import com.stambulo.caretrack.feature.trackerlist.toUi
import kotlinx.coroutines.delay

@Composable
internal fun ModeCommandStatus(
    command: ModeCommandState,
    currentMode: String,
) {
    if (command.isBusy) {
        PendingModeCommand(command, currentMode)
    } else {
        val message =
            when (command.phase) {
                ModeCommandPhase.Confirmed -> R.string.mode_command_confirmed
                ModeCommandPhase.Failed -> R.string.mode_command_failed
                else -> R.string.mode_command_timeout
            }
        Text(
            stringResource(message, command.mode.toUi().label),
            style = CareTrackTokens.typography.caption,
            color =
                if (command.phase == ModeCommandPhase.Confirmed) {
                    CareTrackTokens.colors.positive
                } else {
                    CareTrackTokens.colors.textSecondary
                },
        )
    }
}

@Composable
private fun PendingModeCommand(
    command: ModeCommandState,
    currentMode: String,
) {
    var seconds by remember(command.requestedAtMillis) { mutableLongStateOf(command.elapsedSeconds()) }
    val previousMode = (command.previousMode ?: currentMode).toTrackingModeUiLabel()
    LaunchedEffect(command.requestedAtMillis) {
        while (true) {
            seconds = command.elapsedSeconds()
            delay(TIMER_TICK_MILLIS)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.mode_command_transition, previousMode, command.mode.toUi().label),
            modifier = Modifier.weight(1f),
            style = CareTrackTokens.typography.label,
            color = CareTrackTokens.colors.textSecondary,
        )
        Text(
            text = stringResource(R.string.mode_command_elapsed, seconds),
            modifier = Modifier.testTag("mode-command-elapsed"),
            style = CareTrackTokens.typography.caption,
            color = CareTrackTokens.colors.textMuted,
        )
    }
}

private const val TIMER_TICK_MILLIS = 1_000L
