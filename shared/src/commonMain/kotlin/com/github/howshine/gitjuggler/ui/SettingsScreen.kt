package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.util.LocalSettings
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val saveSettings = settingsContext.saveSettings
    val scope = rememberCoroutineScope()

    // 本地状态（临时的，保存时才写入）
    var tempPreferences by remember { mutableStateOf(settings.preferences) }
    var saveStatus by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 标题
        Text(
            text = "⚙️ 偏好设置",
            style = MaterialTheme.typography.headlineMedium
        )
        HorizontalDivider()

        // 1. 主题设置
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🎨 主题", style = MaterialTheme.typography.titleMedium)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 三个单选按钮
                    ThemeRadioButton(
                        label = "跟随系统",
                        value = "system",
                        selected = tempPreferences.theme == "system",
                        onClick = { tempPreferences = tempPreferences.copy(theme = "system") }
                    )
                    ThemeRadioButton(
                        label = "亮色",
                        value = "light",
                        selected = tempPreferences.theme == "light",
                        onClick = { tempPreferences = tempPreferences.copy(theme = "light") }
                    )
                    ThemeRadioButton(
                        label = "暗色",
                        value = "dark",
                        selected = tempPreferences.theme == "dark",
                        onClick = { tempPreferences = tempPreferences.copy(theme = "dark") }
                    )
                }
            }
        }

        // 2. 备份设置
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("💾 备份", style = MaterialTheme.typography.titleMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("最大备份数:", style = MaterialTheme.typography.bodyMedium)
                    // 数字输入框（或滑块）
                    OutlinedTextField(
                        value = tempPreferences.maxBackupCount.toString(),
                        onValueChange = { newValue ->
                            val intValue = newValue.toIntOrNull()
                            if (intValue != null && intValue in 1..100) {
                                tempPreferences = tempPreferences.copy(maxBackupCount = intValue)
                            }
                        },
                        modifier = Modifier.width(80.dp),
                        singleLine = true,
                        label = { Text("数量") }
                    )
                    Text("(1~100)", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    text = "备份文件保存在 ~/.git-juggler/backups/",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3. 自动化设置
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🤖 自动化", style = MaterialTheme.typography.titleMedium)

                // 自动安装钩子
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("自动安装 pre-commit 钩子", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "打开项目时自动安装钩子（需已配置分支规则）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = tempPreferences.autoInstallHook,
                        onCheckedChange = {
                            tempPreferences = tempPreferences.copy(autoInstallHook = it)
                        }
                    )
                }

                // 自动应用 SSH Config
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("自动应用 SSH Config", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "启动时自动生成 ~/.ssh/config 和 Git URL 重写",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = tempPreferences.autoApplySshConfig,
                        onCheckedChange = {
                            tempPreferences = tempPreferences.copy(autoApplySshConfig = it)
                        }
                    )
                }

                // HTTPS 缓存清理（已有）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("自动清理 HTTPS 缓存", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "切换远程账户时清除旧凭证缓存",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = tempPreferences.enableHttpsCacheClean,
                        onCheckedChange = {
                            tempPreferences = tempPreferences.copy(enableHttpsCacheClean = it)
                        }
                    )
                }
            }
        }

        // 保存按钮
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = {
                    scope.launch {
                        try {
                            // 更新 settings 并保存
                            saveSettings(settings.copy(preferences = tempPreferences))
                            saveStatus = "✅ 偏好设置已保存"
                        } catch (e: Exception) {
                            saveStatus = "❌ 保存失败: ${e.message}"
                        }
                    }
                }
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("保存设置")
            }
        }

        if (saveStatus != null) {
            Text(
                text = saveStatus!!,
                style = MaterialTheme.typography.bodySmall,
                color = if (saveStatus!!.contains("✅")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * 主题单选按钮（封装）
 */
@Composable
fun ThemeRadioButton(
    label: String,
    value: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick
        )
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}