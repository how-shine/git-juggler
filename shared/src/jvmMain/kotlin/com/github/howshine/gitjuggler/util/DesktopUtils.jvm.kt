package com.github.howshine.gitjuggler.util

import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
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

    actual fun openUrl(url: String): Boolean =
        runCatching {
            if (!Desktop.isDesktopSupported()) return@runCatching false
            val desktop = Desktop.getDesktop()
            if (!desktop.isSupported(Desktop.Action.BROWSE)) return@runCatching false
            desktop.browse(URI(url))
            true
        }.getOrDefault(false)

    actual fun openLicense(): Boolean =
        runCatching {
            val stream = object {}.javaClass.classLoader.getResourceAsStream("LICENSE") ?: return@runCatching false
            val dir = Path.of(System.getProperty("java.io.tmpdir"), "git-juggler").also { Files.createDirectories(it) }
            val file = dir.resolve("LICENSE").toFile()
            stream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
            openPath(file.absolutePath)
        }.getOrDefault(false)

    private fun openPath(path: String): Boolean =
        runCatching {
            if (!Desktop.isDesktopSupported()) return@runCatching false
            Desktop.getDesktop().open(File(path))
            true
        }.getOrDefault(false)
}
