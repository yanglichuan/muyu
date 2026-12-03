package com.muyu.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class AppColors(
    val canvasBackground: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val elevatedSurface: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

private val NightTemple = AppColors(
    canvasBackground = Color(0xFF120E0C),
    cardSurface = Color(0xFF241C16),
    cardBorder = Color(0xFF3A2E24),
    elevatedSurface = Color(0xFF2C241C),
    inkPrimary = Color(0xFFF6EDD9),
    inkSecondary = Color(0xFFD9C7A6),
    inkMuted = Color(0xFF9A8874),
    accent = Color(0xFFE2B657),
    accentSoft = Color(0xFF3A2A18),
    success = Color(0xFF8FBF7A),
    warning = Color(0xFFE2B657),
    danger = Color(0xFFE07A62)
)

object AppPalette {
    val Light = NightTemple
    val Dark = NightTemple
}
