package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

@Serializable
data class Preferences(
    val theme: String = "system",
    /** system / zh / en */
    val language: String = "system",
    /** 应用启动时对所有已配置规则的项目重新安装钩子并应用身份。 */
    val syncOnLaunch: Boolean = true,
    /** 窗口位于前台时监听仓库的分支/身份配置/钩子变化并自动刷新。 */
    val autoRefresh: Boolean = true,
)
