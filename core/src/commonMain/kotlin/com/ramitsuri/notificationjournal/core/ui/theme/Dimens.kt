package com.ramitsuri.notificationjournal.core.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val gutterXs: Dp = 4.dp
val gutterSm: Dp = 8.dp
val gutterMd: Dp = 12.dp
val gutterLg: Dp = 16.dp
val gutterXl: Dp = 20.dp
val section: Dp = 24.dp
val pageMargin: Dp = 16.dp

object Spacing {
    val gutterXs: Dp = com.ramitsuri.notificationjournal.core.ui.theme.gutterXs
    val gutterSm: Dp = com.ramitsuri.notificationjournal.core.ui.theme.gutterSm
    val gutterMd: Dp = com.ramitsuri.notificationjournal.core.ui.theme.gutterMd
    val gutterLg: Dp = com.ramitsuri.notificationjournal.core.ui.theme.gutterLg
    val gutterXl: Dp = com.ramitsuri.notificationjournal.core.ui.theme.gutterXl
    val section: Dp = com.ramitsuri.notificationjournal.core.ui.theme.section
    val pageMargin: Dp = com.ramitsuri.notificationjournal.core.ui.theme.pageMargin
}

object Motion {
    val stateChangeEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    val stateChangeDurationMs = 150

    fun <T> stateChange() = tween<T>(durationMillis = stateChangeDurationMs, easing = stateChangeEasing)

    val surfaceEnterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val surfaceEnterDurationMs = 280

    fun <T> surfaceEnter() = tween<T>(durationMillis = surfaceEnterDurationMs, easing = surfaceEnterEasing)

    val surfaceExitEasing = CubicBezierEasing(0.3f, 0f, 1f, 1f)
    val surfaceExitDurationMs = 180

    fun <T> surfaceExit() = tween<T>(durationMillis = surfaceExitDurationMs, easing = surfaceExitEasing)
}
