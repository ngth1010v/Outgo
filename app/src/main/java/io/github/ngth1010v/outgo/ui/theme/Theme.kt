package io.github.ngth1010v.outgo.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import io.github.ngth1010v.outgo.util.ThemePrefs

private val LightColors = lightColorScheme(
    primary = md_light_primary,
    onPrimary = md_light_onPrimary,
    primaryContainer = md_light_primaryContainer,
    onPrimaryContainer = md_light_onPrimaryContainer,
    secondary = md_light_secondary,
    background = md_light_background,
    surface = md_light_surface,
    onSurface = md_light_onSurface,
    surfaceVariant = md_light_surfaceVariant,
    error = md_light_error,
)

private val DarkColors = darkColorScheme(
    primary = md_dark_primary,
    onPrimary = md_dark_onPrimary,
    primaryContainer = md_dark_primaryContainer,
    onPrimaryContainer = md_dark_onPrimaryContainer,
    secondary = md_dark_secondary,
    background = md_dark_background,
    surface = md_dark_surface,
    onSurface = md_dark_onSurface,
    surfaceVariant = md_dark_surfaceVariant,
    error = md_dark_error,
)

/** Whether the app draws dark: the Settings pick, or the phone's mode when it follows the phone. */
@Composable
fun isAppInDarkTheme(): Boolean = when (ThemePrefs.mode) {
    ThemePrefs.MODE_LIGHT -> false
    ThemePrefs.MODE_DARK -> true
    else -> isSystemInDarkTheme()
}

@Composable
fun OutgoTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val seed = ThemePrefs.color
    val dark = isAppInDarkTheme()
    darkPalette = dark
    val colorScheme = remember(context, seed, dark) {
        when {
            dark && seed != null -> seededDarkColorScheme(Color(seed)).withDarkSurfaces()
            dark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicDarkColorScheme(context).withDarkSurfaces()
            dark -> DarkColors.withDarkSurfaces()
            seed != null -> seededColorScheme(Color(seed))
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
            else -> LightColors
        }
    }
    MaterialTheme(colorScheme = colorScheme, typography = OutgoTypography) {
        // Text stops growing at 130%: past that the fixed-width rows (toggles, charts, headers)
        // can't fit it. Up to 130% the system's own (non-linear, API 34+) scaling is kept.
        val density = LocalDensity.current
        if (density.fontScale <= MaxFontScale) content()
        else CompositionLocalProvider(LocalDensity provides Density(density.density, MaxFontScale), content = content)
    }
}

private const val MaxFontScale = 1.3f

/**
 * A light scheme around the picked [seed]: the seed (darkened until white text reads on it) is
 * primary, and the other roles are it mixed toward white, black or gray.
 * ponytail: plain RGB mixing, not Material's HCT tonal palettes; switch to material-color-utilities
 * if the shades ever look off.
 */
private fun seededColorScheme(seed: Color): ColorScheme {
    var primary = seed
    while (primary.luminance() > 0.2f) primary = lerp(primary, Color.Black, 0.1f)
    val secondary = lerp(primary, Color(0xFF707070), 0.3f)
    fun tint(f: Float) = lerp(Color.White, primary, f)
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = lerp(primary, Color.White, 0.8f),
        onPrimaryContainer = lerp(primary, Color.Black, 0.6f),
        inversePrimary = lerp(primary, Color.White, 0.6f),
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = lerp(secondary, Color.White, 0.8f),
        onSecondaryContainer = lerp(secondary, Color.Black, 0.6f),
        tertiary = secondary,
        onTertiary = Color.White,
        tertiaryContainer = lerp(secondary, Color.White, 0.8f),
        onTertiaryContainer = lerp(secondary, Color.Black, 0.6f),
        background = tint(0.02f),
        onBackground = Color(0xFF1B1B1F),
        surface = tint(0.02f),
        onSurface = Color(0xFF1B1B1F),
        surfaceVariant = tint(0.12f),
        onSurfaceVariant = lerp(Color(0xFF45464F), primary, 0.15f),
        surfaceTint = primary,
        outline = lerp(Color(0xFF767680), primary, 0.15f),
        outlineVariant = lerp(Color(0xFFC6C6D0), primary, 0.1f),
        surfaceBright = tint(0.02f),
        surfaceDim = tint(0.14f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = tint(0.04f),
        surfaceContainer = tint(0.06f),
        surfaceContainerHigh = tint(0.08f),
        surfaceContainerHighest = tint(0.11f),
        error = md_light_error,
    )
}

/**
 * The dark twin of [seededColorScheme]: the seed (lightened until dark text reads on it) is
 * primary, the backgrounds are near-black with a trace of it.
 */
private fun seededDarkColorScheme(seed: Color): ColorScheme {
    var primary = seed
    while (primary.luminance() < 0.4f) primary = lerp(primary, Color.White, 0.1f)
    val secondary = lerp(primary, Color(0xFF909090), 0.3f)
    val base = Color(0xFF121316)
    fun tint(f: Float) = lerp(base, primary, f)
    return darkColorScheme(
        primary = primary,
        onPrimary = lerp(primary, Color.Black, 0.8f),
        primaryContainer = lerp(primary, base, 0.7f),
        onPrimaryContainer = lerp(primary, Color.White, 0.7f),
        inversePrimary = lerp(primary, Color.Black, 0.5f),
        secondary = secondary,
        onSecondary = lerp(secondary, Color.Black, 0.8f),
        secondaryContainer = lerp(secondary, base, 0.7f),
        onSecondaryContainer = lerp(secondary, Color.White, 0.7f),
        tertiary = secondary,
        onTertiary = lerp(secondary, Color.Black, 0.8f),
        tertiaryContainer = lerp(secondary, base, 0.7f),
        onTertiaryContainer = lerp(secondary, Color.White, 0.7f),
        onBackground = Color(0xFFE4E2E6),
        onSurface = Color(0xFFE4E2E6),
        onSurfaceVariant = lerp(Color(0xFFC6C5D0), primary, 0.15f),
        surfaceTint = primary,
        outline = lerp(Color(0xFF90909A), primary, 0.15f),
        outlineVariant = lerp(Color(0xFF46464F), primary, 0.1f),
        error = md_dark_error,
    )
}

/**
 * Every dark scheme (seeded, dynamic, static) gets the same backgrounds: a dark gray with a
 * trace of the theme color, lighter than Material's near-black, so the app reads softer.
 */
private fun ColorScheme.withDarkSurfaces(): ColorScheme {
    val base = Color(0xFF1E2024)
    fun tint(f: Float) = lerp(base, primary, f)
    return copy(
        background = tint(0.06f),
        surface = tint(0.06f),
        surfaceVariant = tint(0.2f),
        surfaceBright = tint(0.18f),
        surfaceDim = tint(0.06f),
        surfaceContainerLowest = lerp(base, Color.Black, 0.3f),
        surfaceContainerLow = tint(0.08f),
        surfaceContainer = tint(0.1f),
        surfaceContainerHigh = tint(0.13f),
        surfaceContainerHighest = tint(0.16f),
    )
}
