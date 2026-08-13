package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path

actual object DotGitJugglerDirectoryUtils {
    val userHomePath: Path = Path.of(System.getProperty("user.home"))
    val dotGitJugglerPath: Path = userHomePath.resolve(".git-juggler")
    val settingsJsonPath: Path = dotGitJugglerPath.resolve("settings.json")

    init {
        if (Files.notExists(dotGitJugglerPath)) Files.createDirectories(dotGitJugglerPath)
        if (Files.notExists(settingsJsonPath)) {
            Files.createFile(settingsJsonPath)
            saveSettings(Settings())
        }
    }

    actual fun loadSettings(): Settings {
        return json.decodeFromString(Files.readString(settingsJsonPath, Charsets.UTF_8))
    }

    actual fun saveSettings(settings: Settings) {
        Files.writeString(settingsJsonPath, Json.encodeToString(settings))
    }

    actual fun getSettingsPath(): String {
        return settingsJsonPath.toString()
    }

    // 配置 JSON 序列化器：启用美化打印（方便用户手动查看/编辑），忽略未知键（提高向前兼容性）
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true // 即使字段为 null 也会显式写出，让配置文件更完整
    }
}

fun main() {
    println(DotGitJugglerDirectoryUtils.dotGitJugglerPath)
}