package com.stambulo.caretrack.designtokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class CareTrackColors(
    val background: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val positive: Color,
    val positiveContainer: Color,
    val positiveBorder: Color,
    val warning: Color,
    val warningContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val neutralContainer: Color,
    val divider: Color,
    val shadow: Color,
)

val LightCareTrackColors =
    CareTrackColors(
        background = Color(0xFFF7F9FC),
        surface = Color(0xFFFFFFFF),
        surfaceSubtle = Color(0xFFEEF2F7),
        textPrimary = Color(0xFF111827),
        textSecondary = Color(0xFF22314A),
        textMuted = Color(0xFF7A869A),
        positive = Color(0xFF168A54),
        positiveContainer = Color(0xFFEAF8F1),
        positiveBorder = Color(0xFF19A463),
        warning = Color(0xFFD97706),
        warningContainer = Color(0xFFFFF7ED),
        negative = Color(0xFFD94A52),
        negativeContainer = Color(0xFFFFECEE),
        info = Color(0xFF2F6FC2),
        infoContainer = Color(0xFFEAF2FD),
        neutralContainer = Color(0xFFF3F6FA),
        divider = Color(0xFFE6EBF1),
        shadow = Color(0x1A0F1F33),
    )

val DarkCareTrackColors =
    CareTrackColors(
        background = Color(0xFF0F172A),
        surface = Color(0xFF172033),
        surfaceSubtle = Color(0xFF1E293B),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFE2E8F0),
        textMuted = Color(0xFF94A3B8),
        positive = Color(0xFF4ADE80),
        positiveContainer = Color(0xFF153D2B),
        positiveBorder = Color(0xFF22C55E),
        warning = Color(0xFFFBBF24),
        warningContainer = Color(0xFF422F12),
        negative = Color(0xFFFB7185),
        negativeContainer = Color(0xFF4C1D28),
        info = Color(0xFF60A5FA),
        infoContainer = Color(0xFF172F4F),
        neutralContainer = Color(0xFF1E293B),
        divider = Color(0xFF334155),
        shadow = Color(0x66000000),
    )
