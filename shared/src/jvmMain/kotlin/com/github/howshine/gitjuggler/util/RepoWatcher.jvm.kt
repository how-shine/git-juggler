package com.github.howshine.gitjuggler.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.runInterruptible
import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Path
import java.nio.file.StandardWatchEventKinds.ENTRY_CREATE
import java.nio.file.StandardWatchEventKinds.ENTRY_DELETE
import java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY
import java.nio.file.WatchKey

private const val FALLBACK_POLL_MILLIS = 60_000L
private const val DEBOUNCE_MILLIS = 400L

private val RELEVANT_NAMES = setOf("HEAD", "config", "config.worktree", "hooks")

actual fun watchRepositories(repoPaths: List<String>): Flow<Unit> =
    flow {
        val targets = resolveWatchTargets(repoPaths)
        if (targets.isEmpty()) return@flow

        val service =
            try {
                FileSystems.getDefault().newWatchService()
            } catch (_: Exception) {
                null
            }

        if (service == null) {
            while (currentCoroutineContext().isActive) {
                delay(FALLBACK_POLL_MILLIS)
                emit(Unit)
            }
            return@flow
        }

        val keys = mutableMapOf<WatchKey, Boolean>()
        targets.forEach { (dir, isHooksDir) ->
            runCatching {
                val key =
                    dir.toPath().register(
                        service,
                        ENTRY_CREATE,
                        ENTRY_MODIFY,
                        ENTRY_DELETE,
                    )
                keys[key] = isHooksDir
            }
        }

        try {
            while (currentCoroutineContext().isActive) {
                val first = runInterruptible(Dispatchers.IO) { service.take() }
                var relevant = consumeEvents(first, keys[first] == true)
                first.reset()

                while (true) {
                    val next = service.poll() ?: break
                    if (consumeEvents(next, keys[next] == true)) relevant = true
                    next.reset()
                }

                if (relevant) {
                    // 一次 git checkout 可能连续写 HEAD/config/钩子，合并成一次刷新
                    delay(DEBOUNCE_MILLIS)
                    while (true) {
                        val drained = service.poll() ?: break
                        drained.pollEvents()
                        drained.reset()
                    }
                    emit(Unit)
                }
            }
        } finally {
            runCatching { service.close() }
        }
    }

private fun consumeEvents(
    key: WatchKey,
    isHooksDir: Boolean,
): Boolean {
    var relevant = false
    for (event in key.pollEvents()) {
        if (isHooksDir) {
            relevant = true
            continue
        }
        val name = (event.context() as? Path)?.fileName?.toString() ?: continue
        if (name in RELEVANT_NAMES) relevant = true
    }
    return relevant
}

/** 解析每个仓库需要监听的目录：gitdir（HEAD/config.worktree）、公共 gitdir（config）和 hooks。 */
private fun resolveWatchTargets(repoPaths: List<String>): Map<File, Boolean> {
    val targets = linkedMapOf<File, Boolean>()

    repoPaths.forEach { raw ->
        val repo = File(RepoPathUtils.normalize(raw))
        val dotGit = File(repo, ".git")
        val gitDir =
            when {
                dotGit.isDirectory -> dotGit.absoluteFile
                dotGit.isFile -> readGitDirFromFile(repo, dotGit)
                else -> null
            } ?: return@forEach

        val parentName = gitDir.parentFile?.name
        val commonDir =
            if (parentName != null && parentName.equals("worktrees", ignoreCase = true)) {
                gitDir.parentFile?.parentFile
            } else {
                gitDir
            }

        if (gitDir.isDirectory) targets[gitDir] = targets[gitDir] ?: false
        if (commonDir != null && commonDir.isDirectory) {
            targets[commonDir] = targets[commonDir] ?: false
            // 自定义 core.hooksPath 不在 .git/hooks；这种情况由焦点刷新/手动刷新兜底
            val hooksDir = File(commonDir, "hooks")
            if (hooksDir.isDirectory) targets[hooksDir] = true
        }
    }

    return targets
}

private fun readGitDirFromFile(
    repo: File,
    dotGit: File,
): File? {
    val line =
        runCatching {
            dotGit.readLines().firstOrNull { it.trimStart().startsWith("gitdir:") }
        }.getOrNull() ?: return null
    val raw = line.substringAfter("gitdir:").trim()
    if (raw.isEmpty()) return null
    val file = File(raw)
    return (if (file.isAbsolute) file else File(repo, raw)).absoluteFile
}
