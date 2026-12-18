package com.ramitsuri.notificationjournal.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.utils.isDarkMode
import kotlin.math.abs

@Immutable
data class TagPalette(
    val containerBg: Color,
    val containerNested: Color,
    val selectedBg: Color,
    val iconBg: Color,
    val dock: Color,
    val fgColor: Color,
    val accent: Color,
    val onAccent: Color,
)

val TAG_BASE_HUES =
    listOf(
        222f,
        342f,
        150f,
        30f,
        246f,
        102f,
        54f,
        294f,
        78f,
        126f,
        198f,
        270f,
        174f,
        6f,
        318f,
    )

fun extractHue(color: Color): Float {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, maxOf(g, b))
    val min = minOf(r, minOf(g, b))
    val delta = max - min
    if (delta < 0.00001f) {
        return 18f
    }
    val rawHue =
        when {
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
    return (rawHue + 360f) % 360f
}

fun extractLightness(color: Color): Float {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, maxOf(g, b))
    val min = minOf(r, minOf(g, b))
    return (max + min) / 2f
}

fun deriveNestedContainerColor(
    container: Color,
    isDark: Boolean,
): Color {
    val r = container.red
    val g = container.green
    val b = container.blue
    val max = maxOf(r, maxOf(g, b))
    val min = minOf(r, minOf(g, b))
    val delta = max - min
    val l = (max + min) / 2f
    val s =
        if (delta < 0.00001f) {
            0f
        } else {
            delta / (1f - abs(2f * l - 1f))
        }
    val h = extractHue(container)
    val steppedL = if (isDark) (l - 0.07f).coerceAtLeast(0.08f) else (l + 0.07f).coerceAtMost(0.97f)
    return colorFromHsl(h, s, steppedL, container.alpha)
}

fun colorFromHsl(
    hue: Float,
    saturation: Float,
    lightness: Float,
    alpha: Float = 1f,
): Color {
    val h = (hue % 360f + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)

    val c = (1f - abs(2f * l - 1f)) * s
    val hPrime = h / 60f
    val x = c * (1f - abs((hPrime % 2f) - 1f))
    val m = l - c / 2f

    val (rPrime, gPrime, bPrime) =
        when {
            hPrime < 1f -> Triple(c, x, 0f)
            hPrime < 2f -> Triple(x, c, 0f)
            hPrime < 3f -> Triple(0f, c, x)
            hPrime < 4f -> Triple(0f, x, c)
            hPrime < 5f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

    return Color(
        red = (rPrime + m).coerceIn(0f, 1f),
        green = (gPrime + m).coerceIn(0f, 1f),
        blue = (bPrime + m).coerceIn(0f, 1f),
        alpha = alpha.coerceIn(0f, 1f),
    )
}

fun neutralEditorPalette(colorScheme: ColorScheme): TagPalette =
    TagPalette(
        containerBg = colorScheme.surface,
        containerNested = colorScheme.surfaceContainerHigh,
        selectedBg = colorScheme.surfaceContainerHighest,
        iconBg = colorScheme.surfaceContainerHigh,
        dock = colorScheme.surfaceContainerLow,
        fgColor = colorScheme.onSurface,
        accent = colorScheme.primary,
        onAccent = colorScheme.onPrimary,
    )

fun TagPalette.toColorScheme(base: ColorScheme): ColorScheme =
    base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = selectedBg,
        onPrimaryContainer = fgColor,
        secondaryContainer = containerNested,
        onSecondaryContainer = fgColor,
        tertiaryContainer = selectedBg,
        onTertiaryContainer = fgColor,
        surface = containerBg,
        surfaceContainerLowest = containerNested,
        surfaceContainerLow = containerBg,
        surfaceContainer = containerNested,
        surfaceContainerHigh = containerBg,
        surfaceContainerHighest = selectedBg,
        onSurface = fgColor,
        onSurfaceVariant = fgColor.copy(alpha = 0.78f),
        outline = accent,
        outlineVariant = fgColor.copy(alpha = 0.25f),
    )

fun resolveTagPalette(
    tagValue: String,
    orderedTags: List<Tag>,
    seedPrimaryColor: Color,
    isDarkMode: Boolean,
    colorScheme: ColorScheme,
): TagPalette {
    if (Tag.isNoTag(tagValue)) {
        return TagPalette(
            containerBg = colorScheme.secondaryContainer,
            containerNested = colorScheme.secondaryContainer,
            selectedBg = colorScheme.secondaryContainer,
            iconBg = colorScheme.secondaryContainer,
            dock = colorScheme.surfaceContainerLow,
            fgColor = colorScheme.onSecondaryContainer,
            accent = colorScheme.primary,
            onAccent = colorScheme.onPrimary,
        )
    }

    val index = orderedTags.indexOfFirst { it.value == tagValue }
    if (index < 0) {
        return TagPalette(
            containerBg = colorScheme.surfaceContainerHighest,
            containerNested = colorScheme.surfaceContainerHigh,
            selectedBg = colorScheme.surfaceContainerHighest,
            iconBg = colorScheme.surfaceContainerHighest,
            dock = colorScheme.surfaceContainerLow,
            fgColor = colorScheme.onSurface,
            accent = colorScheme.primary,
            onAccent = colorScheme.onPrimary,
        )
    }

    val modIndex = index % TAG_BASE_HUES.size
    val baseHue = TAG_BASE_HUES[modIndex]
    val seedHue = extractHue(seedPrimaryColor)
    val diff = ((seedHue - baseHue + 540f) % 360f) - 180f
    val h = (baseHue + diff * 0.10f + 360f) % 360f

    val satBoost = if (modIndex % 2 == 1) 0.08f else 0f
    val lightStep = if (modIndex % 2 == 1) 0.02f else 0f

    return if (isDarkMode) {
        TagPalette(
            containerBg = colorFromHsl(h, 0.38f + satBoost, 0.21f + lightStep),
            containerNested = colorFromHsl(h, 0.48f, 0.29f),
            selectedBg = colorFromHsl(h, 0.56f, 0.32f),
            iconBg = colorFromHsl(h, 0.56f + satBoost, 0.29f + lightStep),
            dock = colorFromHsl(h, 0.32f, 0.14f),
            fgColor = colorFromHsl(h, 0.84f, 0.87f),
            accent = colorFromHsl(h, 0.82f, 0.78f),
            onAccent = colorFromHsl(h, 0.65f, 0.14f),
        )
    } else {
        TagPalette(
            containerBg = colorFromHsl(h, 0.62f + satBoost, 0.88f - lightStep),
            containerNested = colorFromHsl(h, 0.70f, 0.94f),
            selectedBg = colorFromHsl(h, 0.72f, 0.83f),
            iconBg = colorFromHsl(h, 0.60f + satBoost, 0.78f - lightStep),
            dock = colorFromHsl(h, 0.45f, 0.81f),
            fgColor = colorFromHsl(h, 0.68f, 0.20f),
            accent = colorFromHsl(h, 0.64f, 0.38f),
            onAccent = Color(0xFFFFF7F7),
        )
    }
}

@Composable
fun rememberTagPalette(
    tagValue: String,
    orderedTags: List<Tag>,
    colorScheme: ColorScheme = MaterialTheme.colorScheme,
    isDark: Boolean = isDarkMode(),
): TagPalette =
    remember(tagValue, orderedTags, colorScheme, isDark) {
        resolveTagPalette(
            tagValue = tagValue,
            orderedTags = orderedTags,
            seedPrimaryColor = colorScheme.primary,
            isDarkMode = isDark,
            colorScheme = colorScheme,
        )
    }
