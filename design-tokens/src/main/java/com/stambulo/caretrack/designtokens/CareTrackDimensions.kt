package com.stambulo.caretrack.designtokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

@Immutable
data class CareTrackSpacing(
    val extraSmall: androidx.compose.ui.unit.Dp = 4.dp,
    val small: androidx.compose.ui.unit.Dp = 8.dp,
    val medium: androidx.compose.ui.unit.Dp = 12.dp,
    val large: androidx.compose.ui.unit.Dp = 16.dp,
    val extraLarge: androidx.compose.ui.unit.Dp = 24.dp,
    val huge: androidx.compose.ui.unit.Dp = 32.dp,
)

@Immutable
data class CareTrackRadii(
    val small: androidx.compose.ui.unit.Dp = 8.dp,
    val medium: androidx.compose.ui.unit.Dp = 16.dp,
    val large: androidx.compose.ui.unit.Dp = 22.dp,
    val extraLarge: androidx.compose.ui.unit.Dp = 24.dp,
    val pill: androidx.compose.ui.unit.Dp = 999.dp,
)

@Immutable
data class CareTrackSizes(
    val minimumTouchTarget: androidx.compose.ui.unit.Dp = 48.dp,
    val iconSmall: androidx.compose.ui.unit.Dp = 16.dp,
    val iconMedium: androidx.compose.ui.unit.Dp = 20.dp,
    val iconLarge: androidx.compose.ui.unit.Dp = 24.dp,
    val statusDot: androidx.compose.ui.unit.Dp = 9.dp,
    val deviceIllustrationWidth: androidx.compose.ui.unit.Dp = 62.dp,
    val deviceIllustrationHeight: androidx.compose.ui.unit.Dp = 96.dp,
)

@Immutable
data class CareTrackElevation(
    val none: androidx.compose.ui.unit.Dp = 0.dp,
    val card: androidx.compose.ui.unit.Dp = 4.dp,
    val raised: androidx.compose.ui.unit.Dp = 8.dp,
)

@Immutable
data class CareTrackMotion(
    val fastMillis: Int = 120,
    val standardMillis: Int = 220,
    val emphasizedMillis: Int = 350,
)
