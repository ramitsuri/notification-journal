package com.ramitsuri.notificationjournal.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeTest {
    @Test
    fun testLightColorSchemeTokens() {
        assertEquals(Color(0xFF555C8C), LightColorScheme.primary)
        assertEquals(Color(0xFFFAF8FF), LightColorScheme.onPrimary)
        assertEquals(Color(0xFFC0C6FD), LightColorScheme.primaryContainer)
        assertEquals(Color(0xFF383E6D), LightColorScheme.onPrimaryContainer)
        assertEquals(Color(0xFF9F3B65), LightColorScheme.secondary)
        assertEquals(Color(0xFFFFF7F7), LightColorScheme.onSecondary)
        assertEquals(Color(0xFFFFD9E3), LightColorScheme.secondaryContainer)
        assertEquals(Color(0xFF8E2D58), LightColorScheme.onSecondaryContainer)
        assertEquals(Color(0xFF136C50), LightColorScheme.tertiary)
        assertEquals(Color(0xFFE5FFF0), LightColorScheme.onTertiary)
        assertEquals(Color(0xFFAEFFDA), LightColorScheme.tertiaryContainer)
        assertEquals(Color(0xFF05654A), LightColorScheme.onTertiaryContainer)
        assertEquals(Color(0xFFA8364B), LightColorScheme.error)
        assertEquals(Color(0xFFFFF7F7), LightColorScheme.onError)
        assertEquals(Color(0xFFF97386), LightColorScheme.errorContainer)
        assertEquals(Color(0xFF6E0523), LightColorScheme.onErrorContainer)
        assertEquals(Color(0xFFFBF8FE), LightColorScheme.background)
        assertEquals(Color(0xFF31323B), LightColorScheme.onBackground)
        assertEquals(Color(0xFFFBF8FE), LightColorScheme.surface)
        assertEquals(Color(0xFFDAD9E4), LightColorScheme.surfaceDim)
        assertEquals(Color(0xFFFBF8FE), LightColorScheme.surfaceBright)
        assertEquals(Color(0xFFFFFFFF), LightColorScheme.surfaceContainerLowest)
        assertEquals(Color(0xFFF5F2FB), LightColorScheme.surfaceContainerLow)
        assertEquals(Color(0xFFEFEDF6), LightColorScheme.surfaceContainer)
        assertEquals(Color(0xFFE9E7F1), LightColorScheme.surfaceContainerHigh)
        assertEquals(Color(0xFFE3E1ED), LightColorScheme.surfaceContainerHighest)
        assertEquals(Color(0xFF31323B), LightColorScheme.onSurface)
        assertEquals(Color(0xFFE3E1ED), LightColorScheme.surfaceVariant)
        assertEquals(Color(0xFF5E5E68), LightColorScheme.onSurfaceVariant)
        assertEquals(Color(0xFF7A7A84), LightColorScheme.outline)
        assertEquals(Color(0xFFB2B1BC), LightColorScheme.outlineVariant)
        assertEquals(Color(0xFF0E0E12), LightColorScheme.inverseSurface)
        assertEquals(Color(0xFF9E9CA2), LightColorScheme.inverseOnSurface)
        assertEquals(Color(0xFFC0C6FD), LightColorScheme.inversePrimary)
    }

    @Test
    fun testDarkColorSchemeTokens() {
        assertEquals(Color(0xFFC0C4EE), DarkColorScheme.primary)
        assertEquals(Color(0xFF393E61), DarkColorScheme.onPrimary)
        assertEquals(Color(0xFF4B5074), DarkColorScheme.primaryContainer)
        assertEquals(Color(0xFFE0E1FF), DarkColorScheme.onPrimaryContainer)
        assertEquals(Color(0xFFFFB0CA), DarkColorScheme.secondary)
        assertEquals(Color(0xFF771A46), DarkColorScheme.onSecondary)
        assertEquals(Color(0xFF711441), DarkColorScheme.secondaryContainer)
        assertEquals(Color(0xFFFFA5C4), DarkColorScheme.onSecondaryContainer)
        assertEquals(Color(0xFFE7FFF1), DarkColorScheme.tertiary)
        assertEquals(Color(0xFF136C50), DarkColorScheme.onTertiary)
        assertEquals(Color(0xFFABFCD8), DarkColorScheme.tertiaryContainer)
        assertEquals(Color(0xFF016348), DarkColorScheme.onTertiaryContainer)
        assertEquals(Color(0xFFF97386), DarkColorScheme.error)
        assertEquals(Color(0xFF490013), DarkColorScheme.onError)
        assertEquals(Color(0xFF871C34), DarkColorScheme.errorContainer)
        assertEquals(Color(0xFFFF97A3), DarkColorScheme.onErrorContainer)
        assertEquals(Color(0xFF0E0E12), DarkColorScheme.background)
        assertEquals(Color(0xFFE6E4F0), DarkColorScheme.onBackground)
        assertEquals(Color(0xFF0E0E12), DarkColorScheme.surface)
        assertEquals(Color(0xFF0E0E12), DarkColorScheme.surfaceDim)
        assertEquals(Color(0xFF2B2B34), DarkColorScheme.surfaceBright)
        assertEquals(Color(0xFF000000), DarkColorScheme.surfaceContainerLowest)
        assertEquals(Color(0xFF131318), DarkColorScheme.surfaceContainerLow)
        assertEquals(Color(0xFF191920), DarkColorScheme.surfaceContainer)
        assertEquals(Color(0xFF1F1F26), DarkColorScheme.surfaceContainerHigh)
        assertEquals(Color(0xFF24252E), DarkColorScheme.surfaceContainerHighest)
        assertEquals(Color(0xFFE6E4F0), DarkColorScheme.onSurface)
        assertEquals(Color(0xFF24252E), DarkColorScheme.surfaceVariant)
        assertEquals(Color(0xFFABAAB5), DarkColorScheme.onSurfaceVariant)
        assertEquals(Color(0xFF75747F), DarkColorScheme.outline)
        assertEquals(Color(0xFF474750), DarkColorScheme.outlineVariant)
        assertEquals(Color(0xFFFBF8FE), DarkColorScheme.inverseSurface)
        assertEquals(Color(0xFF55545A), DarkColorScheme.inverseOnSurface)
        assertEquals(Color(0xFF585C82), DarkColorScheme.inversePrimary)
    }

    @Test
    fun testSpacingTokens() {
        assertEquals(4.dp, Spacing.gutterXs)
        assertEquals(8.dp, Spacing.gutterSm)
        assertEquals(12.dp, Spacing.gutterMd)
        assertEquals(16.dp, Spacing.gutterLg)
        assertEquals(20.dp, Spacing.gutterXl)
        assertEquals(24.dp, Spacing.section)
        assertEquals(16.dp, Spacing.pageMargin)
    }

    @Test
    fun testMotionTokens() {
        assertEquals(150, Motion.stateChangeDurationMs)
        assertEquals(280, Motion.surfaceEnterDurationMs)
        assertEquals(180, Motion.surfaceExitDurationMs)
    }
}
