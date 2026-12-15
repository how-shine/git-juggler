package com.github.howshine.gitjuggler.util

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

actual object AppLog {

    private const val MAX_BYTES = 1_000_000L

    private val logDir: Path = Path.of(System.getProperty("user.home"), ".git-juggler", "logs")
    private val logFile: Path = logDir.resolve("app.log")
    private val timestamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val lock = Any()

    actual fun write(message: String) {
        println("[Git Juggler] $message")
        runCatching {
            Files.createDirectories(logDir)
            synchronized(lock) {
                if (Files.exists(logFile) && Files.size(logFile) > MAX_BYTES) {
                    Files.move(
                        logFile,
                        logDir.resolve("app.log.1"),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    )
                }
                Files.writeString(
                    logFile,
                    "${LocalDateTime.now().format(timestamp)} $message\n",
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND,
                )
            }
        }
    }

    actual fun ensureExists() {
        runCatching {
            Files.createDirectories(logDir)
            if (!Files.exists(logFile)) Files.createFile(logFile)
        }
    }

    actual fun path(): String = logFile.toString()
}
