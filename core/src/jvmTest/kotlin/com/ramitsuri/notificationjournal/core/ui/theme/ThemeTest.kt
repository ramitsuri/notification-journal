package com.ramitsuri.notificationjournal.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeTest {
    @Test
    fun testLightColorSchemeTokens() {
        assertEquals(Color(0xFF9E421B), LightColorScheme.primary)
        assertEquals(Color(0xFFFFFFFF), LightColorScheme.onPrimary)
        assertEquals(Color(0xFFFF8B5E), LightColorScheme.primaryContainer)
        assertEquals(Color(0xFF742500), LightColorScheme.onPrimaryContainer)
        assertEquals(Color(0xFF914567), LightColorScheme.secondary)
        assertEquals(Color(0xFFFFFFFF), LightColorScheme.onSecondary)
        assertEquals(Color(0xFFFD9FC6), LightColorScheme.secondaryContainer)
        assertEquals(Color(0xFF7A3253), LightColorScheme.onSecondaryContainer)
        assertEquals(Color(0xFF286957), LightColorScheme.tertiary)
        assertEquals(Color(0xFFFFFFFF), LightColorScheme.onTertiary)
        assertEquals(Color(0xFF77B7A1), LightColorScheme.tertiaryContainer)
        assertEquals(Color(0xFF004838), LightColorScheme.onTertiaryContainer)
        assertEquals(Color(0xFFBA1A1A), LightColorScheme.error)
        assertEquals(Color(0xFFFFFFFF), LightColorScheme.onError)
        assertEquals(Color(0xFFFFDAD6), LightColorScheme.errorContainer)
        assertEquals(Color(0xFF93000A), LightColorScheme.onErrorContainer)
        assertEquals(Color(0xFFFFF8F6), LightColorScheme.background)
        assertEquals(Color(0xFF231916), LightColorScheme.onBackground)
        assertEquals(Color(0xFFFFF8F6), LightColorScheme.surface)
        assertEquals(Color(0xFFE9D6D0), LightColorScheme.surfaceDim)
        assertEquals(Color(0xFFFFF8F6), LightColorScheme.surfaceBright)
        assertEquals(Color(0xFFFFFFFF), LightColorScheme.surfaceContainerLowest)
        assertEquals(Color(0xFFFFF1EC), LightColorScheme.surfaceContainerLow)
        assertEquals(Color(0xFFFEEAE3), LightColorScheme.surfaceContainer)
        assertEquals(Color(0xFFF8E4DE), LightColorScheme.surfaceContainerHigh)
        assertEquals(Color(0xFFF2DED8), LightColorScheme.surfaceContainerHighest)
        assertEquals(Color(0xFF231916), LightColorScheme.onSurface)
        assertEquals(Color(0xFFFADCD2), LightColorScheme.surfaceVariant)
        assertEquals(Color(0xFF56423B), LightColorScheme.onSurfaceVariant)
        assertEquals(Color(0xFF89726A), LightColorScheme.outline)
        assertEquals(Color(0xFFDDC1B7), LightColorScheme.outlineVariant)
        assertEquals(Color(0xFF392E2A), LightColorScheme.inverseSurface)
        assertEquals(Color(0xFFFFEDE7), LightColorScheme.inverseOnSurface)
        assertEquals(Color(0xFFFFB59A), LightColorScheme.inversePrimary)
    }

    @Test
    fun testDarkColorSchemeTokens() {
        assertEquals(Color(0xFFFFB59A), DarkColorScheme.primary)
        assertEquals(Color(0xFF5B1B00), DarkColorScheme.onPrimary)
        assertEquals(Color(0xFFFF8B5E), DarkColorScheme.primaryContainer)
        assertEquals(Color(0xFF380D00), DarkColorScheme.onPrimaryContainer)
        assertEquals(Color(0xFFFFB0CF), DarkColorScheme.secondary)
        assertEquals(Color(0xFF591638), DarkColorScheme.onSecondary)
        assertEquals(Color(0xFF752D4F), DarkColorScheme.secondaryContainer)
        assertEquals(Color(0xFFFFD9E5), DarkColorScheme.onSecondaryContainer)
        assertEquals(Color(0xFF93D4BD), DarkColorScheme.tertiary)
        assertEquals(Color(0xFF00382B), DarkColorScheme.onTertiary)
        assertEquals(Color(0xFF286957), DarkColorScheme.tertiaryContainer)
        assertEquals(Color(0xFFBCFEE6), DarkColorScheme.onTertiaryContainer)
        assertEquals(Color(0xFFFFB4AB), DarkColorScheme.error)
        assertEquals(Color(0xFF690005), DarkColorScheme.onError)
        assertEquals(Color(0xFF93000A), DarkColorScheme.errorContainer)
        assertEquals(Color(0xFFFFDAD6), DarkColorScheme.onErrorContainer)
        assertEquals(Color(0xFF1A110E), DarkColorScheme.background)
        assertEquals(Color(0xFFF2DED8), DarkColorScheme.onBackground)
        assertEquals(Color(0xFF1A110E), DarkColorScheme.surface)
        assertEquals(Color(0xFF1A110E), DarkColorScheme.surfaceDim)
        assertEquals(Color(0xFF423732), DarkColorScheme.surfaceBright)
        assertEquals(Color(0xFF150C09), DarkColorScheme.surfaceContainerLowest)
        assertEquals(Color(0xFF231916), DarkColorScheme.surfaceContainerLow)
        assertEquals(Color(0xFF281D1A), DarkColorScheme.surfaceContainer)
        assertEquals(Color(0xFF322824), DarkColorScheme.surfaceContainerHigh)
        assertEquals(Color(0xFF3E322E), DarkColorScheme.surfaceContainerHighest)
        assertEquals(Color(0xFFF2DED8), DarkColorScheme.onSurface)
        assertEquals(Color(0xFF56423B), DarkColorScheme.surfaceVariant)
        assertEquals(Color(0xFFDDC1B7), DarkColorScheme.onSurfaceVariant)
        assertEquals(Color(0xFFA48B83), DarkColorScheme.outline)
        assertEquals(Color(0xFF56423B), DarkColorScheme.outlineVariant)
        assertEquals(Color(0xFFF2DED8), DarkColorScheme.inverseSurface)
        assertEquals(Color(0xFF392E2A), DarkColorScheme.inverseOnSurface)
        assertEquals(Color(0xFF9E421B), DarkColorScheme.inversePrimary)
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
