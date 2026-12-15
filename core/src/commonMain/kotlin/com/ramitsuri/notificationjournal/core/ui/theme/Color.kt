package com.ramitsuri.notificationjournal.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ramitsuri.notificationjournal.core.utils.isDarkMode

val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFF9E421B),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFF8B5E),
        onPrimaryContainer = Color(0xFF742500),
        secondary = Color(0xFF914567),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFD9FC6),
        onSecondaryContainer = Color(0xFF7A3253),
        tertiary = Color(0xFF286957),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFF77B7A1),
        onTertiaryContainer = Color(0xFF004838),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF93000A),
        background = Color(0xFFFFF8F6),
        onBackground = Color(0xFF231916),
        surface = Color(0xFFFFF8F6),
        surfaceDim = Color(0xFFE9D6D0),
        surfaceBright = Color(0xFFFFF8F6),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFF1EC),
        surfaceContainer = Color(0xFFFEEAE3),
        surfaceContainerHigh = Color(0xFFF8E4DE),
        surfaceContainerHighest = Color(0xFFF2DED8),
        onSurface = Color(0xFF231916),
        surfaceVariant = Color(0xFFFADCD2),
        onSurfaceVariant = Color(0xFF56423B),
        outline = Color(0xFF89726A),
        outlineVariant = Color(0xFFDDC1B7),
        inverseSurface = Color(0xFF392E2A),
        inverseOnSurface = Color(0xFFFFEDE7),
        inversePrimary = Color(0xFFFFB59A),
    )

val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFFFFB59A),
        onPrimary = Color(0xFF5B1B00),
        primaryContainer = Color(0xFFFF8B5E),
        onPrimaryContainer = Color(0xFF380D00),
        secondary = Color(0xFFFFB0CF),
        onSecondary = Color(0xFF591638),
        secondaryContainer = Color(0xFF752D4F),
        onSecondaryContainer = Color(0xFFFFD9E5),
        tertiary = Color(0xFF93D4BD),
        onTertiary = Color(0xFF00382B),
        tertiaryContainer = Color(0xFF286957),
        onTertiaryContainer = Color(0xFFBCFEE6),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF1A110E),
        onBackground = Color(0xFFF2DED8),
        surface = Color(0xFF1A110E),
        surfaceDim = Color(0xFF1A110E),
        surfaceBright = Color(0xFF423732),
        surfaceContainerLowest = Color(0xFF150C09),
        surfaceContainerLow = Color(0xFF231916),
        surfaceContainer = Color(0xFF281D1A),
        surfaceContainerHigh = Color(0xFF322824),
        surfaceContainerHighest = Color(0xFF3E322E),
        onSurface = Color(0xFFF2DED8),
        surfaceVariant = Color(0xFF56423B),
        onSurfaceVariant = Color(0xFFDDC1B7),
        outline = Color(0xFFA48B83),
        outlineVariant = Color(0xFF56423B),
        inverseSurface = Color(0xFFF2DED8),
        inverseOnSurface = Color(0xFF392E2A),
        inversePrimary = Color(0xFF9E421B),
    )

val ColorScheme.green: Color
    @Composable
    get() = if (isDarkMode()) Color(0xFF1D572C) else Color(0xFFACEEBB)

val ColorScheme.red: Color
    @Composable
    get() = if (isDarkMode()) Color(0xFF803030) else Color(0xFFFFC0C0)
