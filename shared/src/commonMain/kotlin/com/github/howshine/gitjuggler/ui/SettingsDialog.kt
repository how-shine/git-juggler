package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.AppLanguage
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.Preferences
import com.github.howshine.gitjuggler.model.Settings
import kotlinx.coroutines.launch

@Composable
internal fun SettingsDialog(
    preferences: Preferences,
    settingsPath: String,
    /** 返回提示（含级别），成功和失败都用弹窗内提示展示。 */
    onSyncAll: suspend () -> Notice,
    /** 返回 null 表示用户取消。 */
    onExport: suspend () -> Notice?,
    /** 选择并解析导入文件；确认前不修改当前配置。 */
    onPickImport: suspend () -> ImportOutcome,
    /** 用户确认后应用导入配置。 */
    onApplyImport: suspend (Settings) -> Notice,
    onOpenConfigDir: () -> Notice?,
    onOpenLog: () -> Notice?,
    /** 返回 null 表示保存成功；返回字符串表示失败原因。 */
    onSave: suspend (Preferences) -> String?,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    var theme by remember(preferences) { mutableStateOf(preferences.theme) }
    var language by remember(preferences) { mutableStateOf(preferences.language) }
    var syncOnLaunch by remember(preferences) { mutableStateOf(preferences.syncOnLaunch) }
    var autoRefresh by remember(preferences) { mutableStateOf(preferences.autoRefresh) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var busyAction by remember { mutableStateOf<String?>(null) }
    var maintenanceMessage by remember { mutableStateOf<Notice?>(null) }
    var pendingImport by remember { mutableStateOf<Settings?>(null) }
    val scope = rememberCoroutineScope()
    val busy = busyAction != null
    val locked = saving || busy

    fun runMaintenance(
        action: String,
        block: suspend () -> Notice?,
    ) {
        scope.launch {
            busyAction = action
            maintenanceMessage = block()
            busyAction = null
        }
    }

    AlertDialog(
        onDismissRequest = { if (!locked) onDismiss() },
        title = { Text(strings.settings.title) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(strings.settings.theme, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(
                        "system" to strings.settings.themeSystem,
                        "light" to strings.settings.themeLight,
                        "dark" to strings.settings.themeDark,
                    ).forEach { (value, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = theme == value,
                                onClick = { theme = value },
                                enabled = !saving,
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
                        AppLanguage.EN to strings.settings.languageEn,
                    ).forEach { (value, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = language == value,
                                onClick = { language = value },
                                enabled = !saving,
                            )
                            Text(label)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = syncOnLaunch,
                        onCheckedChange = { syncOnLaunch = it },
                        enabled = !saving,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(strings.settings.syncOnLaunch)
                        Text(
                            strings.settings.syncOnLaunchHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = autoRefresh,
                        onCheckedChange = { autoRefresh = it },
                        enabled = !saving,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(strings.settings.autoRefresh)
                        Text(
                            strings.settings.autoRefreshHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(strings.settings.configFile, style = MaterialTheme.typography.labelMedium)
                Text(
                    settingsPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider()
                Text(strings.settings.maintenance, style = MaterialTheme.typography.labelMedium)

                TextButton(
                    onClick = { runMaintenance("sync") { onSyncAll() } },
                    enabled = !locked,
                ) {
                    if (busyAction == "sync") {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (busyAction == "sync") strings.settings.syncing else strings.settings.syncAll)
                }

                TextButton(
                    onClick = { runMaintenance("export") { onExport() } },
                    enabled = !locked,
                ) {
                    Text(strings.settings.exportConfig)
                }

                TextButton(
                    onClick = {
                        scope.launch {
                            busyAction = "import"
                            when (val outcome = onPickImport()) {
                                ImportOutcome.Cancelled -> Unit
                                is ImportOutcome.Error -> maintenanceMessage = outcome.notice
                                is ImportOutcome.Ready -> pendingImport = outcome.settings
                            }
                            busyAction = null
                        }
                    },
                    enabled = !locked,
                ) {
                    Text(strings.settings.importConfig)
                }

                TextButton(
                    onClick = { onOpenConfigDir()?.let { maintenanceMessage = it } },
                    enabled = !saving,
                ) {
                    Text(strings.settings.openConfigDir)
                }

                TextButton(
                    onClick = { onOpenLog()?.let { maintenanceMessage = it } },
                    enabled = !saving,
                ) {
                    Text(strings.settings.openLog)
                }

                maintenanceMessage?.let { NoticeText(it) }

                saveError?.let {
                    NoticeText(Notice(it, NoticeLevel.ERROR))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        saving = true
                        saveError = null
                        val failure =
                            onSave(
                                preferences.copy(
                                    theme = theme,
                                    language = language,
                                    syncOnLaunch = syncOnLaunch,
                                    autoRefresh = autoRefresh,
                                ),
                            )
                        saving = false
                        if (failure == null) {
                            onDismiss()
                        } else {
                            saveError = failure
                        }
                    }
                },
                enabled = !locked,
            ) {
                if (saving) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(strings.common.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !locked) {
                Text(strings.common.cancel)
            }
        },
    )

    pendingImport?.let { imported ->
        AlertDialog(
            onDismissRequest = { if (!busy) pendingImport = null },
            title = { Text(strings.settings.importConfirmTitle) },
            text = {
                Text(
                    strings.importConfirmBody(
                        imported.identities.size,
                        imported.projectBindings.size,
                        imported.projectBindings.sumOf { it.branches.size },
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            busyAction = "applyImport"
                            val notice = onApplyImport(imported)
                            pendingImport = null
                            maintenanceMessage = notice
                            busyAction = null
                        }
                    },
                    enabled = !busy,
                ) {
                    Text(strings.settings.importConfirmButton)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingImport = null },
                    enabled = !busy,
                ) {
                    Text(strings.common.cancel)
                }
            },
        )
    }
}
