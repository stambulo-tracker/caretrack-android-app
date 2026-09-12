@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.uilib.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.stambulo.caretrack.designtokens.CareTrackTokens

@Composable
fun CtScreen(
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
fun CtSurfaceCard(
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

@Composable
fun CtTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigation: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = CareTrackTokens.sizes.minimumTouchTarget)
                .padding(horizontal = CareTrackTokens.spacing.extraLarge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navigation?.invoke()
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = CareTrackTokens.typography.sectionTitle,
            color = CareTrackTokens.colors.textPrimary,
        )
        actions()
    }
}
