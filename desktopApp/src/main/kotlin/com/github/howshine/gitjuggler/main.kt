package com.github.howshine.gitjuggler

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension
import javax.imageio.ImageIO

fun main() = application {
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
