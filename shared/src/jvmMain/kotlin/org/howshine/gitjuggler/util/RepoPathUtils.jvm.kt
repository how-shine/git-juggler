package org.howshine.gitjuggler.util

import java.io.File
import java.nio.file.Path

actual object RepoPathUtils {
    private val isWindows: Boolean =
        System
            .getProperty("os.name")
            .orEmpty()
            .lowercase()
            .contains("win")

    private fun expandHome(raw: String): String {
        val home = System.getProperty("user.home").orEmpty()
        return when {
            raw == "~" -> home
            raw.startsWith("~/") || raw.startsWith("~\\") -> home + raw.substring(1)
            else -> raw
        }
    }

    actual fun normalize(path: String): String {
        val trimmed = path.trim()
        if (trimmed.isEmpty()) return ""
        val expanded = expandHome(trimmed)
        return runCatching {
            // toAbsolutePath() 不要求路径存在；normalize() 会折叠 "."、".." 与结尾分隔符
            Path
                .of(expanded)
                .toAbsolutePath()
                .normalize()
                .toString()
        }.getOrDefault(expanded)
    }

    actual fun matches(
        first: String,
        second: String,
    ): Boolean {
        val normalizedFirst = normalize(first)
        val normalizedSecond = normalize(second)
        return if (isWindows) {
            normalizedFirst.equals(normalizedSecond, ignoreCase = true)
        } else {
            normalizedFirst == normalizedSecond
        }
    }

    actual fun isValidGitRepo(path: String): Boolean {
        val directory = File(normalize(path))
        if (!directory.isDirectory) return false

        val dotGit = File(directory, ".git")
        if (dotGit.isDirectory) return true
        if (dotGit.isFile) {
            // worktree / submodule：.git 是文本文件，首行为 "gitdir: <path>"
            val firstLine =
                runCatching {
                    dotGit.bufferedReader(Charsets.UTF_8).use { it.readLine() }
                }.getOrNull()
            if (firstLine != null && firstLine.trimStart().startsWith("gitdir:")) return true
        }

        // 裸仓库
        return File(directory, "HEAD").isFile && File(directory, "objects").isDirectory
    }

    actual fun findGitRoot(path: String): String? {
        var current = File(normalize(path))
        if (!current.isDirectory) return null
        while (true) {
            if (current.name != ".git" && isValidGitRepo(current.absolutePath)) {
                return normalize(current.absolutePath)
            }
            current = current.parentFile ?: return null
        }
    }
}
