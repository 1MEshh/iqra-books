package com.iqra.books.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class IqraColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val accent: Color,
    val accentMuted: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val danger: Color,
    val success: Color,
    val glassTint: Color,
    val glassBorder: Color,
)

val CrimsonMidnightIqraColors = IqraColors(
    isDark = true,
    canvas = Color(0xFF161E2F),
    surface = Color(0xFF242F49),
    surfaceElevated = Color(0xFF2D3852),
    border = Color(0xFF384358),
    accent = Color(0xFFFFA586),
    accentMuted = Color(0xFF541A2E),
    onAccent = Color(0xFF161E2F),
    textPrimary = Color(0xFFF7F5F2),
    textSecondary = Color(0xFFC4CEE0),
    textTertiary = Color(0xFF8F9DB6),
    danger = Color(0xFFB51A2B),
    success = Color(0xFF56C288),
    glassTint = Color(0x33242F49),
    glassBorder = Color(0x55FFA586),
)

val DarkIqraColors = IqraColors(
    isDark = true,
    canvas = Color(0xFF0B0D11),
    surface = Color(0xFF13161D),
    surfaceElevated = Color(0xFF1A1E28),
    border = Color(0xFF272D3B),
    accent = Color(0xFFE5B567),
    accentMuted = Color(0x33E5B567),
    onAccent = Color(0xFF14110B),
    textPrimary = Color(0xFFF5F4F0),
    textSecondary = Color(0xFFA9B0BE),
    textTertiary = Color(0xFF7B8294),
    danger = Color(0xFFE86B6B),
    success = Color(0xFF56C288),
    glassTint = Color(0x22FFFFFF),
    glassBorder = Color(0x38FFFFFF),
)

val LightIqraColors = IqraColors(
    isDark = false,
    canvas = Color(0xFFF7F5F0),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF0EDE6),
    border = Color(0xFFE2DDD3),
    accent = Color(0xFFA86F16),
    accentMuted = Color(0x22A86F16),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF14161A),
    textSecondary = Color(0xFF4F5665),
    textTertiary = Color(0xFF6B7280),
    danger = Color(0xFFC83E3E),
    success = Color(0xFF238654),
    glassTint = Color(0x66FFFFFF),
    glassBorder = Color(0x88FFFFFF),
)

val LocalIqraColors = staticCompositionLocalOf { CrimsonMidnightIqraColors }

object MotionTokens {
    const val FastDurationMs: Int = 160
    const val StandardDurationMs: Int = 280
    const val SlowDurationMs: Int = 420

    fun <T> snappySpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> gentleSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow,
    )

    fun <T> bouncyPillSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMediumLow,
    )

    val SnappySpring: SpringSpec<Float> = snappySpring()
    val GentleSpring: SpringSpec<Float> = gentleSpring()
    val BouncyPillSpring: SpringSpec<Float> = bouncyPillSpring()
}
