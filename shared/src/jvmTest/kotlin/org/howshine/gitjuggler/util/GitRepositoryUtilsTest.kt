package org.howshine.gitjuggler.util

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GitRepositoryUtilsTest {
    @Test
    fun resolvesRelativeConfigOriginToAbsolutePath() {
        val repo = File(System.getProperty("java.io.tmpdir"), "gj-origin-test")
        val resolved = GitRepositoryUtils.resolveConfigOrigin(repo.absolutePath, ".git/config")
        assertTrue(File(resolved).isAbsolute)
        assertTrue(resolved.endsWith(".git${File.separator}config"))
        assertEquals(
            File(repo, ".git/config").absoluteFile.normalize().path,
            File(resolved).absoluteFile.normalize().path,
        )
    }

    @Test
    fun keepsAbsoluteConfigOriginUnchanged() {
        val absolute = File(System.getProperty("java.io.tmpdir"), "gitconfig").absolutePath
        assertEquals(absolute, GitRepositoryUtils.resolveConfigOrigin("/repo", absolute))
    }
}
