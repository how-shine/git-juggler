package com.github.howshine.gitjuggler

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.ui.MainScreen
import com.github.howshine.gitjuggler.ui.theme.GitJugglerTheme
import com.github.howshine.gitjuggler.util.AppLog
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.GitHookUtils
import com.github.howshine.gitjuggler.util.LocalSettings
import com.github.howshine.gitjuggler.util.SettingsContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * 应用根 Composable
 *
 * 职责：
 * 1. 加载配置（仅在首次组合时执行一次）。
 * 2. 将配置持有为可变状态（State），当子组件修改配置时，通知 UI 刷新。
 * 3. 提供保存回调函数，子组件可通过该函数持久化修改。
 *
 * 配置加载失败与「启动同步失败」是两件事：后者不应该把整个界面变成错误页，
 * 而是收集成提示交给 MainScreen 展示。
 */
@Composable
fun App() {
    // 状态：配置数据
    var settings by remember { mutableStateOf<Settings?>(null) }
    // 状态：加载中的错误信息
    var loadError by remember { mutableStateOf<String?>(null) }
    // 启动同步失败的提示，交给 MainScreen 用 Snackbar 展示
    var startupWarnings by remember { mutableStateOf<List<String>>(emptyList()) }

    val coroutineScope = rememberCoroutineScope()
    val saveMutex = remember { Mutex() }

    LaunchedEffect(Unit) {
        val loaded = try {
            withContext(Dispatchers.IO) { DotGitJugglerDirectoryUtils.loadSettings() }
        } catch (e: Exception) {
            AppLog.write("加载配置失败: ${e.message}")
            loadError = e.message ?: "加载配置失败"
            return@LaunchedEffect
        }

        settings = loaded

        // 启动即收敛：把每个已配置规则的项目的钩子和身份同步到设置里的期望状态
        if (loaded.preferences.syncOnLaunch) {
            startupWarnings = withContext(Dispatchers.IO) {
                loaded.projectBindings
                    .filter { it.branches.isNotEmpty() }
                    .mapNotNull { binding ->
                        val result = GitHookUtils.installHook(binding.repoPath, loaded)
                        if (result.success) {
                            null
                        } else {
                            val message = "启动同步失败：${binding.repoPath} — ${result.message}"
                            AppLog.write(message)
                            message
                        }
                    }
            }
        }
    }

    // 保存回调：串行写入磁盘，失败时把原因交给调用方
    suspend fun saveSettings(newSettings: Settings): Result<Unit> = saveMutex.withLock {
        runCatching {
            withContext(Dispatchers.IO) { DotGitJugglerDirectoryUtils.saveSettings(newSettings) }
            settings = newSettings // 更新 UI 状态
        }.onFailure {
            AppLog.write("保存配置失败: ${it.message}")
        }
    }

    suspend fun reloadSettings(): Result<Unit> = runCatching {
        settings = withContext(Dispatchers.IO) { DotGitJugglerDirectoryUtils.loadSettings() }
        loadError = null
    }.onFailure {
        AppLog.write("重新加载配置失败: ${it.message}")
        loadError = it.message ?: "重新加载失败"
    }

    suspend fun resetSettings() {
        val result = DotGitJugglerDirectoryUtils.backupAndReset()
        if (result.isFailure) {
            val message = "重置失败：${result.exceptionOrNull()?.message ?: "未知错误"}"
            AppLog.write(message)
            loadError = message
            return
        }
        reloadSettings()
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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text("⚠️ 配置文件加载失败", style = MaterialTheme.typography.headlineSmall)
                Text("错误: $loadError", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "日志: ${AppLog.path()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "重置会把损坏的文件备份为 settings.json.bak-<时间戳>，再写入一份空配置。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(modifier = Modifier.padding(top = 12.dp)) {
                    Button(onClick = { coroutineScope.launch { reloadSettings() } }) {
                        Text("重试")
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { coroutineScope.launch { resetSettings() } }) {
                        Text("备份并重置")
                    }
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
                saveSettings = { newSettings -> saveSettings(newSettings) },
                reloadSettings = { reloadSettings() }
            )
        ) {
            // ⭐ 用 GitJugglerTheme 包裹 MainScreen，传入计算好的 darkTheme
            GitJugglerTheme(darkTheme = darkTheme) {
                MainScreen(
                    startupWarnings = startupWarnings,
                    onStartupWarningsShown = { startupWarnings = emptyList() }
                )
            }
        }
    }
}
