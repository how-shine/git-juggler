package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RemoteUrlRule
import com.github.howshine.gitjuggler.util.AppLog
import com.github.howshine.gitjuggler.util.DesktopUtils
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.GitHookUtils
import com.github.howshine.gitjuggler.util.IdGeneratorUtils
import com.github.howshine.gitjuggler.util.LocalSettings
import com.github.howshine.gitjuggler.util.RepoPathUtils
import com.github.howshine.gitjuggler.util.watchRepositories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class RuleRequest(
    val projectPath: String,
    val rule: BranchRule?,
)

private data class RemoteRuleRequest(
    val projectPath: String,
    val rule: RemoteUrlRule?,
)

/**
 * 单窗口主界面：左边项目列表，右边项目详情。
 *
 * 数据和仓库操作编排在 [MainController]；这里只负责布局、弹窗和把事件转发给控制器。
 */
@Composable
fun MainScreen(
    startupWarnings: List<String> = emptyList(),
    onStartupWarningsShown: () -> Unit = {},
) {
    val strings = LocalStrings.current
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val saveSettings = settingsContext.saveSettings
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // 控制器只创建一次，通过 lambda 读取最新的 settings / strings / saveSettings
    val latestSettings by rememberUpdatedState(settings)
    val latestStrings by rememberUpdatedState(strings)
    val latestSaveSettings by rememberUpdatedState(saveSettings)
    val controller =
        remember(scope, snackbarHostState) {
            MainController(
                scope = scope,
                settings = { latestSettings },
                strings = { latestStrings },
                saveSettings = { newSettings -> latestSaveSettings(newSettings) },
                onNotice = { notice -> scope.launch { snackbarHostState.showNotice(notice) } },
            )
        }

    var selectedPath by rememberSaveable {
        mutableStateOf(settings.projectBindings.firstOrNull()?.repoPath)
    }
    var showAddProject by remember { mutableStateOf(false) }
    var ruleRequest by remember { mutableStateOf<RuleRequest?>(null) }
    var remoteRuleRequest by remember { mutableStateOf<RemoteRuleRequest?>(null) }
    var showIdentities by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showPreviewPush by remember { mutableStateOf(false) }
    var pendingRemove by remember { mutableStateOf<ProjectBinding?>(null) }
    var pendingDeleteRule by remember { mutableStateOf<Pair<ProjectBinding, BranchRule>?>(null) }
    var pendingDeleteRemoteRule by remember { mutableStateOf<Pair<ProjectBinding, RemoteUrlRule>?>(null) }
    var pendingUninstall by remember { mutableStateOf(false) }
    var editPathBinding by remember { mutableStateOf<ProjectBinding?>(null) }

    LaunchedEffect(startupWarnings) {
        if (startupWarnings.isEmpty()) return@LaunchedEffect
        startupWarnings.forEach {
            snackbarHostState.showNotice(Notice(it, NoticeLevel.WARNING))
        }
        onStartupWarningsShown()
    }

    LaunchedEffect(settings.projectBindings, settings.identities) {
        controller.refresh(settings)
    }

    // 窗口重新获得焦点时自动刷新：在 IDE 里切完分支回来，状态就是新的
    val windowInfo = LocalWindowInfo.current
    var wasFocused by remember { mutableStateOf(windowInfo.isWindowFocused) }
    LaunchedEffect(windowInfo.isWindowFocused) {
        val focused = windowInfo.isWindowFocused
        if (focused && !wasFocused) {
            controller.refresh(settings, showSpinner = false)
        }
        wasFocused = focused
    }

    // 前台时监听仓库的分支/配置/钩子变化；后台刷新失败只写日志，不弹 Snackbar
    val autoRefresh = settings.preferences.autoRefresh
    val repoPaths = settings.projectBindings.map { it.repoPath }
    LaunchedEffect(repoPaths, windowInfo.isWindowFocused, autoRefresh) {
        if (!autoRefresh || !windowInfo.isWindowFocused || repoPaths.isEmpty()) return@LaunchedEffect
        watchRepositories(repoPaths).collect {
            if (!controller.refreshing) {
                controller.refresh(latestSettings, showSpinner = false, notifyOnError = false)
            }
        }
    }

    // 让“更新于 x 分钟前”实时变化
    var clockTick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            clockTick++
        }
    }
    val lastRefreshLabel =
        controller.lastRefreshMark?.let { mark ->
            val seconds = if (clockTick >= 0) mark.elapsedNow().inWholeSeconds else 0
            strings.updatedAgo(seconds)
        }

    LaunchedEffect(settings.projectBindings) {
        val current = selectedPath
        if (current == null || settings.projectBindings.none { RepoPathUtils.matches(it.repoPath, current) }) {
            selectedPath = settings.projectBindings.firstOrNull()?.repoPath
        }
    }

    val selectedBinding =
        settings.projectBindings.find {
            selectedPath != null && RepoPathUtils.matches(it.repoPath, selectedPath!!)
        }
    val selectedStatus = selectedBinding?.let { controller.statuses[it.repoPath] }

    Scaffold(
        snackbarHost = { AppSnackbarHost(snackbarHostState) },
    ) { contentPadding ->
        Row(
            Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            ProjectSidebar(
                bindings = settings.projectBindings,
                statuses = controller.statuses,
                selectedPath = selectedBinding?.repoPath,
                onSelect = { selectedPath = it },
                onAddProject = { showAddProject = true },
                onManageIdentities = { showIdentities = true },
                onOpenSettings = { showSettings = true },
                modifier = Modifier.width(300.dp),
            )
            VerticalDivider()
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (selectedBinding == null) {
                    EmptyState(
                        hasIdentities = settings.identities.isNotEmpty(),
                        onAddProject = { showAddProject = true },
                        onManageIdentities = { showIdentities = true },
                    )
                } else {
                    ProjectDetail(
                        binding = selectedBinding,
                        status = selectedStatus,
                        identities = settings.identities,
                        refreshing = controller.refreshing,
                        lastRefreshLabel = lastRefreshLabel,
                        onRefresh = { scope.launch { controller.refresh(settings) } },
                        onRepair = {
                            scope.launch {
                                val result = GitHookUtils.installHook(selectedBinding.repoPath, settings)
                                if (result.success) {
                                    controller.notify(strings.detail.repairSuccess, NoticeLevel.SUCCESS)
                                } else {
                                    controller.notify(strings.hookMessage(result.error))
                                }
                                controller.refresh(settings)
                            }
                        },
                        onDiagnostics = { showDiagnostics = true },
                        onPreviewPush = { showPreviewPush = true },
                        onAddRule = { ruleRequest = RuleRequest(selectedBinding.repoPath, null) },
                        onEditRule = { rule -> ruleRequest = RuleRequest(selectedBinding.repoPath, rule) },
                        onDeleteRule = { rule ->
                            pendingDeleteRule = selectedBinding to rule
                        },
                        onFallbackIdentityChange = { identityId ->
                            controller.updateProject(
                                selectedBinding,
                                successMessage = strings.detail.fallbackSaved,
                            ) { it.copy(fallbackIdentityId = identityId) }
                        },
                        onAddRemoteRule = {
                            remoteRuleRequest = RemoteRuleRequest(selectedBinding.repoPath, null)
                        },
                        onEditRemoteRule = { rule ->
                            remoteRuleRequest = RemoteRuleRequest(selectedBinding.repoPath, rule)
                        },
                        onDeleteRemoteRule = { rule ->
                            pendingDeleteRemoteRule = selectedBinding to rule
                        },
                        onGuardModeChange = { mode ->
                            controller.updateProject(
                                selectedBinding,
                                successMessage = strings.guardModeChanged(mode),
                            ) { it.copy(guardMode = mode) }
                        },
                        onIdentityModeChange = { mode ->
                            controller.updateProject(
                                selectedBinding,
                                successMessage = strings.identityModeSwitched(mode),
                            ) { it.copy(identityMode = mode) }
                        },
                        onOpenFolder = { DesktopUtils.openDirectory(selectedBinding.repoPath) },
                        onEditPath = { editPathBinding = selectedBinding },
                        onUninstallHooks = { pendingUninstall = true },
                        onRemoveProject = { pendingRemove = selectedBinding },
                    )
                }
            }
        }
    }

    if (showAddProject) {
        AddProjectDialog(
            existingPaths = settings.projectBindings.map { it.repoPath },
            onDismiss = { showAddProject = false },
            onConfirm = { path ->
                val updated =
                    settings.copy(
                        projectBindings = settings.projectBindings + ProjectBinding(repoPath = path),
                    )
                val saved = saveSettings(updated)
                if (saved.isFailure) {
                    strings.saveFailed(saved.exceptionOrNull()?.message ?: strings.common.notSet)
                } else {
                    selectedPath = path
                    controller.notify(strings.detail.projectAdded, NoticeLevel.SUCCESS)
                    controller.refresh(updated)
                    null
                }
            },
        )
    }

    ruleRequest?.let { request ->
        val targetBinding = settings.projectBindings.find { it.repoPath == request.projectPath }
        val existingRule = request.rule
        RuleDialog(
            repoPath = request.projectPath,
            existingRule = existingRule,
            usedBranches = targetBinding?.branches?.map { it.branchName } ?: emptyList(),
            identities = settings.identities,
            onDismiss = { ruleRequest = null },
            onSave = { branch, identityId ->
                if (targetBinding != null) {
                    val updatedBranches =
                        if (existingRule == null) {
                            targetBinding.branches +
                                BranchRule(
                                    id = IdGeneratorUtils.generateId(),
                                    branchName = branch,
                                    identityId = identityId,
                                )
                        } else {
                            targetBinding.branches.map {
                                if (it.id == existingRule.id) {
                                    it.copy(branchName = branch, identityId = identityId)
                                } else {
                                    it
                                }
                            }
                        }
                    controller.updateProject(
                        targetBinding,
                        successMessage = strings.detail.ruleSaved,
                    ) { it.copy(branches = updatedBranches) }
                }
                ruleRequest = null
            },
            onDelete =
                if (existingRule != null && targetBinding != null) {
                    {
                        pendingDeleteRule = targetBinding to existingRule
                        ruleRequest = null
                    }
                } else {
                    null
                },
        )
    }

    remoteRuleRequest?.let { request ->
        val targetBinding = settings.projectBindings.find { it.repoPath == request.projectPath }
        val existingRule = request.rule
        RemoteRuleDialog(
            existingRule = existingRule,
            usedPatterns = targetBinding?.remoteRules?.map { it.urlPattern } ?: emptyList(),
            identities = settings.identities,
            remoteUrls = selectedStatus?.remoteUrls ?: emptyList(),
            onDismiss = { remoteRuleRequest = null },
            onSave = { urlPattern, identityId ->
                if (targetBinding != null) {
                    val updatedRules =
                        if (existingRule == null) {
                            targetBinding.remoteRules +
                                RemoteUrlRule(
                                    id = IdGeneratorUtils.generateId(),
                                    urlPattern = urlPattern,
                                    identityId = identityId,
                                )
                        } else {
                            targetBinding.remoteRules.map {
                                if (it.id == existingRule.id) {
                                    it.copy(urlPattern = urlPattern, identityId = identityId)
                                } else {
                                    it
                                }
                            }
                        }
                    controller.updateProject(
                        targetBinding,
                        successMessage = strings.detail.remoteRuleSaved,
                    ) { it.copy(remoteRules = updatedRules) }
                }
                remoteRuleRequest = null
            },
            onDelete =
                if (existingRule != null && targetBinding != null) {
                    {
                        pendingDeleteRemoteRule = targetBinding to existingRule
                        remoteRuleRequest = null
                    }
                } else {
                    null
                },
        )
    }

    if (showIdentities) {
        IdentitiesDialog(
            identities = settings.identities,
            bindings = settings.projectBindings,
            onUpdate = { updatedIdentities ->
                val updated = settings.copy(identities = updatedIdentities)
                val saved = saveSettings(updated)
                if (saved.isFailure) {
                    strings.saveFailed(saved.exceptionOrNull()?.message ?: strings.common.notSet)
                } else {
                    val errors = controller.syncHooks(updated, null)
                    controller.refresh(updated, showSpinner = false)
                    errors.firstOrNull()
                }
            },
            onDismiss = { showIdentities = false },
        )
    }

    if (showSettings) {
        SettingsDialog(
            preferences = settings.preferences,
            settingsPath = DotGitJugglerDirectoryUtils.getSettingsPath(),
            onSyncAll = { controller.syncAll() },
            onExport = {
                val path =
                    withContext(Dispatchers.IO) {
                        DesktopUtils.pickSaveFile(strings.settings.exportTitle, "git-juggler-settings.json")
                    }
                if (path == null) {
                    null
                } else {
                    val result = DotGitJugglerDirectoryUtils.exportSettings(settings, path)
                    if (result.isSuccess) {
                        Notice(strings.exportSuccess(path), NoticeLevel.SUCCESS)
                    } else {
                        Notice(
                            strings.exportFailed(result.exceptionOrNull()?.message ?: strings.common.notSet),
                            NoticeLevel.ERROR,
                        )
                    }
                }
            },
            onPickImport = {
                val path =
                    withContext(Dispatchers.IO) {
                        DesktopUtils.pickFile(strings.settings.importTitle)
                    }
                if (path == null) {
                    ImportOutcome.Cancelled
                } else {
                    val result = DotGitJugglerDirectoryUtils.importSettings(path)
                    val error = result.error
                    val imported = result.settings
                    when {
                        error != null ->
                            ImportOutcome.Error(
                                Notice(strings.importError(error), NoticeLevel.ERROR),
                            )
                        imported == null ->
                            ImportOutcome.Error(
                                Notice(strings.errors.importInvalidContent, NoticeLevel.ERROR),
                            )
                        else -> ImportOutcome.Ready(imported)
                    }
                }
            },
            onApplyImport = { imported -> controller.applyImport(imported) },
            onOpenConfigDir = {
                val dir = DotGitJugglerDirectoryUtils.getConfigDirPath()
                if (DesktopUtils.openDirectory(dir)) {
                    null
                } else {
                    Notice(strings.openFailed(dir), NoticeLevel.ERROR)
                }
            },
            onOpenLog = {
                AppLog.ensureExists()
                val path = AppLog.path()
                if (DesktopUtils.openFile(path)) {
                    null
                } else {
                    Notice(strings.openFailed(path), NoticeLevel.ERROR)
                }
            },
            onSave = { preferences ->
                val saved = saveSettings(settings.copy(preferences = preferences))
                if (saved.isFailure) {
                    strings.saveFailed(saved.exceptionOrNull()?.message ?: strings.common.notSet)
                } else {
                    null
                }
            },
            onDismiss = { showSettings = false },
        )
    }

    if (showDiagnostics && selectedBinding != null) {
        DiagnosticsDialog(
            binding = selectedBinding,
            status = selectedStatus,
            onDismiss = { showDiagnostics = false },
        )
    }

    if (showPreviewPush && selectedBinding != null) {
        PushPreviewDialog(
            repoPath = selectedBinding.repoPath,
            binding = selectedBinding,
            identities = settings.identities,
            currentBranch = selectedStatus?.currentBranch,
            remoteUrls = selectedStatus?.remoteUrls ?: emptyList(),
            onDismiss = { showPreviewPush = false },
        )
    }

    editPathBinding?.let { binding ->
        AddProjectDialog(
            existingPaths =
                settings.projectBindings
                    .map { it.repoPath }
                    .filterNot { RepoPathUtils.matches(it, binding.repoPath) },
            initialPath = binding.repoPath,
            title = strings.addProject.editTitle,
            confirmLabel = strings.addProject.confirmSave,
            onDismiss = { editPathBinding = null },
            onConfirm = { newPath ->
                val updated =
                    settings.copy(
                        projectBindings =
                            settings.projectBindings.map {
                                if (it.repoPath == binding.repoPath) it.copy(repoPath = newPath) else it
                            },
                    )
                val saved = saveSettings(updated)
                if (saved.isFailure) {
                    strings.saveFailed(saved.exceptionOrNull()?.message ?: strings.common.notSet)
                } else {
                    if (!RepoPathUtils.matches(binding.repoPath, newPath)) {
                        withContext(Dispatchers.IO) { GitHookUtils.uninstallHook(binding.repoPath) }
                    }
                    val errors = controller.syncHooks(updated, newPath)
                    selectedPath = newPath
                    controller.refresh(updated)
                    val hookError = errors.firstOrNull()
                    if (hookError != null) {
                        controller.notify(hookError)
                    } else {
                        controller.notify(strings.detail.projectPathUpdated, NoticeLevel.SUCCESS)
                    }
                    null
                }
            },
        )
    }

    pendingDeleteRule?.let { (binding, rule) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRule = null },
            title = { Text(strings.detail.branchRules) },
            text = { Text(strings.ruleDeleteConfirm(rule.branchName)) },
            confirmButton = {
                Button(
                    onClick = {
                        val updated =
                            settings.copy(
                                projectBindings =
                                    settings.projectBindings.map {
                                        if (it.repoPath == binding.repoPath) {
                                            it.copy(branches = it.branches.filterNot { r -> r.id == rule.id })
                                        } else {
                                            it
                                        }
                                    },
                            )
                        pendingDeleteRule = null
                        controller.persist(updated, binding.repoPath, successMessage = strings.detail.ruleDeleted)
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                        ),
                ) {
                    Text(strings.common.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRule = null }) { Text(strings.common.cancel) }
            },
        )
    }

    pendingDeleteRemoteRule?.let { (binding, rule) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRemoteRule = null },
            title = { Text(strings.detail.remoteRuleDeleteTitle) },
            text = { Text(strings.remoteRuleDeleteConfirm(rule.urlPattern)) },
            confirmButton = {
                Button(
                    onClick = {
                        val updated =
                            settings.copy(
                                projectBindings =
                                    settings.projectBindings.map {
                                        if (it.repoPath == binding.repoPath) {
                                            it.copy(remoteRules = it.remoteRules.filterNot { r -> r.id == rule.id })
                                        } else {
                                            it
                                        }
                                    },
                            )
                        pendingDeleteRemoteRule = null
                        controller.persist(
                            updated,
                            binding.repoPath,
                            successMessage = strings.detail.remoteRuleDeleted,
                        )
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                        ),
                ) {
                    Text(strings.common.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRemoteRule = null }) {
                    Text(strings.common.cancel)
                }
            },
        )
    }

    if (pendingUninstall) {
        selectedBinding?.let { binding ->
            AlertDialog(
                onDismissRequest = { pendingUninstall = false },
                title = { Text(strings.detail.uninstallHooks) },
                text = { Text(strings.detail.uninstallConfirm) },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingUninstall = false
                            scope.launch {
                                val result = GitHookUtils.uninstallHook(binding.repoPath)
                                if (result.success) {
                                    controller.notify(strings.errors.uninstallSuccess, NoticeLevel.SUCCESS)
                                } else {
                                    controller.notify(strings.hookMessage(result.error))
                                }
                                controller.refresh(settings)
                            }
                        },
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                            ),
                    ) {
                        Text(strings.common.uninstall)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingUninstall = false }) { Text(strings.common.cancel) }
                },
            )
        }
    }

    pendingRemove?.let { binding ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(strings.detail.removeProject) },
            text = { Text(strings.projectRemoveConfirm(binding.repoPath)) },
            confirmButton = {
                Button(
                    onClick = {
                        val updated =
                            settings.copy(
                                projectBindings =
                                    settings.projectBindings.filterNot {
                                        it.repoPath == binding.repoPath
                                    },
                            )
                        controller.persist(
                            updated,
                            binding.repoPath,
                            successMessage = strings.detail.projectRemoved,
                        )
                        if (selectedBinding?.repoPath == binding.repoPath) {
                            selectedPath = null
                        }
                        pendingRemove = null
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                        ),
                ) {
                    Text(strings.common.remove)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text(strings.common.cancel) }
            },
        )
    }
}

@Composable
private fun EmptyState(
    hasIdentities: Boolean,
    onAddProject: () -> Unit,
    onManageIdentities: () -> Unit,
) {
    val strings = LocalStrings.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Default.FolderOpen,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            )
            Text(strings.sidebar.empty, style = MaterialTheme.typography.titleMedium)
            Text(
                strings.sidebar.emptyHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onAddProject) { Text(strings.common.addProject) }
            if (!hasIdentities) {
                TextButton(onClick = onManageIdentities) { Text(strings.sidebar.firstIdentityHint) }
            }
        }
    }
}
