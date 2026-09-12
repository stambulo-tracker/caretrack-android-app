@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.uilib.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.stambulo.caretrack.designtokens.CareTrackColors
import com.stambulo.caretrack.designtokens.CareTrackElevation
import com.stambulo.caretrack.designtokens.CareTrackMotion
import com.stambulo.caretrack.designtokens.CareTrackRadii
import com.stambulo.caretrack.designtokens.CareTrackSizes
import com.stambulo.caretrack.designtokens.CareTrackSpacing
import com.stambulo.caretrack.designtokens.CareTrackTypography
import com.stambulo.caretrack.designtokens.DarkCareTrackColors
import com.stambulo.caretrack.designtokens.LightCareTrackColors
import com.stambulo.caretrack.designtokens.LocalCareTrackColors
import com.stambulo.caretrack.designtokens.LocalCareTrackElevation
import com.stambulo.caretrack.designtokens.LocalCareTrackMotion
import com.stambulo.caretrack.designtokens.LocalCareTrackRadii
import com.stambulo.caretrack.designtokens.LocalCareTrackSizes
import com.stambulo.caretrack.designtokens.LocalCareTrackSpacing
import com.stambulo.caretrack.designtokens.LocalCareTrackTypography

@Composable
fun CareTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkCareTrackColors else LightCareTrackColors
    val spacing = CareTrackSpacing()
    val radii = CareTrackRadii()
    val sizes = CareTrackSizes()
    val elevation = CareTrackElevation()
    val motion = CareTrackMotion()
    val typography = CareTrackTypography()

    val materialColors = careTrackColorScheme(colors, darkTheme)

    CompositionLocalProvider(
        LocalCareTrackColors provides colors,
        LocalCareTrackSpacing provides spacing,
        LocalCareTrackRadii provides radii,
        LocalCareTrackSizes provides sizes,
        LocalCareTrackElevation provides elevation,
        LocalCareTrackMotion provides motion,
        LocalCareTrackTypography provides typography,
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography =
                Typography(
                    displaySmall = typography.screenTitle,
                    titleLarge = typography.sectionTitle,
                    titleMedium = typography.cardTitle,
                    bodyLarge = typography.body,
                    labelLarge = typography.label,
                    bodySmall = typography.caption,
                    labelSmall = typography.chip,
                ),
            shapes =
                Shapes(
                    small = RoundedCornerShape(radii.small),
                    medium = RoundedCornerShape(radii.medium),
                    large = RoundedCornerShape(radii.large),
                ),
            content = content,
        )
    }
}

private fun careTrackColorScheme(
    colors: CareTrackColors,
    darkTheme: Boolean,
): ColorScheme = if (darkTheme) darkColorSchemeFor(colors) else lightColorSchemeFor(colors)

private fun darkColorSchemeFor(colors: CareTrackColors) =
    darkColorScheme(
        primary = colors.positive,
        onPrimary = colors.background,
        primaryContainer = colors.positiveContainer,
        onPrimaryContainer = colors.textPrimary,
        secondary = colors.info,
        secondaryContainer = colors.infoContainer,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = colors.surface,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.neutralContainer,
        onSurfaceVariant = colors.textSecondary,
        outline = colors.divider,
        error = colors.negative,
        errorContainer = colors.negativeContainer,
    )

private fun lightColorSchemeFor(colors: CareTrackColors) =
    lightColorScheme(
        primary = colors.positive,
        onPrimary = colors.surface,
        primaryContainer = colors.positiveContainer,
        onPrimaryContainer = colors.textPrimary,
        secondary = colors.info,
        secondaryContainer = colors.infoContainer,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = colors.surface,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.neutralContainer,
        onSurfaceVariant = colors.textSecondary,
        outline = colors.divider,
        error = colors.negative,
        errorContainer = colors.negativeContainer,
    )
