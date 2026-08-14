package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings


expect object DotGitJugglerDirectoryUtils {
    suspend fun loadSettings(): Settings
    suspend fun saveSettings(settings: Settings)
    fun getSettingsPath(): String   // 返回 ~/.git-juggler/settings.json
}