package org.howshine.gitjuggler.util

import java.io.File
import java.nio.file.Files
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
            File(repo, ".git/config").canonicalPath,
            File(resolved).canonicalPath,
        )
    }

    @Test
    fun keepsAbsoluteConfigOriginUnchanged() {
        val absolute = File(System.getProperty("java.io.tmpdir"), "gitconfig").absolutePath
        assertEquals(absolute, GitRepositoryUtils.resolveConfigOrigin("/repo", absolute))
    }

    @Test
    fun remoteHostFollowsCurrentBranchTrackingRemote() {
        val repo = Files.createTempDirectory("gj-remote-host").toFile()
        try {
            assertTrue(git(repo, "init", "-q", "-b", "stzx").first == 0)
            assertTrue(git(repo, "remote", "add", "origin", "https://github.com/example/repo.git").first == 0)
            assertTrue(git(repo, "remote", "add", "stzx", "http://10.10.0.85/stzx-spring-boot/stzx-spring-boot.git").first == 0)
            assertTrue(
                git(
                    repo,
                    "remote",
                    "add",
                    "stzx1",
                    "http://ywfw.stzhcsyy.com:8009/stzx-spring-boot/stzx-spring-boot.git",
                ).first == 0,
            )
            assertTrue(git(repo, "config", "branch.stzx.remote", "stzx").first == 0)
            assertEquals("10.10.0.85", GitRepositoryUtils.readSnapshot(repo.absolutePath).remoteHost)

            assertTrue(git(repo, "config", "branch.stzx.remote", "stzx1").first == 0)
            assertEquals("ywfw.stzhcsyy.com", GitRepositoryUtils.readSnapshot(repo.absolutePath).remoteHost)

            assertTrue(git(repo, "config", "--unset", "branch.stzx.remote").first == 0)
            assertEquals("github.com", GitRepositoryUtils.readSnapshot(repo.absolutePath).remoteHost)
        } finally {
            repo.deleteRecursively()
        }
    }

    private fun git(
        repo: File,
        vararg args: String,
    ): Pair<Int, String> {
        val process =
            ProcessBuilder(listOf("git", "-C", repo.absolutePath, *args))
                .redirectErrorStream(true)
                .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        return process.waitFor() to output
    }
}
