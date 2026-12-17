package com.ramitsuri.notificationjournal

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.compose.LifecycleResumeEffect
import co.touchlab.kermit.Logger
import com.ramitsuri.notificationjournal.core.di.DesktopGraph
import com.ramitsuri.notificationjournal.core.model.WindowSize
import com.ramitsuri.notificationjournal.core.ui.nav.NavGraph
import com.ramitsuri.notificationjournal.core.ui.nav.Navigator
import com.ramitsuri.notificationjournal.core.ui.theme.NotificationJournalTheme
import com.ramitsuri.notificationjournal.core.utils.Constants
import com.ramitsuri.notificationjournal.core.utils.PrefManager
import com.ramitsuri.notificationjournal.server.module
import dev.zacsweers.metro.createGraph
import io.ktor.server.application.Application
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import java.awt.Desktop
import java.awt.desktop.AppForegroundEvent
import java.awt.desktop.AppForegroundListener
import com.ramitsuri.notificationjournal.core.model.WindowPosition as AppWindowPosition

fun main() {
    val graph = createGraph<DesktopGraph>()
    graph.initLogger()

    try {
        embeddedServer(Netty, port = Constants.DATA_HOST_PORT, module = Application::module).start(wait = false)
        Logger.withTag("DesktopMain").i { "Netty server started on port ${Constants.DATA_HOST_PORT}" }
    } catch (e: Exception) {
        Logger.withTag("DesktopMain").e(e) { "Failed to start Netty server" }
    }

    // This is not called automatically when the app first starts
    graph.lifecycleCoordinator.onAppStart()

    application {
        var sizeIncreasedLastTime by remember { mutableStateOf(false) }

        val windowState =
            rememberWindowState(
                size = getWindowSize(graph.prefManager),
                position = getWindowPosition(graph.prefManager),
            )
        val coroutineScope = rememberCoroutineScope()
        val navigator =
            remember {
                Navigator(
                    repository = graph.repository,
                    scope = coroutineScope,
                )
            }

        LaunchedEffect(Unit) {
            Desktop.getDesktop().addAppEventListener(
                object : AppForegroundListener {
                    override fun appRaisedToForeground(e: AppForegroundEvent?) {
                        graph.lifecycleCoordinator.onAppStart()
                    }

                    override fun appMovedToBackground(e: AppForegroundEvent?) {
                        graph.lifecycleCoordinator.onAppStop()
                    }
                },
            )
        }
        Window(
            onCloseRequest = ::exitApplication,
            title = "Journal",
            state = windowState,
            undecorated = true,
            transparent = true,
        ) {
            WindowDraggableArea {
                NotificationJournalTheme {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        NavGraph(
                            navigator = navigator,
                            isDesktop = graph.isDesktop,
                            navFactories = graph,
                        )
                    }
                }
            }
            LaunchedEffect(windowState) {
                snapshotFlow { windowState.size }
                    .distinctUntilChanged()
                    .debounce(300L)
                    .onEach { setWindowSize(graph.prefManager, it) }
                    .launchIn(this)

                snapshotFlow { windowState.position }
                    .filter { it.isSpecified }
                    .distinctUntilChanged()
                    .debounce(300L)
                    .onEach { setWindowPosition(graph.prefManager, it) }
                    .launchIn(this)
            }
            LifecycleResumeEffect(Unit) {
                // Due to a bug where dialogs don't open in the center of the window but resizing the
                // window fixes it
                if (sizeIncreasedLastTime) {
                    windowState.size -= DpSize(1.dp, 1.dp)
                    sizeIncreasedLastTime = false
                } else {
                    windowState.size += DpSize(1.dp, 1.dp)
                    sizeIncreasedLastTime = true
                }
                onPauseOrDispose {}
            }
        }
    }
}

private fun getWindowPosition(prefManager: PrefManager): WindowPosition =
    runBlocking {
        prefManager
            .getWindowPosition()
            ?.let {
                WindowPosition(x = it.x.dp, y = it.y.dp)
            }
            ?: defaultWindowPosition
    }

private suspend fun setWindowPosition(
    prefManager: PrefManager,
    position: WindowPosition,
) {
    prefManager.setWindowPosition(
        AppWindowPosition(
            x = position.x.value,
            y = position.y.value,
        ),
    )
}

private fun getWindowSize(prefManager: PrefManager): DpSize =
    runBlocking {
        prefManager
            .getWindowSize()
            ?.let {
                DpSize(
                    width = it.width.dp,
                    height = it.height.dp,
                )
            }
            ?: defaultWindowSize
    }

private suspend fun setWindowSize(
    prefManager: PrefManager,
    size: DpSize,
) {
    prefManager.setWindowSize(
        WindowSize(
            height = size.height.value,
            width = size.width.value,
        ),
    )
}

private val defaultWindowSize = DpSize(height = 800.dp, width = 600.dp)
private val defaultWindowPosition = WindowPosition.PlatformDefault
