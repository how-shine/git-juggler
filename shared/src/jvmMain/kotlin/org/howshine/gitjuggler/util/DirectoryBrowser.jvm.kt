package org.howshine.gitjuggler.util

import java.io.File

actual object DirectoryBrowser {
    private val windowsDrivePattern = Regex("^[A-Za-z]:$")

    actual fun homePath(): String? =
        System
            .getProperty("user.home")
            ?.takeIf { it.isNotBlank() }
            ?.let { home ->
                runCatching { File(home).canonicalFile.absolutePath }
                    .recoverCatching { File(home).absolutePath }
                    .getOrNull()
            }

    actual fun rootPaths(): List<String> =
        runCatching {
            File
                .listRoots()
                .orEmpty()
                .map { it.absolutePath }
                .distinct()
        }.getOrDefault(emptyList())

    actual fun resolvePath(
        input: String,
        basePath: String?,
    ): String? {
        val raw = input.trim().trim('"').trim()
        if (raw.isEmpty()) return null
        val home = homePath()
        val expanded =
            when {
                raw == "~" -> {
                    home ?: return null
                }

                raw.startsWith("~/") || raw.startsWith("~\\") -> {
                    home?.let { File(it, raw.substring(2)).path } ?: return null
                }

                else -> {
                    raw
                }
            }
        // Windows 下用户常输入 "D:"，File 会把它当成盘符相对路径，这里补成根目录。
        val normalizedInput =
            if (windowsDrivePattern.matches(expanded)) expanded + File.separator else expanded
        return try {
            val file = File(normalizedInput)
            val resolved =
                if (file.isAbsolute) {
                    file
                } else {
                    File(basePath ?: home ?: ".", normalizedInput)
                }
            resolved.canonicalFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    actual fun isDirectory(path: String): Boolean =
        try {
            File(path).isDirectory
        } catch (_: Exception) {
            false
        }

    actual fun parentPath(path: String): String? =
        try {
            File(path).canonicalFile.parentFile?.absolutePath
        } catch (_: Exception) {
            try {
                File(path).absoluteFile.parentFile?.absolutePath
            } catch (_: Exception) {
                null
            }
        }

    actual fun read(
        path: String,
        includeHidden: Boolean,
    ): DirectorySnapshot {
        val dir =
            try {
                File(path).canonicalFile
            } catch (_: Exception) {
                File(path).absoluteFile
            }
        val parentPath =
            try {
                dir.parentFile?.absolutePath
            } catch (_: Exception) {
                null
            }
        if (!dir.exists()) {
            return DirectorySnapshot(dir.absolutePath, parentPath, error = DirectoryError.NOT_FOUND)
        }
        if (!dir.isDirectory) {
            return DirectorySnapshot(dir.absolutePath, parentPath, error = DirectoryError.NOT_DIRECTORY)
        }
        val isGitRepo =
            try {
                File(dir, ".git").exists()
            } catch (_: Exception) {
                false
            }
        val children =
            try {
                dir.listFiles() ?: return DirectorySnapshot(
                    dir.absolutePath,
                    parentPath,
                    isGitRepo = isGitRepo,
                    error = DirectoryError.UNREADABLE,
                )
            } catch (_: Exception) {
                return DirectorySnapshot(
                    dir.absolutePath,
                    parentPath,
                    isGitRepo = isGitRepo,
                    error = DirectoryError.UNREADABLE,
                )
            }
        val entries =
            children
                .asSequence()
                .filter { child ->
                    try {
                        child.isDirectory && (includeHidden || (!child.isHidden && !child.name.startsWith(".")))
                    } catch (_: Exception) {
                        false
                    }
                }.mapNotNull { child ->
                    try {
                        DirectoryEntry(
                            name = child.name,
                            path = child.absolutePath,
                            isGitRepo = File(child, ".git").exists(),
                        )
                    } catch (_: Exception) {
                        null
                    }
                }.sortedBy { it.name.lowercase() }
                .toList()
        return DirectorySnapshot(dir.absolutePath, parentPath, entries, isGitRepo = isGitRepo)
    }
}
