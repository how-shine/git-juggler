package com.github.howshine.gitjuggler

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "git-juggler",
    ) {
        App()
    }
}