package org.howshine.gitjuggler.util

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RepoPathUtilsTest {
    private val isWindows: Boolean =
        System
            .getProperty("os.name")
            .orEmpty()
            .lowercase()
            .contains("win")

    @Test
    fun expandsHomeDirectory() {
        val home = System.getProperty("user.home")
        val separator = File.separator

        assertEquals(RepoPathUtils.normalize(home), RepoPathUtils.normalize("~"))
        assertEquals(
            RepoPathUtils.normalize(home + separator + "projects"),
            RepoPathUtils.normalize("~/projects"),
        )
    }

    @Test
    fun removesTrailingSeparatorAndDots() {
        val base = Files.createTempDirectory("gj-path").toFile()
        try {
            val withTrailing = base.absolutePath + File.separator
            assertEquals(RepoPathUtils.normalize(base.absolutePath), RepoPathUtils.normalize(withTrailing))
            assertEquals(
                RepoPathUtils.normalize(base.absolutePath),
                RepoPathUtils.normalize(base.absolutePath + File.separator + "sub" + File.separator + ".."),
            )
        } finally {
            base.deleteRecursively()
        }
    }

    @Test
    fun matchesIgnoresCaseOnWindows() {
        if (!isWindows) return

        val base = Files.createTempDirectory("gj-case").toFile()
        try {
            assertTrue(RepoPathUtils.matches(base.absolutePath, base.absolutePath.uppercase()))
            assertTrue(RepoPathUtils.matches(base.absolutePath, base.absolutePath.uppercase() + "\\"))
        } finally {
            base.deleteRecursively()
        }
    }

    @Test
    fun detectsRepositoryLayouts() {
        val plain = Files.createTempDirectory("gj-plain").toFile()
        val normal = Files.createTempDirectory("gj-normal").toFile()
        val worktree = Files.createTempDirectory("gj-worktree").toFile()
        try {
            assertFalse(RepoPathUtils.isValidGitRepo(plain.absolutePath))

            File(normal, ".git").mkdirs()
            assertTrue(RepoPathUtils.isValidGitRepo(normal.absolutePath))

            File(worktree, ".git").writeText("gitdir: ${normal.absolutePath}\n")
            assertTrue(RepoPathUtils.isValidGitRepo(worktree.absolutePath))
        } finally {
            plain.deleteRecursively()
            normal.deleteRecursively()
            worktree.deleteRecursively()
        }
    }

    @Test
    fun findsNearestRepositoryRootFromSubdirectory() {
        val plain = Files.createTempDirectory("gj-roam").toFile()
        val repo = Files.createTempDirectory("gj-root").toFile()
        try {
            assertNull(RepoPathUtils.findGitRoot(plain.absolutePath))

            File(repo, ".git").mkdirs()
            val sub = File(repo, "packages/app/src").also { it.mkdirs() }
            assertEquals(RepoPathUtils.normalize(repo.absolutePath), RepoPathUtils.findGitRoot(sub.absolutePath))
            assertEquals(RepoPathUtils.normalize(repo.absolutePath), RepoPathUtils.findGitRoot(repo.absolutePath))
            assertEquals(
                RepoPathUtils.normalize(repo.absolutePath),
                RepoPathUtils.findGitRoot(File(repo, ".git").absolutePath),
            )

            val nested = File(repo, "packages/nested").also { it.mkdirs() }
            File(nested, ".git").mkdirs()
            assertEquals(
                RepoPathUtils.normalize(nested.absolutePath),
                RepoPathUtils.findGitRoot(File(nested, "src").also { it.mkdirs() }.absolutePath),
            )
        } finally {
            plain.deleteRecursively()
            repo.deleteRecursively()
        }
    }

    @Test
    fun blankInputStaysBlank() {
        assertEquals("", RepoPathUtils.normalize("   "))
    }
}
