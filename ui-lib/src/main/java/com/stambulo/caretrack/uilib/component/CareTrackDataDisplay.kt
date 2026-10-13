@file:Suppress("FunctionNaming", "MatchingDeclarationName")

package com.stambulo.caretrack.uilib.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.stambulo.caretrack.designtokens.CareTrackTokens

enum class CareTrackStatusTone {
    Positive,
    Warning,
    Negative,
    Neutral,
    Info,
}

@Composable
fun CareTrackStatusIndicator(
    label: String,
    tone: CareTrackStatusTone,
    modifier: Modifier = Modifier,
) {
    val color = tone.color()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(CareTrackTokens.sizes.statusDot)
                    .background(color, CircleShape),
        )
        Spacer(Modifier.width(CareTrackTokens.spacing.small))
        Text(
            text = label,
            style = CareTrackTokens.typography.label,
            color = color,
        )
    }
}

@Composable
fun CareTrackInfoChip(
    text: String,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier,
        color = CareTrackTokens.colors.neutralContainer,
        shape = RoundedCornerShape(CareTrackTokens.radii.pill),
    ) {
        Row(
            modifier =
                Modifier.padding(
                    horizontal = CareTrackTokens.spacing.medium,
                    vertical = CareTrackTokens.spacing.small,
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leadingContent?.invoke()
            Text(
                text = text,
                style = CareTrackTokens.typography.chip,
                color = CareTrackTokens.colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun CareTrackMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    tone: CareTrackStatusTone = CareTrackStatusTone.Neutral,
) {
    val valueColor =
        if (tone == CareTrackStatusTone.Neutral) {
            CareTrackTokens.colors.textPrimary
        } else {
            tone.color()
        }
    Column(modifier = modifier) {
        Text(text = value, style = CareTrackTokens.typography.metricValue, color = valueColor)
        Text(text = label, style = CareTrackTokens.typography.chip, color = valueColor)
    }
}

@Composable
fun CareTrackDeviceIllustration(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(
                    width = CareTrackTokens.sizes.deviceIllustrationWidth,
                    height = CareTrackTokens.sizes.deviceIllustrationHeight,
                ).background(
                    color = CareTrackTokens.colors.surfaceSubtle,
                    shape = RoundedCornerShape(17.dp),
                ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            modifier = Modifier.size(width = 42.dp, height = 74.dp),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun CareTrackStatusTone.color(): Color =
    when (this) {
        CareTrackStatusTone.Positive -> CareTrackTokens.colors.positive
        CareTrackStatusTone.Warning -> CareTrackTokens.colors.warning
        CareTrackStatusTone.Negative -> CareTrackTokens.colors.negative
        CareTrackStatusTone.Neutral -> CareTrackTokens.colors.textMuted
        CareTrackStatusTone.Info -> CareTrackTokens.colors.info
    }
