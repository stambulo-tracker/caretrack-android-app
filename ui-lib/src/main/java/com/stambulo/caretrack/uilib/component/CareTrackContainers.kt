@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.uilib.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.stambulo.caretrack.designtokens.CareTrackTokens

@Composable
fun CareTrackScreen(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(CareTrackTokens.colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        content = content,
    )
}

@Composable
fun CareTrackSurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape =
        androidx.compose.foundation.shape
            .RoundedCornerShape(CareTrackTokens.radii.extraLarge)
    val clickModifier =
        if (onClick == null) {
            Modifier
        } else {
            Modifier
                .clip(shape)
                .clickable(role = Role.Button, onClick = onClick)
        }

    Surface(
        modifier = modifier.then(clickModifier),
        shape = shape,
        color = CareTrackTokens.colors.surface,
        shadowElevation = CareTrackTokens.elevation.card,
    ) {
        Column(content = content)
    }
}
