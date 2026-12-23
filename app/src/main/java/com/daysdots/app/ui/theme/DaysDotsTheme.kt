package com.daysdots.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.daysdots.app.data.ThemeMode

/**
 * Lightweight Material 3 Expressive flat tonal palette.
 * Avoids stacked blur/gradient/shadow layers for crisp 120fps tablet rendering.
 */
data class ExpressivePalette(
    val isDark: Boolean,
    val useSystemColors: Boolean,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val accentArgb: Int,
    val background: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val navContainer: Color,
    val danger: Color
)

private val DefaultDark = ExpressivePalette(
    isDark = true,
    useSystemColors = false,
    accent = Color(0xFFFF8A3D),
    onAccent = Color(0xFF13151B),
    accentContainer = Color(0x33FF8A3D),
    onAccentContainer = Color(0xFFFFB27D),
    accentArgb = 0xFFFF8A3D.toInt(),
    background = Color(0xFF0E1014),
    surface = Color(0xFF161920),
    surfaceContainer = Color(0xFF1D212A),
    surfaceContainerHigh = Color(0xFF252A35),
    outline = Color(0x24FFFFFF),
    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xB8F3F4F6),
    textMuted = Color(0x78F3F4F6),
    navContainer = Color(0xFF1E222B),
    danger = Color(0xFFFF6B6B)
)

val LocalGlassPalette = staticCompositionLocalOf { DefaultDark }

@Composable
fun DaysDotsTheme(
    themeMode: ThemeMode,
    useSystemColors: Boolean,
    customAppAccentArgb: Int,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val dynamicScheme = if (useSystemColors) {
        if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    val accent = dynamicScheme?.primary ?: Color(customAppAccentArgb or (0xFF shl 24))
    val onAccent = dynamicScheme?.onPrimary ?: if (accent.luminance() > 0.52f) {
        Color(0xFF12141A)
    } else {
        Color(0xFFF8F9FC)
    }
    val accentContainer = dynamicScheme?.primaryContainer ?: accent.copy(alpha = if (useDark) 0.24f else 0.16f)
    val onAccentContainer = dynamicScheme?.onPrimaryContainer ?: if (useDark) {
        lerp(accent, Color.White, 0.35f)
    } else {
        lerp(accent, Color.Black, 0.30f)
    }

    val background = dynamicScheme?.background ?: if (useDark) Color(0xFF0E1014) else Color(0xFFF2F4F7)
    val surface = dynamicScheme?.surfaceContainerLow ?: if (useDark) Color(0xFF161920) else Color(0xFFFFFFFF)
    val surfaceContainer = dynamicScheme?.surfaceContainer ?: if (useDark) Color(0xFF1D212A) else Color(0xFFE9ECF2)
    val surfaceContainerHigh = dynamicScheme?.surfaceContainerHigh ?: if (useDark) Color(0xFF252A35) else Color(0xFFDFE4EC)
    val outline = dynamicScheme?.outlineVariant ?: if (useDark) Color(0x24FFFFFF) else Color(0x1C141820)
    val navContainer = dynamicScheme?.surfaceContainerHigh ?: if (useDark) Color(0xFF1E222B) else Color(0xFFFFFFFF)

    val palette = ExpressivePalette(
        isDark = useDark,
        useSystemColors = useSystemColors,
        accent = accent,
        onAccent = onAccent,
        accentContainer = accentContainer,
        onAccentContainer = onAccentContainer,
        accentArgb = accent.toArgb(),
        background = background,
        surface = surface,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        outline = outline,
        textPrimary = dynamicScheme?.onBackground ?: if (useDark) Color(0xFFF3F4F6) else Color(0xFF141820),
        textSecondary = dynamicScheme?.onSurfaceVariant ?: if (useDark) Color(0xB8F3F4F6) else Color(0xA6141820),
        textMuted = if (useDark) Color(0x78F3F4F6) else Color(0x73141820),
        navContainer = navContainer,
        danger = dynamicScheme?.error ?: if (useDark) Color(0xFFFF6B6B) else Color(0xFFD93F3F)
    )

    val colorScheme = dynamicScheme ?: if (useDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            background = background,
            surface = surface,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outlineVariant = outline
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            background = background,
            surface = surface,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outlineVariant = outline
        )
    }

    CompositionLocalProvider(LocalGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
