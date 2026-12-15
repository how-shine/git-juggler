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
import com.github.howshine.gitjuggler.i18n.Strings
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RemoteUrlRule
import com.github.howshine.gitjuggler.model.RepoStatus
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.model.hasIdentityConfig
import com.github.howshine.gitjuggler.util.AppLog
import com.github.howshine.gitjuggler.util.DesktopUtils
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.GitHookUtils
import com.github.howshine.gitjuggler.util.GitRepositoryUtils
import com.github.howshine.gitjuggler.util.HookResult
import com.github.howshine.gitjuggler.util.IdGeneratorUtils
import com.github.howshine.gitjuggler.util.LocalSettings
import com.github.howshine.gitjuggler.util.RepoPathUtils
import com.github.howshine.gitjuggler.util.watchRepositories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.time.TimeMark
import kotlin.time.TimeSource

private data class RuleRequest(
    val projectPath: String,
    val rule: BranchRule?,
)

private data class RemoteRuleRequest(
    val projectPath: String,
    val rule: RemoteUrlRule?,
)

private fun Strings.hookMessage(result: HookResult): String =
    result.error?.let { hookError(it) } ?: common.notSet

/**
 * 单窗口主界面：左边项目列表，右边项目详情。
 *
 * 所有会失败的操作（保存配置、装/卸钩子、刷新状态）都通过 Snackbar 提示，
 * 同时写入 AppLog，避免打包后“点了没反应”。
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

    var statuses by remember { mutableStateOf<Map<String, RepoStatus>>(emptyMap()) }
    var refreshing by remember { mutableStateOf(false) }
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
    var lastRefreshMark by remember { mutableStateOf<TimeMark?>(null) }

    fun notify(notice: Notice) {
        scope.launch { snackbarHostState.showNotice(notice) }
    }

    fun notify(message: String, level: NoticeLevel = NoticeLevel.ERROR) {
        notify(Notice(message, level))
    }

    LaunchedEffect(startupWarnings) {
        if (startupWarnings.isEmpty()) return@LaunchedEffect
        startupWarnings.forEach {
            snackbarHostState.showNotice(Notice(it, NoticeLevel.WARNING))
        }
        onStartupWarningsShown()
    }

    suspend fun refresh(
        useSettings: Settings,
        showSpinner: Boolean = true,
        notifyOnError: Boolean = true,
    ) {
        if (showSpinner) refreshing = true
        try {
            statuses = withContext(Dispatchers.IO) {
                // 项目多时并行读取，同时限制并发，避免一次开太多 git 进程
                val semaphore = Semaphore(4)
                useSettings.projectBindings.map { binding ->
                    async {
                        semaphore.withPermit {
                            val snapshot = GitRepositoryUtils.readSnapshot(binding.repoPath)
                            val hooks = GitHookUtils.inspectHooks(binding.repoPath)
                            binding.repoPath to buildRepoStatus(binding, useSettings.identities, snapshot, hooks)
                        }
                    }
                }.awaitAll().toMap()
            }
            lastRefreshMark = TimeSource.Monotonic.markNow()
        } catch (e: Exception) {
            AppLog.write("刷新仓库状态失败: ${e.message}")
            if (notifyOnError) {
                notify(strings.refreshFailed(e.message ?: strings.common.notSet))
            }
        } finally {
            refreshing = false
        }
    }

    LaunchedEffect(settings.projectBindings, settings.identities) {
        refresh(settings)
    }

    // 窗口重新获得焦点时自动刷新：在 IDE 里切完分支回来，状态就是新的
    val windowInfo = LocalWindowInfo.current
    var wasFocused by remember { mutableStateOf(windowInfo.isWindowFocused) }
    LaunchedEffect(windowInfo.isWindowFocused) {
        val focused = windowInfo.isWindowFocused
        if (focused && !wasFocused) {
            refresh(settings, showSpinner = false)
        }
        wasFocused = focused
    }

    // 前台时监听仓库的分支/配置/钩子变化；后台刷新失败只写日志，不弹 Snackbar
    val autoRefresh = settings.preferences.autoRefresh
    val repoPaths = settings.projectBindings.map { it.repoPath }
    val latestSettings by rememberUpdatedState(settings)
    val latestRefreshing by rememberUpdatedState(refreshing)
    LaunchedEffect(repoPaths, windowInfo.isWindowFocused, autoRefresh) {
        if (!autoRefresh || !windowInfo.isWindowFocused || repoPaths.isEmpty()) return@LaunchedEffect
        watchRepositories(repoPaths).collect {
            if (!latestRefreshing) {
                refresh(latestSettings, showSpinner = false, notifyOnError = false)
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
    val lastRefreshLabel = lastRefreshMark?.let { mark ->
        val seconds = if (clockTick >= 0) mark.elapsedNow().inWholeSeconds else 0
        strings.updatedAgo(seconds)
    }

    LaunchedEffect(settings.projectBindings) {
        val current = selectedPath
        if (current == null || settings.projectBindings.none { RepoPathUtils.matches(it.repoPath, current) }) {
            selectedPath = settings.projectBindings.firstOrNull()?.repoPath
        }
    }

    /** 按最新配置同步钩子；返回需要提示给用户的错误。 */
    suspend fun syncHooks(updated: Settings, repoPath: String?): List<String> =
        withContext(Dispatchers.IO) {
            if (repoPath != null) {
                val binding = updated.projectBindings.find { RepoPathUtils.matches(it.repoPath, repoPath) }
                if (binding == null) {
                    // 项目已被移除：尽力卸载，失败只记日志，避免“移除一个已删除的目录”还弹错误
                    val result = GitHookUtils.uninstallHook(repoPath)
                    if (!result.success) {
                        AppLog.write("移除项目时卸载钩子失败：${result.error} [$repoPath]")
                    }
                    return@withContext emptyList()
                }
                val result = if (!binding.hasIdentityConfig()) {
                    GitHookUtils.uninstallHook(repoPath)
                } else {
                    GitHookUtils.installHook(repoPath, updated)
                }
                if (result.success) emptyList() else listOf(strings.hookMessage(result))
            } else {
                updated.projectBindings
                    .filter { it.hasIdentityConfig() }
                    .mapNotNull { binding ->
                        val result = GitHookUtils.installHook(binding.repoPath, updated)
                        if (result.success) {
                            null
                        } else {
                            val message = "${binding.repoPath}: ${strings.hookMessage(result)}"
                            AppLog.write(message)
                            message
                        }
                    }
            }
        }

    fun persist(updated: Settings, syncRepo: String? = null, successMessage: String? = null) {
        scope.launch {
            val saved = saveSettings(updated)
            if (saved.isFailure) {
                notify(strings.saveFailed(saved.exceptionOrNull()?.message ?: strings.common.notSet))
                return@launch
            }
            val hookError = syncHooks(updated, syncRepo).firstOrNull()
            if (hookError != null) {
                notify(hookError)
            } else if (successMessage != null) {
                notify(successMessage, NoticeLevel.SUCCESS)
            }
            refresh(updated, showSpinner = false)
        }
    }

    fun updateProject(
        binding: ProjectBinding,
        successMessage: String? = null,
        transform: (ProjectBinding) -> ProjectBinding,
    ) {
        val updated = settings.copy(
            projectBindings = settings.projectBindings.map {
                if (it.repoPath == binding.repoPath) transform(it) else it
            }
        )
        persist(updated, binding.repoPath, successMessage)
    }

    val selectedBinding = settings.projectBindings.find {
        selectedPath != null && RepoPathUtils.matches(it.repoPath, selectedPath!!)
    }
    val selectedStatus = selectedBinding?.let { statuses[it.repoPath] }

    Scaffold(
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { contentPadding ->
        Row(
            Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {
            ProjectSidebar(
                bindings = settings.projectBindings,
                statuses = statuses,
                selectedPath = selectedBinding?.repoPath,
                onSelect = { selectedPath = it },
                onAddProject = { showAddProject = true },
                onManageIdentities = { showIdentities = true },
                onOpenSettings = { showSettings = true },
                modifier = Modifier.width(300.dp)
            )
            VerticalDivider()
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (selectedBinding == null) {
                    EmptyState(
                        hasIdentities = settings.identities.isNotEmpty(),
                        onAddProject = { showAddProject = true },
                        onManageIdentities = { showIdentities = true }
                    )
                } else {
                    ProjectDetail(
                        binding = selectedBinding,
                        status = selectedStatus,
                        identities = settings.identities,
                        refreshing = refreshing,
                        lastRefreshLabel = lastRefreshLabel,
                        onRefresh = { scope.launch { refresh(settings) } },
                        onRepair = {
                            scope.launch {
                                val result = GitHookUtils.installHook(selectedBinding.repoPath, settings)
                                if (result.success) {
                                    notify(strings.detail.repairSuccess, NoticeLevel.SUCCESS)
                                } else {
                                    notify(strings.hookMessage(result))
                                }
                                refresh(settings)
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
                            updateProject(
                                selectedBinding,
                                successMessage = strings.detail.fallbackSaved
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
                            updateProject(
                                selectedBinding,
                                successMessage = strings.guardModeChanged(mode)
                            ) { it.copy(guardMode = mode) }
                        },
                        onIdentityModeChange = { mode ->
                            updateProject(
                                selectedBinding,
                                successMessage = strings.identityModeSwitched(mode)
                            ) { it.copy(identityMode = mode) }
                        },
                        onOpenFolder = { DesktopUtils.openDirectory(selectedBinding.repoPath) },
                        onEditPath = { editPathBinding = selectedBinding },
                        onUninstallHooks = { pendingUninstall = true },
                        onRemoveProject = { pendingRemove = selectedBinding }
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
                val updated = settings.copy(
                    projectBindings = settings.projectBindings + ProjectBinding(repoPath = path)
                )
                val saved = saveSettings(updated)
                if (saved.isFailure) {
                    strings.saveFailed(saved.exceptionOrNull()?.message ?: strings.common.notSet)
                } else {
                    selectedPath = path
                    notify(strings.detail.projectAdded, NoticeLevel.SUCCESS)
                    refresh(updated)
                    null
                }
            }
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
                    val updatedBranches = if (existingRule == null) {
                        targetBinding.branches + BranchRule(
                            id = IdGeneratorUtils.generateId(),
                            branchName = branch,
                            identityId = identityId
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
                    updateProject(
                        targetBinding,
                        successMessage = strings.detail.ruleSaved
                    ) { it.copy(branches = updatedBranches) }
                }
                ruleRequest = null
            },
            onDelete = if (existingRule != null && targetBinding != null) {
                {
                    pendingDeleteRule = targetBinding to existingRule
                    ruleRequest = null
                }
            } else {
                null
            }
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
                    val updatedRules = if (existingRule == null) {
                        targetBinding.remoteRules + RemoteUrlRule(
                            id = IdGeneratorUtils.generateId(),
                            urlPattern = urlPattern,
                            identityId = identityId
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
                    updateProject(
                        targetBinding,
                        successMessage = strings.detail.remoteRuleSaved
                    ) { it.copy(remoteRules = updatedRules) }
                }
                remoteRuleRequest = null
            },
            onDelete = if (existingRule != null && targetBinding != null) {
                {
                    pendingDeleteRemoteRule = targetBinding to existingRule
                    remoteRuleRequest = null
                }
            } else {
                null
            }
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
                    val errors = syncHooks(updated, null)
                    refresh(updated, showSpinner = false)
                    errors.firstOrNull()
                }
            },
            onDismiss = { showIdentities = false }
        )
    }

    if (showSettings) {
        SettingsDialog(
            preferences = settings.preferences,
            settingsPath = DotGitJugglerDirectoryUtils.getSettingsPath(),
            onSyncAll = {
                val errors = syncHooks(settings, null)
                refresh(settings, showSpinner = false)
                if (errors.isEmpty()) {
                    Notice(
                        strings.syncedProjects(
                            settings.projectBindings.count { it.hasIdentityConfig() }
                        ),
                        NoticeLevel.SUCCESS
                    )
                } else {
                    Notice(errors.first(), NoticeLevel.ERROR)
                }
            },
            onExport = {
                val path = withContext(Dispatchers.IO) {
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
                            NoticeLevel.ERROR
                        )
                    }
                }
            },
            onPickImport = {
                val path = withContext(Dispatchers.IO) {
                    DesktopUtils.pickFile(strings.settings.importTitle)
                }
                if (path == null) {
                    ImportOutcome.Cancelled
                } else {
                    val result = DotGitJugglerDirectoryUtils.importSettings(path)
                    val error = result.error
                    val imported = result.settings
                    when {
                        error != null -> ImportOutcome.Error(
                            Notice(strings.importError(error), NoticeLevel.ERROR)
                        )
                        imported == null -> ImportOutcome.Error(
                            Notice(strings.errors.importInvalidContent, NoticeLevel.ERROR)
                        )
                        else -> ImportOutcome.Ready(imported)
                    }
                }
            },
            onApplyImport = { imported ->
                val backup = DotGitJugglerDirectoryUtils.backupCurrent()
                if (backup.isFailure) {
                    Notice(
                        strings.importFailed(backup.exceptionOrNull()?.message ?: strings.common.notSet),
                        NoticeLevel.ERROR
                    )
                } else {
                    val saved = saveSettings(imported)
                    if (saved.isFailure) {
                        Notice(
                            strings.saveFailed(saved.exceptionOrNull()?.message ?: strings.common.notSet),
                            NoticeLevel.ERROR
                        )
                    } else {
                        val oldPaths = settings.projectBindings.map { it.repoPath }
                        val newPaths = imported.projectBindings.map { it.repoPath }
                        val removed = oldPaths.filter { old ->
                            newPaths.none { RepoPathUtils.matches(old, it) }
                        }
                        withContext(Dispatchers.IO) {
                            removed.forEach { old ->
                                val result = GitHookUtils.uninstallHook(old)
                                if (!result.success) {
                                    AppLog.write("导入配置时卸载旧项目钩子失败：${result.error} [$old]")
                                }
                            }
                        }
                        val errors = syncHooks(imported, null)
                        refresh(imported)
                        val success = strings.importSuccess(
                            imported.identities.size,
                            imported.projectBindings.size
                        )
                        if (errors.isEmpty()) {
                            Notice(success, NoticeLevel.SUCCESS)
                        } else {
                            Notice("$success — ${errors.first()}", NoticeLevel.WARNING)
                        }
                    }
                }
            },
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
            onDismiss = { showSettings = false }
        )
    }

    if (showDiagnostics && selectedBinding != null) {
        DiagnosticsDialog(
            binding = selectedBinding,
            status = selectedStatus,
            onDismiss = { showDiagnostics = false }
        )
    }

    if (showPreviewPush && selectedBinding != null) {
        PushPreviewDialog(
            repoPath = selectedBinding.repoPath,
            binding = selectedBinding,
            identities = settings.identities,
            currentBranch = selectedStatus?.currentBranch,
            remoteUrls = selectedStatus?.remoteUrls ?: emptyList(),
            onDismiss = { showPreviewPush = false }
        )
    }

    editPathBinding?.let { binding ->
        AddProjectDialog(
            existingPaths = settings.projectBindings
                .map { it.repoPath }
                .filterNot { RepoPathUtils.matches(it, binding.repoPath) },
            initialPath = binding.repoPath,
            title = strings.addProject.editTitle,
            confirmLabel = strings.addProject.confirmSave,
            onDismiss = { editPathBinding = null },
            onConfirm = { newPath ->
                val updated = settings.copy(
                    projectBindings = settings.projectBindings.map {
                        if (it.repoPath == binding.repoPath) it.copy(repoPath = newPath) else it
                    }
                )
                val saved = saveSettings(updated)
                if (saved.isFailure) {
                    strings.saveFailed(saved.exceptionOrNull()?.message ?: strings.common.notSet)
                } else {
                    if (!RepoPathUtils.matches(binding.repoPath, newPath)) {
                        withContext(Dispatchers.IO) { GitHookUtils.uninstallHook(binding.repoPath) }
                    }
                    val errors = syncHooks(updated, newPath)
                    selectedPath = newPath
                    refresh(updated)
                    val hookError = errors.firstOrNull()
                    if (hookError != null) {
                        notify(hookError)
                    } else {
                        notify(strings.detail.projectPathUpdated, NoticeLevel.SUCCESS)
                    }
                    null
                }
            }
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
                        val updated = settings.copy(
                            projectBindings = settings.projectBindings.map {
                                if (it.repoPath == binding.repoPath) {
                                    it.copy(branches = it.branches.filterNot { r -> r.id == rule.id })
                                } else {
                                    it
                                }
                            }
                        )
                        pendingDeleteRule = null
                        persist(updated, binding.repoPath, successMessage = strings.detail.ruleDeleted)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(strings.common.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRule = null }) { Text(strings.common.cancel) }
            }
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
                        val updated = settings.copy(
                            projectBindings = settings.projectBindings.map {
                                if (it.repoPath == binding.repoPath) {
                                    it.copy(remoteRules = it.remoteRules.filterNot { r -> r.id == rule.id })
                                } else {
                                    it
                                }
                            }
                        )
                        pendingDeleteRemoteRule = null
                        persist(updated, binding.repoPath, successMessage = strings.detail.remoteRuleDeleted)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(strings.common.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRemoteRule = null }) { Text(strings.common.cancel) }
            }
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
                                    notify(strings.errors.uninstallSuccess, NoticeLevel.SUCCESS)
                                } else {
                                    notify(strings.hookMessage(result))
                                }
                                refresh(settings)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(strings.common.uninstall)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingUninstall = false }) { Text(strings.common.cancel) }
                }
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
                        val updated = settings.copy(
                            projectBindings = settings.projectBindings.filterNot {
                                it.repoPath == binding.repoPath
                            }
                        )
                        persist(updated, binding.repoPath, successMessage = strings.detail.projectRemoved)
                        if (selectedBinding?.repoPath == binding.repoPath) {
                            selectedPath = null
                        }
                        pendingRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(strings.common.remove)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text(strings.common.cancel) }
            }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Default.FolderOpen,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Text(strings.sidebar.empty, style = MaterialTheme.typography.titleMedium)
            Text(
                strings.sidebar.emptyHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onAddProject) { Text(strings.common.addProject) }
            if (!hasIdentities) {
                TextButton(onClick = onManageIdentities) { Text(strings.sidebar.firstIdentityHint) }
            }
        }
    }
}
