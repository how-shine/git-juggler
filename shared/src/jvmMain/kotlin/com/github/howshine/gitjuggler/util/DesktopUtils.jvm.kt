package com.github.howshine.gitjuggler.util

import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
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
        var selected: String? = null
        val task =
            Runnable {
                if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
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

    actual fun copyText(text: String): Boolean =
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
            true
        }.getOrDefault(false)

    private fun openPath(path: String): Boolean =
        runCatching {
            if (!Desktop.isDesktopSupported()) return@runCatching false
            Desktop.getDesktop().open(File(path))
            true
        }.getOrDefault(false)
}
