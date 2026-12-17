package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings

expect object DotGitJugglerDirectoryUtils {
    suspend fun loadSettings(): Settings

    suspend fun saveSettings(settings: Settings)

    /** 把损坏的配置备份为 `settings.json.bak-<时间戳>`，然后写入一份默认配置。 */
    suspend fun backupAndReset(): Result<Unit>

    fun getSettingsPath(): String // 返回 ~/.git-juggler/settings.json

    fun getConfigDirPath(): String // 返回 ~/.git-juggler
}
