package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.AppLanguage
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.Preferences
import kotlinx.coroutines.launch

@Composable
internal fun SettingsDialog(
    preferences: Preferences,
    settingsPath: String,
    /** 返回给用户看的结果文本。 */
    onSyncAll: suspend () -> String,
    /** 返回 null 表示保存成功；返回字符串表示失败原因。 */
    onSave: suspend (Preferences) -> String?,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    var theme by remember(preferences) { mutableStateOf(preferences.theme) }
    var language by remember(preferences) { mutableStateOf(preferences.language) }
    var syncOnLaunch by remember(preferences) { mutableStateOf(preferences.syncOnLaunch) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var syncing by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!saving && !syncing) onDismiss() },
        title = { Text(strings.settings.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.settings.theme, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(
                        "system" to strings.settings.themeSystem,
                        "light" to strings.settings.themeLight,
                        "dark" to strings.settings.themeDark
                    ).forEach { (value, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = theme == value,
                                onClick = { theme = value },
                                enabled = !saving
                            )
                            Text(label)
                        }
                    }
                }

                Text(strings.settings.language, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(
                        AppLanguage.SYSTEM to strings.settings.languageSystem,
                        AppLanguage.ZH to strings.settings.languageZh,
                        AppLanguage.EN to strings.settings.languageEn
                    ).forEach { (value, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = language == value,
                                onClick = { language = value },
                                enabled = !saving
                            )
                            Text(label)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = syncOnLaunch,
                        onCheckedChange = { syncOnLaunch = it },
                        enabled = !saving
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(strings.settings.syncOnLaunch)
                        Text(
                            strings.settings.syncOnLaunchHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(strings.settings.configFile, style = MaterialTheme.typography.labelMedium)
                Text(
                    settingsPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()
                Text(strings.settings.maintenance, style = MaterialTheme.typography.labelMedium)
                TextButton(
                    onClick = {
                        scope.launch {
                            syncing = true
                            syncMessage = null
                            syncMessage = onSyncAll()
                            syncing = false
                        }
                    },
                    enabled = !syncing && !saving
                ) {
                    if (syncing) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (syncing) strings.settings.syncing else strings.settings.syncAll)
                }
                syncMessage?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                saveError?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        saving = true
                        saveError = null
                        val failure = onSave(
                            preferences.copy(
                                theme = theme,
                                language = language,
                                syncOnLaunch = syncOnLaunch
                            )
                        )
                        saving = false
                        if (failure == null) {
                            onDismiss()
                        } else {
                            saveError = failure
                        }
                    }
                },
                enabled = !saving && !syncing
            ) {
                if (saving) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(strings.common.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving && !syncing) {
                Text(strings.common.cancel)
            }
        }
    )
}
