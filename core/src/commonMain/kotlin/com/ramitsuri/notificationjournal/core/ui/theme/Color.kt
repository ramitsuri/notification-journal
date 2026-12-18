package com.ramitsuri.notificationjournal.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ramitsuri.notificationjournal.core.utils.isDarkMode

val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFF555C8C),
        onPrimary = Color(0xFFFAF8FF),
        primaryContainer = Color(0xFFC0C6FD),
        onPrimaryContainer = Color(0xFF383E6D),
        secondary = Color(0xFF9F3B65),
        onSecondary = Color(0xFFFFF7F7),
        secondaryContainer = Color(0xFFFFD9E3),
        onSecondaryContainer = Color(0xFF8E2D58),
        tertiary = Color(0xFF136C50),
        onTertiary = Color(0xFFE5FFF0),
        tertiaryContainer = Color(0xFFAEFFDA),
        onTertiaryContainer = Color(0xFF05654A),
        error = Color(0xFFA8364B),
        onError = Color(0xFFFFF7F7),
        errorContainer = Color(0xFFF97386),
        onErrorContainer = Color(0xFF6E0523),
        background = Color(0xFFFBF8FE),
        onBackground = Color(0xFF31323B),
        surface = Color(0xFFFBF8FE),
        surfaceDim = Color(0xFFDAD9E4),
        surfaceBright = Color(0xFFFBF8FE),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5F2FB),
        surfaceContainer = Color(0xFFEFEDF6),
        surfaceContainerHigh = Color(0xFFE9E7F1),
        surfaceContainerHighest = Color(0xFFE3E1ED),
        onSurface = Color(0xFF31323B),
        surfaceVariant = Color(0xFFE3E1ED),
        onSurfaceVariant = Color(0xFF5E5E68),
        outline = Color(0xFF7A7A84),
        outlineVariant = Color(0xFFB2B1BC),
        inverseSurface = Color(0xFF0E0E12),
        inverseOnSurface = Color(0xFF9E9CA2),
        inversePrimary = Color(0xFFC0C6FD),
    )

val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFFC0C4EE),
        onPrimary = Color(0xFF393E61),
        primaryContainer = Color(0xFF4B5074),
        onPrimaryContainer = Color(0xFFE0E1FF),
        secondary = Color(0xFFFFB0CA),
        onSecondary = Color(0xFF771A46),
        secondaryContainer = Color(0xFF711441),
        onSecondaryContainer = Color(0xFFFFA5C4),
        tertiary = Color(0xFFE7FFF1),
        onTertiary = Color(0xFF136C50),
        tertiaryContainer = Color(0xFFABFCD8),
        onTertiaryContainer = Color(0xFF016348),
        error = Color(0xFFF97386),
        onError = Color(0xFF490013),
        errorContainer = Color(0xFF871C34),
        onErrorContainer = Color(0xFFFF97A3),
        background = Color(0xFF0E0E12),
        onBackground = Color(0xFFE6E4F0),
        surface = Color(0xFF0E0E12),
        surfaceDim = Color(0xFF0E0E12),
        surfaceBright = Color(0xFF2B2B34),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF131318),
        surfaceContainer = Color(0xFF191920),
        surfaceContainerHigh = Color(0xFF1F1F26),
        surfaceContainerHighest = Color(0xFF24252E),
        onSurface = Color(0xFFE6E4F0),
        surfaceVariant = Color(0xFF24252E),
        onSurfaceVariant = Color(0xFFABAAB5),
        outline = Color(0xFF75747F),
        outlineVariant = Color(0xFF474750),
        inverseSurface = Color(0xFFFBF8FE),
        inverseOnSurface = Color(0xFF55545A),
        inversePrimary = Color(0xFF585C82),
    )

val ColorScheme.green: Color
    @Composable
    get() = if (isDarkMode()) Color(0xFF1D572C) else Color(0xFFACEEBB)

val ColorScheme.red: Color
    @Composable
    get() = if (isDarkMode()) Color(0xFF803030) else Color(0xFFFFC0C0)
