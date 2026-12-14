package com.iqra.books.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.iqra.books.data.model.ThemeMode
import com.iqra.books.ui.i18n.ArabicStrings
import com.iqra.books.ui.i18n.EnglishStrings
import com.iqra.books.ui.i18n.LocalIqraStrings

@Composable
fun IqraTheme(
    themeMode: ThemeMode = ThemeMode.CRIMSON_MIDNIGHT,
    isArabic: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val iqraColors = when (themeMode) {
        ThemeMode.CRIMSON_MIDNIGHT -> CrimsonMidnightIqraColors
        ThemeMode.DARK -> DarkIqraColors
        ThemeMode.LIGHT -> LightIqraColors
        ThemeMode.SYSTEM -> if (systemDark) CrimsonMidnightIqraColors else LightIqraColors
    }
    val strings = if (isArabic) ArabicStrings else EnglishStrings
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    val colorScheme = if (iqraColors.isDark) {
        darkColorScheme(
            primary = iqraColors.accent,
            onPrimary = iqraColors.onAccent,
            primaryContainer = iqraColors.accentMuted,
            onPrimaryContainer = iqraColors.accent,
            secondary = iqraColors.textSecondary,
            onSecondary = iqraColors.canvas,
            background = iqraColors.canvas,
            onBackground = iqraColors.textPrimary,
            surface = iqraColors.surface,
            onSurface = iqraColors.textPrimary,
            surfaceVariant = iqraColors.surfaceElevated,
            onSurfaceVariant = iqraColors.textSecondary,
            outline = iqraColors.border,
            error = iqraColors.danger,
            onError = iqraColors.onAccent,
        )
    } else {
        lightColorScheme(
            primary = iqraColors.accent,
            onPrimary = iqraColors.onAccent,
            primaryContainer = iqraColors.accentMuted,
            onPrimaryContainer = iqraColors.accent,
            secondary = iqraColors.textSecondary,
            onSecondary = iqraColors.surface,
            background = iqraColors.canvas,
            onBackground = iqraColors.textPrimary,
            surface = iqraColors.surface,
            onSurface = iqraColors.textPrimary,
            surfaceVariant = iqraColors.surfaceElevated,
            onSurfaceVariant = iqraColors.textSecondary,
            outline = iqraColors.border,
            error = iqraColors.danger,
            onError = iqraColors.surface,
        )
    }

    CompositionLocalProvider(
        LocalIqraColors provides iqraColors,
        LocalIqraStrings provides strings,
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = iqraTypography(isArabic = isArabic),
            content = content,
        )
    }
}
