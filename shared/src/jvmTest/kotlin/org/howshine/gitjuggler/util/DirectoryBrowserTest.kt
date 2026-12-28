package org.howshine.gitjuggler.util

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DirectoryBrowserTest {
    @Test
    fun readsVisibleSubfoldersAndMarksGitRepos() {
        val root = Files.createTempDirectory("gj-dir-browser").toFile()
        try {
            File(root, "alpha").mkdirs()
            File(root, "repo/.git").mkdirs()
            File(root, ".hidden").mkdirs()
            File(root, "note.txt").writeText("x")

            val snapshot = DirectoryBrowser.read(root.absolutePath)
            assertNull(snapshot.error)
            assertEquals(listOf("alpha", "repo"), snapshot.entries.map { it.name })
            assertEquals(false, snapshot.isGitRepo)
            assertEquals(false, snapshot.entries.first { it.name == "alpha" }.isGitRepo)
            assertEquals(true, snapshot.entries.first { it.name == "repo" }.isGitRepo)

            val withHidden = DirectoryBrowser.read(root.absolutePath, includeHidden = true)
            assertEquals(listOf(".hidden", "alpha", "repo"), withHidden.entries.map { it.name })
            File(root, ".git").mkdirs()
            assertEquals(true, DirectoryBrowser.read(root.absolutePath).isGitRepo)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun resolvesHomeRelativeAndReportsErrors() {
        val home = DirectoryBrowser.homePath()
        assertNotNull(home)
        assertEquals(home, DirectoryBrowser.resolvePath("~", null))

        val root = Files.createTempDirectory("gj-dir-browser").toFile()
        try {
            val child = File(root, "child").also { it.mkdirs() }
            val resolved = DirectoryBrowser.resolvePath("child", root.absolutePath)
            assertNotNull(resolved)
            assertEquals(child.canonicalPath, resolved)
            assertTrue(DirectoryBrowser.isDirectory(child.absolutePath))
            assertEquals(root.canonicalPath, DirectoryBrowser.parentPath(child.absolutePath))
            assertEquals(DirectoryError.NOT_FOUND, DirectoryBrowser.read(File(root, "missing").absolutePath).error)
            val file = File(root, "file.txt").also { it.writeText("x") }
            assertEquals(DirectoryError.NOT_DIRECTORY, DirectoryBrowser.read(file.absolutePath).error)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun listsRootsAndHome() {
        assertNotNull(DirectoryBrowser.homePath())
        assertTrue(DirectoryBrowser.rootPaths().isNotEmpty())
    }
}
