package com.github.howshine.gitjuggler.util

import androidx.compose.runtime.compositionLocalOf
import com.github.howshine.gitjuggler.model.Settings

/**
 * 用于隐式传递 Settings 数据和保存/刷新回调
 * 子组件通过 LocalSettings.current 获取，无需层层传参
 */
data class SettingsContext(
    val settings: Settings,
    /** 保存配置；失败时返回带原因的 Result，由调用方提示用户。 */
    val saveSettings: suspend (Settings) -> Result<Unit>,
    /** 从磁盘重新加载配置。 */
    val reloadSettings: suspend () -> Result<Unit>,
)

val LocalSettings =
    compositionLocalOf<SettingsContext> {
        error("未提供 SettingsContext，请在 App 中通过 CompositionLocalProvider 设置")
    }
