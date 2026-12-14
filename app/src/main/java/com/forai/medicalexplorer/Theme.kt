package com.forai.medicalexplorer

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

private fun hsl(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val r: Float
    val g: Float
    val b: Float
    when {
        h < 60f -> { r = c; g = x; b = 0f }
        h < 120f -> { r = x; g = c; b = 0f }
        h < 180f -> { r = 0f; g = c; b = x }
        h < 240f -> { r = 0f; g = x; b = c }
        h < 300f -> { r = x; g = 0f; b = c }
        else -> { r = c; g = 0f; b = x }
    }
    return Color(r + m, g + m, b + m)
}

/** Builds a full colour scheme from one hue. */
private fun buildScheme(hue: Float, sat: Float, dark: Boolean, amoled: Boolean): ColorScheme {
    val second = hue + 135f
    val third = hue + 255f
    fun c(h: Float, s: Float, l: Float): Color = hsl(h, s * sat, l)

    if (!dark) {
        return lightColorScheme(
            primary = c(hue, 0.55f, 0.32f),
            onPrimary = Color.White,
            primaryContainer = c(hue, 0.38f, 0.89f),
            onPrimaryContainer = c(hue, 0.60f, 0.15f),
            secondary = c(second, 0.28f, 0.38f),
            onSecondary = Color.White,
            secondaryContainer = c(second, 0.30f, 0.90f),
            onSecondaryContainer = c(second, 0.45f, 0.17f),
            tertiary = c(third, 0.30f, 0.38f),
            onTertiary = Color.White,
            tertiaryContainer = c(third, 0.32f, 0.90f),
            onTertiaryContainer = c(third, 0.45f, 0.17f),
            background = c(hue, 0.20f, 0.97f),
            onBackground = c(hue, 0.16f, 0.12f),
            surface = c(hue, 0.20f, 0.97f),
            onSurface = c(hue, 0.16f, 0.12f),
            surfaceVariant = c(hue, 0.18f, 0.91f),
            onSurfaceVariant = c(hue, 0.14f, 0.30f),
            outline = c(hue, 0.10f, 0.48f),
            outlineVariant = c(hue, 0.14f, 0.84f),
            error = Color(0xFFB3261E),
            onError = Color.White,
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B),
            surfaceBright = c(hue, 0.20f, 0.98f),
            surfaceDim = c(hue, 0.16f, 0.88f),
            surfaceContainerLowest = c(hue, 0.20f, 0.995f),
            surfaceContainerLow = c(hue, 0.20f, 0.96f),
            surfaceContainer = c(hue, 0.18f, 0.94f),
            surfaceContainerHigh = c(hue, 0.18f, 0.92f),
            surfaceContainerHighest = c(hue, 0.18f, 0.90f)
        )
    }

    fun d(l: Float): Float = if (amoled) l * 0.5f else l
    val base = if (amoled) Color.Black else c(hue, 0.18f, 0.08f)
    return darkColorScheme(
        primary = c(hue, 0.50f, 0.74f),
        onPrimary = c(hue, 0.70f, 0.14f),
        primaryContainer = c(hue, 0.28f, 0.22f),
        onPrimaryContainer = c(hue, 0.45f, 0.90f),
        secondary = c(second, 0.32f, 0.76f),
        onSecondary = c(second, 0.50f, 0.14f),
        secondaryContainer = c(second, 0.20f, 0.22f),
        onSecondaryContainer = c(second, 0.40f, 0.90f),
        tertiary = c(third, 0.34f, 0.76f),
        onTertiary = c(third, 0.50f, 0.14f),
        tertiaryContainer = c(third, 0.20f, 0.22f),
        onTertiaryContainer = c(third, 0.40f, 0.90f),
        background = base,
        onBackground = c(hue, 0.12f, 0.90f),
        surface = base,
        onSurface = c(hue, 0.12f, 0.90f),
        surfaceVariant = c(hue, 0.14f, d(0.18f)),
        onSurfaceVariant = c(hue, 0.12f, 0.76f),
        outline = c(hue, 0.08f, 0.56f),
        outlineVariant = c(hue, 0.10f, d(0.27f)),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        surfaceBright = c(hue, 0.14f, d(0.24f)),
        surfaceDim = base,
        surfaceContainerLowest = if (amoled) Color.Black else c(hue, 0.18f, 0.06f),
        surfaceContainerLow = c(hue, 0.18f, d(0.10f)),
        surfaceContainer = c(hue, 0.16f, d(0.12f)),
        surfaceContainerHigh = c(hue, 0.16f, d(0.15f)),
        surfaceContainerHighest = c(hue, 0.16f, d(0.18f))
    )
}

private fun schemeFor(context: Context, settings: AppSettings, dark: Boolean): ColorScheme {
    if (settings.paletteId == Palettes.DYNAMIC_ID && Build.VERSION.SDK_INT >= 31) {
        val base = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return if (dark && settings.amoled) {
            base.copy(background = Color.Black, surface = Color.Black)
        } else {
            base
        }
    }
    val palette = Palettes.find(settings.paletteId)
    return buildScheme(palette.hue, palette.saturation, dark, dark && settings.amoled)
}

/** The main colour of a palette, used for the swatches in Settings. */
fun paletteSwatch(palette: Palette, dark: Boolean): Color =
    buildScheme(palette.hue, palette.saturation, dark, false).primary

fun dynamicSwatch(context: Context, dark: Boolean): Color =
    if (Build.VERSION.SDK_INT >= 31) {
        (if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)).primary
    } else {
        Color.Gray
    }

@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun MedicalExplorerTheme(
    settings: AppSettings,
    dark: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scheme = remember(settings.paletteId, settings.amoled, dark) {
        schemeFor(context, settings, dark)
    }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * settings.fontFactor)
    ) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = AppShapes,
            content = content
        )
    }
}
