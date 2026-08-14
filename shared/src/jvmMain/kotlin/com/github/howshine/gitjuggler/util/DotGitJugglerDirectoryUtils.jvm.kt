package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path

actual object DotGitJugglerDirectoryUtils {
    private val userHomePath: Path = Path.of(System.getProperty("user.home"))
    private val dotGitJugglerPath: Path = userHomePath.resolve(".git-juggler")
    private val settingsJsonPath: Path = dotGitJugglerPath.resolve("settings.json")

    // 配置 JSON 序列化器：启用美化打印（方便用户手动查看/编辑），忽略未知键（提高向前兼容性）
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true // 即使字段为 null 也会显式写出，让配置文件更完整
    }

    init {
        if (Files.notExists(dotGitJugglerPath)) Files.createDirectories(dotGitJugglerPath)
        if (Files.notExists(settingsJsonPath)) {
            Files.createFile(settingsJsonPath)
            Files.writeString(settingsJsonPath, json.encodeToString(Settings()))
        }
    }

    actual suspend fun loadSettings(): Settings {
        return withContext(Dispatchers.IO) {
            json.decodeFromString(Files.readString(settingsJsonPath))
        }
    }

    actual suspend fun saveSettings(settings: Settings) {
        withContext(Dispatchers.IO) {
            Files.writeString(settingsJsonPath, json.encodeToString(settings))
        }
    }

    actual fun getSettingsPath(): String {
        return settingsJsonPath.toString()
    }


}

fun main() {
}