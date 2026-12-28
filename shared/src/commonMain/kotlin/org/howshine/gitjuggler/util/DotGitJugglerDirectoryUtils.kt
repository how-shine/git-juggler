package org.howshine.gitjuggler.util

import org.howshine.gitjuggler.model.Settings
import org.howshine.gitjuggler.model.WindowGeometry

expect object DotGitJugglerDirectoryUtils {
    suspend fun loadSettings(): Settings

    suspend fun saveSettings(settings: Settings)

    /** 把损坏的配置备份为 `settings.json.bak-<时间戳>`，然后写入一份默认配置。 */
    suspend fun backupAndReset(): Result<Unit>

    fun getSettingsPath(): String // 返回 ~/.git-juggler/settings.json

    fun getConfigDirPath(): String // 返回 ~/.git-juggler

    /** 读取已保存的窗口几何信息；读取失败时返回默认值。 */
    fun loadWindowGeometry(): WindowGeometry

    /** 只更新 settings.json 中的窗口几何信息，不覆盖其他配置。 */
    fun saveWindowGeometry(geometry: WindowGeometry)
}
