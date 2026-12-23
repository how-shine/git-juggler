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
import com.github.howshine.gitjuggler.i18n.AppLanguage
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.i18n.Strings
import com.github.howshine.gitjuggler.i18n.stringsFor
import com.github.howshine.gitjuggler.i18n.stringsForSystem
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.model.hasIdentityConfig
import com.github.howshine.gitjuggler.ui.MainScreen
import com.github.howshine.gitjuggler.ui.theme.GitJugglerTheme
import com.github.howshine.gitjuggler.util.AppLog
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.GitHookUtils
import com.github.howshine.gitjuggler.util.LocalSettings
import com.github.howshine.gitjuggler.util.SettingsContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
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
    // 语言未加载前用系统语言
    val systemStrings = remember { stringsForSystem() }

    // 状态：配置数据
    var settings by remember { mutableStateOf<Settings?>(null) }
    // 状态：加载中的错误信息
    var loadError by remember { mutableStateOf<String?>(null) }
    // 启动同步失败的提示，交给 MainScreen 用 Snackbar 展示
    var startupWarnings by remember { mutableStateOf<List<String>>(emptyList()) }

    val coroutineScope = rememberCoroutineScope()
    val saveMutex = remember { Mutex() }

    LaunchedEffect(Unit) {
        val loaded =
            try {
                withContext(Dispatchers.IO) { DotGitJugglerDirectoryUtils.loadSettings() }
            } catch (e: Exception) {
                AppLog.write("Failed to load settings: ${e.message}")
                loadError = e.message ?: "?"
                return@LaunchedEffect
            }

        settings = loaded
        val strings = stringsFor(AppLanguage.resolve(loaded.preferences.language))

        // 启动即收敛：并发同步每个已配置规则的项目的钩子和身份
        startupWarnings =
            withContext(Dispatchers.IO) {
                val semaphore = Semaphore(4)
                loaded.projectBindings
                    .filter { it.hasIdentityConfig() }
                    .map { binding ->
                        async {
                            semaphore.withPermit {
                                val result = GitHookUtils.installHook(binding.repoPath, loaded)
                                if (result.success) {
                                    null
                                } else {
                                    val reason = result.error?.let { strings.hookError(it) } ?: strings.common.notSet
                                    val message = "${strings.app.startupSyncFailed}: ${binding.repoPath} — $reason"
                                    AppLog.write(message)
                                    message
                                }
                            }
                        }
                    }.awaitAll()
                    .filterNotNull()
            }
    }

    // 保存回调：串行写入磁盘，失败时把原因交给调用方
    suspend fun saveSettings(newSettings: Settings): Result<Unit> =
        saveMutex.withLock {
            runCatching {
                withContext(Dispatchers.IO) { DotGitJugglerDirectoryUtils.saveSettings(newSettings) }
                settings = newSettings // 更新 UI 状态
            }.onFailure {
                AppLog.write("Failed to save settings: ${it.message}")
            }
        }

    suspend fun reloadSettings(): Result<Unit> =
        runCatching {
            settings = withContext(Dispatchers.IO) { DotGitJugglerDirectoryUtils.loadSettings() }
            loadError = null
        }.onFailure {
            AppLog.write("Failed to reload settings: ${it.message}")
            loadError = it.message ?: "?"
        }

    suspend fun resetSettings(strings: Strings) {
        val result = DotGitJugglerDirectoryUtils.backupAndReset()
        if (result.isFailure) {
            val message = strings.saveFailed(result.exceptionOrNull()?.message ?: strings.common.notSet)
            AppLog.write(message)
            loadError = message
            return
        }
        reloadSettings()
    }

    // ⭐ 计算当前主题（基于 settings）
    val currentTheme = settings?.preferences?.theme ?: "system"
    val darkTheme =
        when (currentTheme) {
            "dark" -> true
            "light" -> false
            else -> isSystemInDarkTheme()
        }
    val strings =
        if (settings != null) {
            stringsFor(AppLanguage.resolve(settings!!.preferences.language))
        } else {
            systemStrings
        }

    // 渲染 UI
    if (loadError != null) {
        // 加载失败：显示错误信息
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Text(systemStrings.app.loadFailedTitle, style = MaterialTheme.typography.headlineSmall)
                Text(systemStrings.loadFailedBody(loadError!!), style = MaterialTheme.typography.bodyMedium)
                Text(
                    systemStrings.logPath(AppLog.path()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    systemStrings.app.resetHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Row(modifier = Modifier.padding(top = 12.dp)) {
                    Button(onClick = { coroutineScope.launch { reloadSettings() } }) {
                        Text(systemStrings.common.retry)
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { coroutineScope.launch { resetSettings(systemStrings) } }) {
                        Text(systemStrings.app.resetButton)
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
            LocalStrings provides strings,
            LocalSettings provides
                SettingsContext(
                    settings = settings!!,
                    saveSettings = { newSettings -> saveSettings(newSettings) },
                ),
        ) {
            // ⭐ 用 GitJugglerTheme 包裹 MainScreen，传入计算好的 darkTheme
            GitJugglerTheme(darkTheme = darkTheme) {
                MainScreen(
                    startupWarnings = startupWarnings,
                    onStartupWarningsShown = { startupWarnings = emptyList() },
                )
            }
        }
    }
}
