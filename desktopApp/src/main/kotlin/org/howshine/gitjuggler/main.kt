package org.howshine.gitjuggler

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.howshine.gitjuggler.model.WindowGeometry
import org.howshine.gitjuggler.util.AppLog
import org.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import java.awt.Dimension
import javax.imageio.ImageIO
import javax.swing.JOptionPane
import javax.swing.SwingUtilities
import kotlin.math.roundToInt

fun main() {
    // 打包后的应用没有控制台，未捕获异常至少落到日志里，并给用户一个提示
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        AppLog.write("Uncaught exception [${thread.name}]: ${throwable.stackTraceToString()}")
        val strings =
            org.howshine.gitjuggler.i18n.AppLanguage
                .stringsForSystem()
        SwingUtilities.invokeLater {
            JOptionPane.showMessageDialog(
                null,
                strings.crashMessage(
                    AppLog.path(),
                    throwable.message ?: throwable::class.simpleName,
                ),
                strings.app.crashTitle,
                JOptionPane.ERROR_MESSAGE,
            )
        }
    }

    application {
        val icon =
            remember {
                runCatching {
                    object {}.javaClass.getResourceAsStream("/app_icon.png")?.use { ImageIO.read(it) }
                }.getOrNull()
            }

        val savedGeometry = remember { DotGitJugglerDirectoryUtils.loadWindowGeometry() }
        val windowState =
            rememberWindowState(
                placement = if (savedGeometry.maximized) WindowPlacement.Maximized else WindowPlacement.Floating,
                position = savedGeometry.toWindowPosition(),
                size = DpSize(savedGeometry.width.dp, savedGeometry.height.dp),
            )
        var lastFloatingGeometry by remember {
            mutableStateOf(savedGeometry.copy(maximized = false).normalized())
        }

        Window(
            onCloseRequest = {
                val geometry =
                    if (windowState.placement == WindowPlacement.Maximized) {
                        lastFloatingGeometry.copy(maximized = true)
                    } else {
                        windowState.toGeometry(maximized = false)
                    }
                DotGitJugglerDirectoryUtils.saveWindowGeometry(geometry)
                exitApplication()
            },
            title = "Git Juggler",
            state = windowState,
        ) {
            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(960, 640)
                icon?.let { window.iconImage = it }
            }
            LaunchedEffect(windowState.placement, windowState.size, windowState.position) {
                if (windowState.placement == WindowPlacement.Floating) {
                    lastFloatingGeometry = windowState.toGeometry(maximized = false)
                }
            }
            App()
        }
    }
}

private fun WindowGeometry.toWindowPosition(): WindowPosition {
    val px = x ?: return WindowPosition.PlatformDefault
    val py = y ?: return WindowPosition.PlatformDefault
    return WindowPosition(px.dp, py.dp)
}

private fun WindowState.toGeometry(maximized: Boolean): WindowGeometry {
    val widthDp = size.width.value
    val heightDp = size.height.value
    val xDp = position.x.value
    val yDp = position.y.value
    return WindowGeometry(
        width = if (widthDp.isFinite()) widthDp.roundToInt() else WindowGeometry.DEFAULT_WIDTH,
        height = if (heightDp.isFinite()) heightDp.roundToInt() else WindowGeometry.DEFAULT_HEIGHT,
        x = if (xDp.isFinite()) xDp.roundToInt() else null,
        y = if (yDp.isFinite()) yDp.roundToInt() else null,
        maximized = maximized,
    ).normalized()
}
