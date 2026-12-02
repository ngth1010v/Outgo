package app.outgo.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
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
import app.outgo.util.ThemePrefs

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

@Composable
fun OutgoTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val seed = ThemePrefs.color
    val colorScheme = remember(context, seed) {
        when {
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
