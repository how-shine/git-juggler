package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

@Serializable
data class Preferences(
    val theme: String = "system",          // "light", "dark", "system"
    val maxBackupCount: Int = 20,
    val enableHttpsCacheClean: Boolean = true,
    val autoInstallHook: Boolean = false,   // 新增：打开项目时自动安装钩子
    val autoApplySshConfig: Boolean = false // 新增：自动应用 SSH Config
)