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
    val iconBg: Color,
    val fgColor: Color,
)

val TAG_BASE_HUES =
    listOf(
        16f,
        338f,
        158f,
        28f,
        245f,
        44f,
        62f,
        300f,
        52f,
        128f,
        200f,
        274f,
        102f,
        36f,
        218f,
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

fun resolveTagPalette(
    tagValue: String,
    orderedTags: List<Tag>,
    seedPrimaryColor: Color,
    isDarkMode: Boolean,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    surfaceContainerHighest: Color,
    onSurface: Color,
): TagPalette {
    if (Tag.isNoTag(tagValue)) {
        return TagPalette(
            containerBg = secondaryContainer,
            iconBg = secondaryContainer,
            fgColor = onSecondaryContainer,
        )
    }

    val index = orderedTags.indexOfFirst { it.value == tagValue }
    if (index < 0) {
        return TagPalette(
            containerBg = surfaceContainerHighest,
            iconBg = surfaceContainerHighest,
            fgColor = onSurface,
        )
    }

    val baseHue = TAG_BASE_HUES[index % 15]
    val seedHue = extractHue(seedPrimaryColor)
    val diff = ((seedHue - baseHue + 540f) % 360f) - 180f
    val h = (baseHue + diff * 0.28f + 360f) % 360f

    return if (isDarkMode) {
        TagPalette(
            containerBg = colorFromHsl(h, 0.36f, 0.22f),
            iconBg = colorFromHsl(h, 0.55f, 0.30f),
            fgColor = colorFromHsl(h, 0.82f, 0.86f),
        )
    } else {
        TagPalette(
            containerBg = colorFromHsl(h, 0.60f, 0.88f),
            iconBg = colorFromHsl(h, 0.58f, 0.78f),
            fgColor = colorFromHsl(h, 0.65f, 0.20f),
        )
    }
}

fun resolveTagPalette(
    tagValue: String,
    orderedTags: List<Tag>,
    seedPrimaryColor: Color,
    isDarkMode: Boolean,
    colorScheme: ColorScheme,
): TagPalette =
    resolveTagPalette(
        tagValue = tagValue,
        orderedTags = orderedTags,
        seedPrimaryColor = seedPrimaryColor,
        isDarkMode = isDarkMode,
        secondaryContainer = colorScheme.secondaryContainer,
        onSecondaryContainer = colorScheme.onSecondaryContainer,
        surfaceContainerHighest = colorScheme.surfaceContainerHighest,
        onSurface = colorScheme.onSurface,
    )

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

@Composable
fun tagPalette(
    tagValue: String,
    orderedTags: List<Tag>,
    colorScheme: ColorScheme = MaterialTheme.colorScheme,
    isDark: Boolean = isDarkMode(),
): TagPalette =
    resolveTagPalette(
        tagValue = tagValue,
        orderedTags = orderedTags,
        seedPrimaryColor = colorScheme.primary,
        isDarkMode = isDark,
        colorScheme = colorScheme,
    )
