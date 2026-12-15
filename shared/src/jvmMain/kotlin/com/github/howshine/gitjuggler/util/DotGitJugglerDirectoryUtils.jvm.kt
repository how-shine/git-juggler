package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

actual object DotGitJugglerDirectoryUtils {
    private val dotGitJugglerPath: Path = Path.of(System.getProperty("user.home"), ".git-juggler")
    private val settingsJsonPath: Path = dotGitJugglerPath.resolve("settings.json")

    // 配置 JSON 序列化器：启用美化打印（方便用户手动查看/编辑），忽略未知键（提高向前兼容性）
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true // 即使字段为 null 也会显式写出，让配置文件更完整
        }

    // 串行化写入，避免连续修改时后一次保存被前一次覆盖
    private val writeMutex = Mutex()

    init {
        if (Files.notExists(dotGitJugglerPath)) Files.createDirectories(dotGitJugglerPath)
        if (Files.notExists(settingsJsonPath)) {
            Files.createFile(settingsJsonPath)
            Files.writeString(settingsJsonPath, json.encodeToString(Settings()))
        }
    }

    actual suspend fun loadSettings(): Settings =
        withContext(Dispatchers.IO) {
            json.decodeFromString(Files.readString(settingsJsonPath))
        }

    actual suspend fun saveSettings(settings: Settings) {
        writeMutex.withLock {
            withContext(Dispatchers.IO) {
                writeAtomic(settingsJsonPath, json.encodeToString(settings))
            }
        }
    }

    actual suspend fun backupAndReset(): Result<Unit> =
        runCatching {
            writeMutex.withLock {
                withContext(Dispatchers.IO) {
                    Files.createDirectories(dotGitJugglerPath)
                    if (Files.exists(settingsJsonPath)) {
                        val backup = dotGitJugglerPath.resolve("settings.json.bak-${System.currentTimeMillis()}")
                        Files.copy(settingsJsonPath, backup, StandardCopyOption.REPLACE_EXISTING)
                    }
                    writeAtomic(settingsJsonPath, json.encodeToString(Settings()))
                }
            }
        }

    actual suspend fun backupCurrent(): Result<Unit> =
        runCatching {
            writeMutex.withLock {
                withContext(Dispatchers.IO) {
                    if (Files.exists(settingsJsonPath)) {
                        val backup = dotGitJugglerPath.resolve("settings.json.bak-${System.currentTimeMillis()}")
                        Files.copy(settingsJsonPath, backup, StandardCopyOption.REPLACE_EXISTING)
                    }
                }
            }
        }

    actual suspend fun exportSettings(
        settings: Settings,
        destination: String,
    ): Result<Unit> =
        runCatching {
            withContext(Dispatchers.IO) {
                val target = Path.of(destination).toAbsolutePath()
                target.parent?.let { Files.createDirectories(it) }
                writeAtomic(target, json.encodeToString(settings))
            }
        }

    actual suspend fun importSettings(source: String): ImportResult =
        withContext(Dispatchers.IO) {
            val text =
                try {
                    Files.readString(Path.of(source))
                } catch (_: Exception) {
                    return@withContext ImportResult(error = ImportError.Unreadable)
                }

            val settings =
                try {
                    json.decodeFromString<Settings>(text)
                } catch (_: Exception) {
                    return@withContext ImportResult(error = ImportError.InvalidJson)
                }

            val error = validateImported(settings)
            if (error != null) ImportResult(error = error) else ImportResult(settings = settings)
        }

    private fun validateImported(settings: Settings): ImportError? {
        if (settings.schemaVersion > CURRENT_SETTINGS_SCHEMA_VERSION) {
            return ImportError.UnsupportedVersion(settings.schemaVersion)
        }
        if (settings.schemaVersion < 1) return ImportError.InvalidContent

        val identityIds = settings.identities.map { it.id }
        if (identityIds.any { it.isBlank() }) return ImportError.InvalidContent
        val duplicateIdentity = identityIds.firstOrNull { id -> identityIds.count { it == id } > 1 }
        if (duplicateIdentity != null) return ImportError.DuplicateIdentity(duplicateIdentity)
        if (settings.identities.any { it.name.isBlank() || it.userName.isBlank() || it.userEmail.isBlank() }) {
            return ImportError.InvalidContent
        }

        val bindings = settings.projectBindings
        for (i in bindings.indices) {
            if (bindings[i].repoPath.isBlank()) return ImportError.InvalidContent
            for (j in i + 1 until bindings.size) {
                if (RepoPathUtils.matches(bindings[i].repoPath, bindings[j].repoPath)) {
                    return ImportError.DuplicateProject(bindings[j].repoPath)
                }
            }
            val branchNames = bindings[i].branches.map { it.branchName.trim() }
            if (branchNames.any { it.isEmpty() } || branchNames.size != branchNames.toSet().size) {
                return ImportError.InvalidContent
            }
            val ruleIds = bindings[i].branches.map { it.id }
            if (ruleIds.any { it.isBlank() } || ruleIds.size != ruleIds.toSet().size) {
                return ImportError.InvalidContent
            }
            val remotePatterns = bindings[i].remoteRules.map { it.urlPattern.trim() }
            if (remotePatterns.any { it.isEmpty() } || remotePatterns.size != remotePatterns.toSet().size) {
                return ImportError.InvalidContent
            }
            val remoteIds = bindings[i].remoteRules.map { it.id }
            if (remoteIds.any { it.isBlank() } || remoteIds.size != remoteIds.toSet().size) {
                return ImportError.InvalidContent
            }
        }

        return null
    }

    /** 先写临时文件再原子替换：进程崩溃时不会留下半截 JSON。 */
    private fun writeAtomic(
        target: Path,
        content: String,
    ) {
        val directory = target.parent ?: dotGitJugglerPath
        Files.createDirectories(directory)
        val temp = Files.createTempFile(directory, "settings", ".tmp")
        try {
            Files.writeString(temp, content)
            try {
                Files.move(
                    temp,
                    target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    actual fun getSettingsPath(): String = settingsJsonPath.toString()

    actual fun getConfigDirPath(): String = dotGitJugglerPath.toString()
}
