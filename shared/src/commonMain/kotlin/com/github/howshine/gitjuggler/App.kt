package com.github.howshine.gitjuggler

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.ui.MainScreen
import com.github.howshine.gitjuggler.ui.theme.GitJugglerTheme
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.GitHookUtils
import com.github.howshine.gitjuggler.util.LocalSettings
import com.github.howshine.gitjuggler.util.SettingsContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 应用根 Composable
 *
 * 职责：
 * 1. 加载配置（仅在首次组合时执行一次）。
 * 2. 将配置持有为可变状态（State），当子组件修改配置时，通知 UI 刷新。
 * 3. 提供保存回调函数，子组件可通过该函数持久化修改。
 */
@Composable
fun App() {
    // 状态：配置数据
    var settings by remember { mutableStateOf<Settings?>(null) }
    // 状态：加载中的错误信息
    var loadError by remember { mutableStateOf<String?>(null) }

    // 协程作用域（在 Composable 生命周期内有效）
    val coroutineScope = rememberCoroutineScope()

    // 加载配置（仅在首次组合时执行一次）
    LaunchedEffect(Unit) {
        try {
            val loaded = DotGitJugglerDirectoryUtils.loadSettings()
            settings = loaded

            // 启动即收敛：把每个已配置规则的项目的钩子和身份同步到设置里的期望状态
            if (loaded.preferences.syncOnLaunch) {
                withContext(Dispatchers.IO) {
                    loaded.projectBindings
                        .filter { it.branches.isNotEmpty() }
                        .forEach { binding -> GitHookUtils.installHook(binding.repoPath, loaded) }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            loadError = e.message ?: "加载配置失败"
        }
    }

    // 保存回调：将修改后的设置持久化到磁盘
    fun saveNewSettings(newSettings: Settings) {
        coroutineScope.launch {
            try {
                DotGitJugglerDirectoryUtils.saveSettings(newSettings)
                settings = newSettings // 更新 UI 状态
            } catch (e: Exception) {
                // 此处可触发 Snackbar 或错误对话框
                println("[Git Juggler] 保存失败: ${e.message}")
            }
        }
    }

    // 手动刷新
    fun reloadSettings() {
        coroutineScope.launch {
            try {
                settings = DotGitJugglerDirectoryUtils.loadSettings()
                loadError = null
            } catch (e: Exception) {
                loadError = e.message ?: "重新加载失败"
            }
        }
    }

    // ⭐ 计算当前主题（基于 settings）
    val currentTheme = settings?.preferences?.theme ?: "system"
    val darkTheme = when (currentTheme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    // 渲染 UI
    if (loadError != null) {
        // 加载失败：显示错误信息
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("⚠️ 配置文件加载失败", style = MaterialTheme.typography.headlineSmall)
                Text("错误: $loadError", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { reloadSettings() }) {
                    Text("重试")
                }
            }
        }
    } else if (settings == null) {
        // 加载中：显示加载动画
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        // 使用 CompositionLocalProvider 包裹 MainScreen
        CompositionLocalProvider(
            LocalSettings provides SettingsContext(
                settings = settings!!,
                saveSettings = ::saveNewSettings,
                reloadSettings = ::reloadSettings
            )
        ) {
            // ⭐ 用 GitJugglerTheme 包裹 MainScreen，传入计算好的 darkTheme
            GitJugglerTheme(darkTheme = darkTheme) {
                MainScreen()
            }
        }
    }
}