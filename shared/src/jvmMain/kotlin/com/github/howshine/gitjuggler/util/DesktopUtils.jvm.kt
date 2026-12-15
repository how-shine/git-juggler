package com.github.howshine.gitjuggler.util

import java.awt.Desktop
import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

actual object DesktopUtils {
    actual fun pickDirectory(title: String): String? {
        val chooser =
            JFileChooser().apply {
                dialogTitle = title
                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                isAcceptAllFileFilterUsed = false
            }
        return choose(chooser) { it.showOpenDialog(null) }
    }

    actual fun pickFile(title: String): String? {
        val chooser =
            JFileChooser().apply {
                dialogTitle = title
                fileSelectionMode = JFileChooser.FILES_ONLY
            }
        return choose(chooser) { it.showOpenDialog(null) }
    }

    actual fun pickSaveFile(
        title: String,
        defaultName: String,
    ): String? {
        val chooser =
            JFileChooser().apply {
                dialogTitle = title
                fileSelectionMode = JFileChooser.FILES_ONLY
                selectedFile = File(defaultName)
            }
        return choose(chooser) { it.showSaveDialog(null) }
    }

    private fun choose(
        chooser: JFileChooser,
        show: (JFileChooser) -> Int,
    ): String? {
        var selected: String? = null
        val task =
            Runnable {
                if (show(chooser) == JFileChooser.APPROVE_OPTION) {
                    selected = chooser.selectedFile?.absolutePath
                }
            }
        if (SwingUtilities.isEventDispatchThread()) {
            task.run()
        } else {
            SwingUtilities.invokeAndWait(task)
        }
        return selected
    }

    actual fun openDirectory(path: String): Boolean = openPath(path)

    actual fun openFile(path: String): Boolean = openPath(path)

    private fun openPath(path: String): Boolean =
        runCatching {
            if (!Desktop.isDesktopSupported()) return@runCatching false
            Desktop.getDesktop().open(File(path))
            true
        }.getOrDefault(false)
}
