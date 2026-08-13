package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings


expect object DotGitJugglerDirectoryUtils {
    fun loadSettings(): Settings
    fun saveSettings(settings: Settings)
    fun getSettingsPath(): String   // 返回 ~/.git-juggler/settings.json
}