package com.daysdots.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.daysdots.app.data.ThemeMode

/** Single uniform corner radius used across cards, buttons, pills, inputs, and bars. */
val AppCornerRadius = 24.dp
val AppShape = RoundedCornerShape(AppCornerRadius)

/**
 * Clean OEM ColorOS 17 flat frosted theme.
 * Surfaces stay strictly neutral (soft white / matte charcoal) with crisp 1px contour
 * borders. Only buttons, toggles, and active indicators adopt the system accent palette.
 */
data class ColorOsPalette(
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val accentArgb: Int,
    val background: Color,
    val surface: Color,
    val surfaceFrosted: Color,
    val surfaceMuted: Color,
    val contourBorder: Color,
    val contourTop: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val railBackground: Color,
    val danger: Color
)

private val FallbackLight = ColorOsPalette(
    isDark = false,
    accent = Color(0xFFE85D2A),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x1AE85D2A),
    accentArgb = 0xFFE85D2A.toInt(),
    background = Color(0xFFF2F3F5),
    surface = Color(0xFFFFFFFF),
    surfaceFrosted = Color(0xE0FFFFFF),
    surfaceMuted = Color(0xFFE9EBEF),
    contourBorder = Color(0x1410141C),
    contourTop = Color(0xD9FFFFFF),
    divider = Color(0x1210141C),
    textPrimary = Color(0xFF111318),
    textSecondary = Color(0xFF646973),
    textMuted = Color(0xFF9398A2),
    railBackground = Color(0xF5FFFFFF),
    danger = Color(0xFFD93F3F)
)

val LocalGlassPalette = staticCompositionLocalOf { FallbackLight }

@Composable
fun DaysDotsTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    // Pull ONLY the single system accent hue for buttons/toggles/FAB — keep surfaces clean & neutral.
    val systemAccent = remember(context, useDark) {
        runCatching {
            val resId = if (useDark) {
                android.R.color.system_accent1_400
            } else {
                android.R.color.system_accent1_600
            }
            Color(ContextCompat.getColor(context, resId))
        }.getOrElse {
            if (useDark) Color(0xFFFF7B39) else Color(0xFFE85D2A)
        }
    }

    val onAccent = if (systemAccent.luminance() > 0.54f) {
        Color(0xFF111318)
    } else {
        Color(0xFFFFFFFF)
    }

    val palette = if (useDark) {
        ColorOsPalette(
            isDark = true,
            accent = systemAccent,
            onAccent = onAccent,
            accentSoft = systemAccent.copy(alpha = 0.18f),
            accentArgb = systemAccent.toArgb(),
            background = Color(0xFF0A0B0E),
            surface = Color(0xFF17191E),
            surfaceFrosted = Color(0xD91A1D23),
            surfaceMuted = Color(0xFF22252C),
            contourBorder = Color(0x26FFFFFF),
            contourTop = Color(0x47FFFFFF),
            divider = Color(0x14FFFFFF),
            textPrimary = Color(0xFFF4F5F7),
            textSecondary = Color(0xFFA2A7B2),
            textMuted = Color(0xFF6F747F),
            railBackground = Color(0xFF121418),
            danger = Color(0xFFFF6B6B)
        )
    } else {
        ColorOsPalette(
            isDark = false,
            accent = systemAccent,
            onAccent = onAccent,
            accentSoft = systemAccent.copy(alpha = 0.14f),
            accentArgb = systemAccent.toArgb(),
            background = Color(0xFFF2F3F5),
            surface = Color(0xFFFFFFFF),
            surfaceFrosted = Color(0xDBFFFFFF),
            surfaceMuted = Color(0xFFE9EBEF),
            contourBorder = Color(0x1410141C),
            contourTop = Color(0xE6FFFFFF),
            divider = Color(0x1210141C),
            textPrimary = Color(0xFF111318),
            textSecondary = Color(0xFF646973),
            textMuted = Color(0xFF9398A2),
            railBackground = Color(0xFFF9FAFB),
            danger = Color(0xFFD93F3F)
        )
    }

    val scheme = if (useDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            surface = palette.surface,
            surfaceContainer = palette.surfaceMuted,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outlineVariant = palette.contourBorder,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            surface = palette.surface,
            surfaceContainer = palette.surfaceMuted,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outlineVariant = palette.contourBorder,
            error = palette.danger
        )
    }

    CompositionLocalProvider(LocalGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            content = content
        )
    }
}
