package com.inspirations.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 克制的双色体系：中性黑 / 白灰为底，只保留一个暖金色强调色和一个危险红。
 * 旧字段（amber / indigo / mint / lavender / sky / rose）均作为 accent 的别名保留，
 * 避免界面被多种模块色切碎。
 */
@Immutable
data class InspoPalette(
    val dark: Boolean,
    val background: Color,
    val backgroundGlow: Color,
    val card: Color,
    val cardElevated: Color,
    val inset: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val border: Color,
    val borderStrong: Color,
    val glassTint: Color,
    val glassFallback: Color,
    val glassBorder: Color,
    val glassSelected: Color,
    val scrim: Color,
    val accent: Color,
    val danger: Color,
    val onAccent: Color,
    val onDanger: Color
) {
    val amber: Color get() = accent
    val indigo: Color get() = accent
    val mint: Color get() = accent
    val lavender: Color get() = accent
    val sky: Color get() = accent
    val rose: Color get() = accent
    val coral: Color get() = danger
    val nav: Color get() = glassFallback
    val navBorder: Color get() = glassBorder
    val navSelected: Color get() = glassSelected
    val navUnselected: Color get() = textSecondary

    fun accent(key: String): Color = accent
}

val DarkPalette = InspoPalette(
    dark = true,
    background = Color(0xFF09090B),
    backgroundGlow = Color(0xFF1B1B1F),
    card = Color(0xFF141416),
    cardElevated = Color(0xFF1D1D20),
    inset = Color(0xFF0F0F11),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFF9A9AA2),
    textTertiary = Color(0xFF63636B),
    border = Color(0x12FFFFFF),
    borderStrong = Color(0x24FFFFFF),
    glassTint = Color(0x8A151518),
    glassFallback = Color(0xF0151518),
    glassBorder = Color(0x26FFFFFF),
    glassSelected = Color(0x24FFFFFF),
    scrim = Color(0xB3000000),
    accent = Color(0xFF2789FD),
    danger = Color(0xFFF06A60),
    onAccent = Color(0xFFFFFFFF),
    onDanger = Color(0xFF1D0705)
)

val LightPalette = InspoPalette(
    dark = false,
    background = Color(0xFFF5F6F8),
    backgroundGlow = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFF1F3F6),
    inset = Color(0xFFEEF0F3),
    textPrimary = Color(0xFF15161A),
    textSecondary = Color(0xFF6C6F78),
    textTertiary = Color(0xFFA2A5AE),
    border = Color(0x140F172A),
    borderStrong = Color(0x240F172A),
    glassTint = Color(0xA8FFFFFF),
    glassFallback = Color(0xF7FFFFFF),
    glassBorder = Color(0x1F0F172A),
    glassSelected = Color(0x140F172A),
    scrim = Color(0x66000000),
    accent = Color(0xFF2789FD),
    danger = Color(0xFFC9473E),
    onAccent = Color(0xFFFFFFFF),
    onDanger = Color(0xFFFFFFFF)
)

val LocalInspoPalette = staticCompositionLocalOf { DarkPalette }
