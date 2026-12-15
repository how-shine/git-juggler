package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings

data class ImportResult(
    val settings: Settings? = null,
    val error: ImportError? = null,
)

/** 当前支持的配置结构版本。 */
const val CURRENT_SETTINGS_SCHEMA_VERSION = 1

expect object DotGitJugglerDirectoryUtils {
    suspend fun loadSettings(): Settings

    suspend fun saveSettings(settings: Settings)

    /** 把损坏的配置备份到 `settings.json.bak-<时间戳>`，然后写入一份默认配置。 */
    suspend fun backupAndReset(): Result<Unit>

    /** 把当前配置文件复制一份为 `settings.json.bak-<时间戳>`。 */
    suspend fun backupCurrent(): Result<Unit>

    /** 把配置导出为 JSON 文件（原子写）。 */
    suspend fun exportSettings(
        settings: Settings,
        destination: String,
    ): Result<Unit>

    /** 读取并校验导入的 JSON 配置；不修改当前配置。 */
    suspend fun importSettings(source: String): ImportResult

    fun getSettingsPath(): String // 返回 ~/.git-juggler/settings.json

    fun getConfigDirPath(): String // 返回 ~/.git-juggler
}
