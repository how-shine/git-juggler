package com.github.howshine.gitjuggler.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import java.nio.file.Files
import kotlin.test.Test

class RepoWatcherTest {
    private fun runGit(
        repo: File,
        vararg args: String,
    ) {
        val process =
            ProcessBuilder(listOf("git", "-C", repo.absolutePath, *args))
                .redirectErrorStream(true)
                .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        check(process.waitFor() == 0) { "git ${args.joinToString(" ")} 失败: $output" }
    }

    @Test
    fun emitsOnHeadAndConfigChanges() =
        runBlocking<Unit> {
            val root = Files.createTempDirectory("gj-watch").toFile()
            val repo = File(root, "repo").apply { mkdirs() }
            try {
                runGit(repo, "init", "-q")
                val events = Channel<Unit>(Channel.UNLIMITED)
                val job =
                    launch(Dispatchers.Default) {
                        watchRepositories(listOf(repo.absolutePath)).collect { events.send(Unit) }
                    }
                try {
                    delay(500)

                    runGit(repo, "config", "user.name", "Watcher Test")
                    withTimeout(8000) { events.receive() }
                    while (events.tryReceive().isSuccess) {
                        // drain duplicates
                    }

                    delay(600)
                    runGit(repo, "checkout", "-q", "-b", "feature")
                    withTimeout(8000) { events.receive() }
                } finally {
                    job.cancelAndJoin()
                }
            } finally {
                root.deleteRecursively()
            }
        }
}
