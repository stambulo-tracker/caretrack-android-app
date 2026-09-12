package com.stambulo.caretrack.designtokens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalCareTrackColors = staticCompositionLocalOf { LightCareTrackColors }
val LocalCareTrackSpacing = staticCompositionLocalOf { CareTrackSpacing() }
val LocalCareTrackRadii = staticCompositionLocalOf { CareTrackRadii() }
val LocalCareTrackSizes = staticCompositionLocalOf { CareTrackSizes() }
val LocalCareTrackElevation = staticCompositionLocalOf { CareTrackElevation() }
val LocalCareTrackMotion = staticCompositionLocalOf { CareTrackMotion() }
val LocalCareTrackTypography = staticCompositionLocalOf { CareTrackTypography() }

object CareTrackTokens {
    val colors: CareTrackColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCareTrackColors.current

    val spacing: CareTrackSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalCareTrackSpacing.current

    val radii: CareTrackRadii
        @Composable
        @ReadOnlyComposable
        get() = LocalCareTrackRadii.current

    val sizes: CareTrackSizes
        @Composable
        @ReadOnlyComposable
        get() = LocalCareTrackSizes.current

    val elevation: CareTrackElevation
        @Composable
        @ReadOnlyComposable
        get() = LocalCareTrackElevation.current

    val motion: CareTrackMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalCareTrackMotion.current

    val typography: CareTrackTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalCareTrackTypography.current
}
