package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.Preferences

@Composable
internal fun SettingsDialog(
    preferences: Preferences,
    settingsPath: String,
    onSyncAll: () -> Unit,
    onSave: (Preferences) -> Unit,
    onDismiss: () -> Unit,
) {
    var theme by remember { mutableStateOf(preferences.theme) }
    var syncOnLaunch by remember { mutableStateOf(preferences.syncOnLaunch) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("主题", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(
                        "system" to "跟随系统",
                        "light" to "亮色",
                        "dark" to "暗色"
                    ).forEach { (value, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = theme == value,
                                onClick = { theme = value }
                            )
                            Text(label)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = syncOnLaunch,
                        onCheckedChange = { syncOnLaunch = it }
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("启动时自动同步")
                        Text(
                            "重新安装钩子并应用当前分支身份",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text("配置文件", style = MaterialTheme.typography.labelMedium)
                Text(
                    settingsPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()
                Text("维护", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = onSyncAll) {
                    Text("立即同步所有项目")
                }
                Text(
                    "重新安装钩子并应用当前分支身份。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(preferences.copy(theme = theme, syncOnLaunch = syncOnLaunch))
                }
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
