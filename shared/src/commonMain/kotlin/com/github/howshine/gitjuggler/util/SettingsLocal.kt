package com.github.howshine.gitjuggler.util

import androidx.compose.runtime.compositionLocalOf
import com.github.howshine.gitjuggler.model.Settings

/**
 * 用于隐式传递 Settings 数据和保存/刷新回调
 * 子组件通过 LocalSettings.current 获取，无需层层传参
 */
data class SettingsContext(
    val settings: Settings,
    val saveSettings: (Settings) -> Unit,
    val reloadSettings: () -> Unit
)

val LocalSettings = compositionLocalOf<SettingsContext> {
    error("未提供 SettingsContext，请在 App 中通过 CompositionLocalProvider 设置")
}