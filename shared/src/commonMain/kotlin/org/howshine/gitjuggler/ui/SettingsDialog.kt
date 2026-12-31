package org.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.howshine.gitjuggler.AppInfo
import org.howshine.gitjuggler.getPlatform
import org.howshine.gitjuggler.i18n.AppLanguage
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.model.Preferences
import org.howshine.gitjuggler.util.UpdateCheckResult
import org.howshine.gitjuggler.util.UpdateChecker

@Composable
internal fun SettingsDialog(
    preferences: Preferences,
    settingsPath: String,
    /** 返回提示（含级别），成功和失败都用弹窗内提示展示。 */
    onSyncAll: suspend () -> Notice,
    onOpenConfigDir: () -> Notice?,
    onOpenLog: () -> Notice?,
    onOpenRepo: () -> Notice?,
    onOpenLicense: () -> Notice?,
    onOpenReleasePage: (String) -> Notice? = { null },
    onCheckUpdate: suspend (String) -> UpdateCheckResult = { UpdateChecker.checkForUpdate(it) },
    /** 返回 null 表示保存成功；返回字符串表示失败原因。 */
    onSave: suspend (Preferences) -> String?,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    var theme by remember(preferences) { mutableStateOf(preferences.theme) }
    var language by remember(preferences) { mutableStateOf(preferences.language) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var busyAction by remember { mutableStateOf<String?>(null) }
    var maintenanceMessage by remember { mutableStateOf<Notice?>(null) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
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

                Text(strings.settings.configFile, style = MaterialTheme.typography.labelMedium)
                Text(
                    settingsPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider()
                Text(strings.settings.maintenance, style = MaterialTheme.typography.labelMedium)

                OutlinedButton(
                    onClick = { runMaintenance("sync") { onSyncAll() } },
                    enabled = !locked,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (busyAction == "sync") {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (busyAction == "sync") strings.settings.syncing else strings.settings.syncAll)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onOpenConfigDir()?.let { maintenanceMessage = it } },
                        enabled = !saving,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.settings.openConfigDir)
                    }
                    OutlinedButton(
                        onClick = { onOpenLog()?.let { maintenanceMessage = it } },
                        enabled = !saving,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.settings.openLog)
                    }
                }

                HorizontalDivider()
                Text(strings.settings.about, style = MaterialTheme.typography.labelMedium)
                Text(
                    "Git Juggler v${AppInfo.VERSION}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    getPlatform().name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    strings.settings.license,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                busyAction = "update"
                                updateResult = onCheckUpdate(AppInfo.VERSION)
                                busyAction = null
                            }
                        },
                        enabled = !locked,
                    ) {
                        if (busyAction == "update") {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            if (busyAction == "update") {
                                strings.settings.checkingUpdate
                            } else {
                                strings.settings.checkUpdate
                            },
                        )
                    }
                    TextButton(
                        onClick = { onOpenRepo()?.let { maintenanceMessage = it } },
                        enabled = !saving,
                    ) {
                        Text(strings.settings.openRepo)
                    }
                    TextButton(
                        onClick = { onOpenLicense()?.let { maintenanceMessage = it } },
                        enabled = !saving,
                    ) {
                        Text(strings.settings.openLicense)
                    }
                }

                updateResult?.let { result ->
                    when (result) {
                        is UpdateCheckResult.UpToDate -> {
                            NoticeText(
                                Notice(strings.updateUpToDate(result.currentVersion), NoticeLevel.INFO),
                            )
                        }

                        is UpdateCheckResult.UpdateAvailable -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                NoticeText(
                                    Notice(
                                        strings.updateAvailable(result.latestVersion, result.currentVersion),
                                        NoticeLevel.INFO,
                                    ),
                                )
                                TextButton(
                                    onClick = {
                                        maintenanceMessage = null
                                        onOpenReleasePage(result.releaseUrl)?.let { maintenanceMessage = it }
                                    },
                                    enabled = !saving,
                                ) {
                                    Text(strings.settings.openReleasePage)
                                }
                            }
                        }

                        UpdateCheckResult.NoRelease -> {
                            NoticeText(Notice(strings.settings.updateNoRelease, NoticeLevel.INFO))
                        }

                        is UpdateCheckResult.Failed -> {
                            NoticeText(Notice(strings.updateCheckFailed(result.detail), NoticeLevel.ERROR))
                        }
                    }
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
}
