@file:Suppress("FunctionNaming", "MatchingDeclarationName")

package com.stambulo.caretrack.uilib.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.stambulo.caretrack.designtokens.CareTrackTokens

enum class CareTrackStateKind {
    Loading,
    Empty,
    Error,
}

@Composable
fun CareTrackStatePane(
    title: String,
    message: String,
    kind: CareTrackStateKind,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    CareTrackSurfaceCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(CareTrackTokens.spacing.extraLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (kind == CareTrackStateKind.Loading) {
                CircularProgressIndicator(color = CareTrackTokens.colors.positive)
                Spacer(Modifier.height(CareTrackTokens.spacing.large))
            }
            Text(
                text = title,
                style = CareTrackTokens.typography.sectionTitle,
                color = CareTrackTokens.colors.textPrimary,
            )
            Spacer(Modifier.height(CareTrackTokens.spacing.small))
            Text(
                text = message,
                style = CareTrackTokens.typography.body,
                color = CareTrackTokens.colors.textMuted,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(CareTrackTokens.spacing.large))
                CareTrackPrimaryButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun CareTrackPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = CareTrackTokens.sizes.minimumTouchTarget),
        enabled = enabled,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = CareTrackTokens.colors.positive,
                contentColor = CareTrackTokens.colors.surface,
            ),
    ) {
        Text(text = text, style = CareTrackTokens.typography.label)
    }
}
