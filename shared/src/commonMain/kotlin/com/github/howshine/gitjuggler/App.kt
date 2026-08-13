package com.github.howshine.gitjuggler

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.ui.MainScreen
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils

/**
 * 应用根 Composable
 *
 * 职责：
 * 1. 加载配置（仅在首次组合时执行一次）。
 * 2. 将配置持有为可变状态（State），当子组件修改配置时，通知 UI 刷新。
 * 3. 提供保存回调函数，子组件可通过该函数持久化修改。
 */
@Preview
@Composable
fun App() {
    // 使用 remember 确保配置只在首次加载时读取一次，避免重组时反复读取磁盘。
    // 生产环境可配合协程异步加载，这里为了演示先同步加载。
    val settingsState = remember {
        mutableStateOf(
            try {
                DotGitJugglerDirectoryUtils.loadSettings()
            } catch (e: Exception) {
                // 如果加载失败（配置文件损坏），这里可以显示错误提示，但为了演示，我们先返回空配置并打印错误
                e.printStackTrace()
                Settings() // 返回空配置防止崩溃
            }
        )
    }

    // 保存回调：将修改后的设置持久化到磁盘
    fun saveNewSettings(newSettings: Settings) {
        try {
            DotGitJugglerDirectoryUtils.saveSettings(newSettings)
            settingsState.value = newSettings // 更新 UI 状态
        } catch (e: Exception) {
            // 此处可触发 Snackbar 或错误对话框
            println("[Git Juggler] 保存失败: ${e.message}")
        }
    }

    // 将状态和回调传递给主界面
    MainScreen(
        settings = settingsState.value,
        onSaveSettings = ::saveNewSettings
    )
}