package com.github.howshine.gitjuggler

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.github.howshine.gitjuggler.ui.theme.GitJugglerTheme
import javax.swing.UIManager

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Git Juggler",
    ) {
        GitJugglerTheme {
            App()
        }
    }
}