package com.github.howshine.gitjuggler

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.github.howshine.gitjuggler.util.AppLog
import java.awt.Dimension
import javax.imageio.ImageIO
import javax.swing.JOptionPane
import javax.swing.SwingUtilities

fun main() {
    // 打包后的应用没有控制台，未捕获异常至少落到日志里，并给用户一个提示
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        AppLog.write("未捕获异常 [${thread.name}]: ${throwable.stackTraceToString()}")
        SwingUtilities.invokeLater {
            JOptionPane.showMessageDialog(
                null,
                "Git Juggler 发生错误，详情见日志：\n${AppLog.path()}\n\n" +
                    (throwable.message ?: throwable::class.simpleName),
                "Git Juggler 错误",
                JOptionPane.ERROR_MESSAGE
            )
        }
    }

    application {
        val icon = remember {
            runCatching {
                object {}.javaClass.getResourceAsStream("/app_icon.png")?.use { ImageIO.read(it) }
            }.getOrNull()
        }

        Window(
            onCloseRequest = ::exitApplication,
            title = "Git Juggler",
            state = rememberWindowState(width = 1100.dp, height = 760.dp),
        ) {
            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(960, 640)
                icon?.let { window.iconImage = it }
            }
            App()
        }
    }
}
