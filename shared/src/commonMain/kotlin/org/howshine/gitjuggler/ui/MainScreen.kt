package org.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.model.BranchRule
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.util.AppLog
import org.howshine.gitjuggler.util.DesktopUtils
import org.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import org.howshine.gitjuggler.util.GitHookUtils
import org.howshine.gitjuggler.util.IdGeneratorUtils
import org.howshine.gitjuggler.util.LocalSettings
import org.howshine.gitjuggler.util.RepoPathUtils

private const val PROJECT_REPO_URL = "https://github.com/how-shine/git-juggler"

private data class RuleRequest(
    val projectPath: String,
    val rule: BranchRule?,
    val initialBranch: String? = null,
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
    var showIdentities by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showPreviewPush by remember { mutableStateOf(false) }
    var pendingRemove by remember { mutableStateOf<ProjectBinding?>(null) }
    var pendingDeleteRule by remember { mutableStateOf<Pair<ProjectBinding, BranchRule>?>(null) }
    var pendingUninstall by remember { mutableStateOf<ProjectBinding?>(null) }
    var editPathBinding by remember { mutableStateOf<ProjectBinding?>(null) }
    var startupWarningDetails by remember { mutableStateOf<List<String>>(emptyList()) }
    var diagnosticsText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(startupWarnings) {
        if (startupWarnings.isEmpty()) return@LaunchedEffect
        val multiple = startupWarnings.size > 1
        val message =
            if (multiple) {
                strings.startupSyncFailedCount(startupWarnings.size)
            } else {
                startupWarnings.single()
            }
        val result =
            snackbarHostState.showNotice(
                Notice(
                    message = message,
                    level = NoticeLevel.WARNING,
                    actionLabel = if (multiple) strings.common.details else null,
                ),
            )
        if (multiple && result == SnackbarResult.ActionPerformed) {
            startupWarningDetails = startupWarnings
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
    val initialRuleBranch =
        if (selectedBinding == null) {
            null
        } else {
            selectedStatus?.currentBranch?.takeIf { branch ->
                selectedBinding.branches.none { it.branchName == branch }
            }
        }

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
                onEditProjectPath = { binding -> editPathBinding = binding },
                onOpenProjectFolder = { binding ->
                    if (!DesktopUtils.openDirectory(binding.repoPath)) {
                        controller.notify(strings.openFailed(binding.repoPath))
                    }
                },
                onUninstallProjectHooks = { binding -> pendingUninstall = binding },
                onRemoveProject = { binding -> pendingRemove = binding },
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
                        onDiagnostics = {
                            selectedStatus?.let { status ->
                                diagnosticsText = buildDiagnosticsText(selectedBinding, status, strings)
                            }
                        },
                        onPreviewPush = { showPreviewPush = true },
                        onAddRule = {
                            ruleRequest = RuleRequest(selectedBinding.repoPath, null, initialRuleBranch)
                        },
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
                        onGuardModeChange = { mode ->
                            controller.updateProject(
                                selectedBinding,
                                successMessage = strings.guardModeChanged(mode),
                            ) { it.copy(guardMode = mode) }
                        },
                        onPushCredentialChange = { credential ->
                            controller.updateProject(
                                selectedBinding,
                                successMessage = strings.detail.pushUsernameSaved,
                            ) { it.copy(pushCredential = credential) }
                        },
                        onOpenFolder = {
                            if (!DesktopUtils.openDirectory(selectedBinding.repoPath)) {
                                controller.notify(strings.openFailed(selectedBinding.repoPath))
                            }
                        },
                        onEditPath = { editPathBinding = selectedBinding },
                        onUninstallHooks = { pendingUninstall = selectedBinding },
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
            initialBranch = request.initialBranch,
            usedBranches = targetBinding?.branches?.map { it.branchName } ?: emptyList(),
            identities = settings.identities,
            onCreateIdentity = { identity ->
                val updated = settings.copy(identities = settings.identities + identity)
                val saved = saveSettings(updated)
                if (saved.isFailure) {
                    strings.saveFailed(saved.exceptionOrNull()?.message ?: strings.common.notSet)
                } else {
                    null
                }
            },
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
            onOpenRepo = {
                if (DesktopUtils.openUrl(PROJECT_REPO_URL)) {
                    null
                } else {
                    Notice(strings.openFailed(PROJECT_REPO_URL), NoticeLevel.ERROR)
                }
            },
            onOpenLicense = {
                if (DesktopUtils.openLicense()) {
                    null
                } else {
                    Notice(strings.openFailed("LICENSE"), NoticeLevel.ERROR)
                }
            },
            onOpenReleasePage = { url ->
                if (DesktopUtils.openUrl(url)) {
                    null
                } else {
                    Notice(strings.openFailed(url), NoticeLevel.ERROR)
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

    if (showPreviewPush && selectedBinding != null) {
        PushPreviewDialog(
            repoPath = selectedBinding.repoPath,
            binding = selectedBinding,
            identities = settings.identities,
            currentBranch = selectedStatus?.currentBranch,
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
        DeleteRuleConfirmDialog(
            branchName = rule.branchName,
            onDismiss = { pendingDeleteRule = null },
            onConfirm = {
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
        )
    }

    pendingUninstall?.let { binding ->
        UninstallHooksConfirmDialog(
            onDismiss = { pendingUninstall = null },
            onConfirm = {
                pendingUninstall = null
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
        )
    }

    pendingRemove?.let { binding ->
        RemoveProjectConfirmDialog(
            repoPath = binding.repoPath,
            onDismiss = { pendingRemove = null },
            onConfirm = {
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
        )
    }

    if (startupWarningDetails.isNotEmpty()) {
        StartupWarningsDialog(
            warnings = startupWarningDetails,
            onDismiss = { startupWarningDetails = emptyList() },
        )
    }

    diagnosticsText?.let { text ->
        DiagnosticsDialog(
            text = text,
            onCopy = {
                if (DesktopUtils.copyText(text)) {
                    diagnosticsText = null
                    controller.notify(strings.diagnostics.copied, NoticeLevel.SUCCESS)
                } else {
                    controller.notify(strings.common.copyFailed, NoticeLevel.ERROR)
                }
            },
            onDismiss = { diagnosticsText = null },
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
                FolderOpenIcon,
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
