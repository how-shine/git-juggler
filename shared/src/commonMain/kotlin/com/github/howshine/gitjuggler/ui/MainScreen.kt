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
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RepoStatus
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.util.AppLog
import com.github.howshine.gitjuggler.util.DesktopUtils
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.GitHookUtils
import com.github.howshine.gitjuggler.util.GitRepositoryUtils
import com.github.howshine.gitjuggler.util.IdGeneratorUtils
import com.github.howshine.gitjuggler.util.LocalSettings
import com.github.howshine.gitjuggler.util.RepoPathUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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

/**
 * 单窗口主界面：左边项目列表，右边项目详情。
 *
 * 所有会失败的操作（保存配置、装/卸钩子、刷新状态）都通过 Snackbar 提示，
 * 同时写入 [AppLog]，避免打包后“点了没反应”。
 */
@Composable
fun MainScreen(
    startupWarnings: List<String> = emptyList(),
    onStartupWarningsShown: () -> Unit = {},
) {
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
    var showIdentities by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showPreviewPush by remember { mutableStateOf(false) }
    var pendingRemove by remember { mutableStateOf<ProjectBinding?>(null) }
    var pendingDeleteRule by remember { mutableStateOf<Pair<ProjectBinding, BranchRule>?>(null) }
    var pendingUninstall by remember { mutableStateOf(false) }
    var editPathBinding by remember { mutableStateOf<ProjectBinding?>(null) }
    var lastRefreshMark by remember { mutableStateOf<TimeMark?>(null) }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    LaunchedEffect(startupWarnings) {
        if (startupWarnings.isEmpty()) return@LaunchedEffect
        startupWarnings.forEach { snackbarHostState.showSnackbar(it) }
        onStartupWarningsShown()
    }

    suspend fun refresh(useSettings: Settings, showSpinner: Boolean = true) {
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
            notify("刷新失败：${e.message ?: "未知错误"}")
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
                        AppLog.write("移除项目时卸载钩子失败：${result.message} [$repoPath]")
                    }
                    return@withContext emptyList()
                }
                val result = if (binding.branches.isEmpty()) {
                    GitHookUtils.uninstallHook(repoPath)
                } else {
                    GitHookUtils.installHook(repoPath, updated)
                }
                if (result.success) emptyList() else listOf(result.message ?: "钩子同步失败")
            } else {
                updated.projectBindings
                    .filter { it.branches.isNotEmpty() }
                    .mapNotNull { binding ->
                        val result = GitHookUtils.installHook(binding.repoPath, updated)
                        if (result.success) {
                            null
                        } else {
                            val message = "${binding.repoPath}: ${result.message}"
                            AppLog.write(message)
                            message
                        }
                    }
            }
        }

    fun persist(updated: Settings, syncRepo: String? = null) {
        scope.launch {
            val saved = saveSettings(updated)
            if (saved.isFailure) {
                notify("保存失败：${saved.exceptionOrNull()?.message ?: "未知错误"}")
                return@launch
            }
            syncHooks(updated, syncRepo).firstOrNull()?.let { notify(it) }
            refresh(updated, showSpinner = false)
        }
    }

    fun updateProject(binding: ProjectBinding, transform: (ProjectBinding) -> ProjectBinding) {
        val updated = settings.copy(
            projectBindings = settings.projectBindings.map {
                if (it.repoPath == binding.repoPath) transform(it) else it
            }
        )
        persist(updated, binding.repoPath)
    }

    val selectedBinding = settings.projectBindings.find {
        selectedPath != null && RepoPathUtils.matches(it.repoPath, selectedPath!!)
    }
    val selectedStatus = selectedBinding?.let { statuses[it.repoPath] }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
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
                        lastRefresh = lastRefreshMark,
                        onRefresh = { scope.launch { refresh(settings) } },
                        onRepair = {
                            scope.launch {
                                val result = GitHookUtils.installHook(selectedBinding.repoPath, settings)
                                if (!result.success) {
                                    notify(result.message ?: "修复失败")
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
                        onGuardModeChange = { mode ->
                            updateProject(selectedBinding) { it.copy(guardMode = mode) }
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
                    "保存失败：${saved.exceptionOrNull()?.message ?: "未知错误"}"
                } else {
                    selectedPath = path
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
                    updateProject(targetBinding) { it.copy(branches = updatedBranches) }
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

    if (showIdentities) {
        IdentitiesDialog(
            identities = settings.identities,
            bindings = settings.projectBindings,
            onUpdate = { updatedIdentities ->
                val updated = settings.copy(identities = updatedIdentities)
                val saved = saveSettings(updated)
                if (saved.isFailure) {
                    "保存失败：${saved.exceptionOrNull()?.message ?: "未知错误"}"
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
                    "已同步 ${settings.projectBindings.count { it.branches.isNotEmpty() }} 个项目"
                } else {
                    errors.first()
                }
            },
            onSave = { preferences ->
                val saved = saveSettings(settings.copy(preferences = preferences))
                if (saved.isFailure) {
                    "保存失败：${saved.exceptionOrNull()?.message ?: "未知错误"}"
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
            onDismiss = { showPreviewPush = false }
        )
    }

    editPathBinding?.let { binding ->
        AddProjectDialog(
            existingPaths = settings.projectBindings
                .map { it.repoPath }
                .filterNot { RepoPathUtils.matches(it, binding.repoPath) },
            initialPath = binding.repoPath,
            title = "修改项目路径",
            confirmLabel = "保存",
            onDismiss = { editPathBinding = null },
            onConfirm = { newPath ->
                val updated = settings.copy(
                    projectBindings = settings.projectBindings.map {
                        if (it.repoPath == binding.repoPath) it.copy(repoPath = newPath) else it
                    }
                )
                val saved = saveSettings(updated)
                if (saved.isFailure) {
                    "保存失败：${saved.exceptionOrNull()?.message ?: "未知错误"}"
                } else {
                    if (!RepoPathUtils.matches(binding.repoPath, newPath)) {
                        withContext(Dispatchers.IO) { GitHookUtils.uninstallHook(binding.repoPath) }
                    }
                    val errors = syncHooks(updated, newPath)
                    selectedPath = newPath
                    refresh(updated)
                    errors.firstOrNull()?.let { notify(it) }
                    null
                }
            }
        )
    }

    pendingDeleteRule?.let { (binding, rule) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRule = null },
            title = { Text("删除分支规则") },
            text = { Text("删除「${rule.branchName}」的规则吗？该分支会回退到仓库原有或全局身份。") },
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
                        persist(updated, binding.repoPath)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRule = null }) { Text("取消") }
            }
        )
    }

    if (pendingUninstall) {
        selectedBinding?.let { binding ->
            AlertDialog(
                onDismissRequest = { pendingUninstall = false },
                title = { Text("卸载钩子") },
                text = { Text("卸载后该仓库不再自动切换身份，推送守卫也会移除。确定吗？") },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingUninstall = false
                            scope.launch {
                                val result = GitHookUtils.uninstallHook(binding.repoPath)
                                if (result.success) {
                                    notify("已卸载 Git Juggler 钩子")
                                } else {
                                    notify(result.message ?: "卸载失败")
                                }
                                refresh(settings)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("卸载")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingUninstall = false }) { Text("取消") }
                }
            )
        }
    }

    pendingRemove?.let { binding ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("移除项目") },
            text = { Text("从 Git Juggler 移除「${binding.repoPath}」并卸载钩子吗？\n仓库本身不会被删除。") },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = settings.copy(
                            projectBindings = settings.projectBindings.filterNot {
                                it.repoPath == binding.repoPath
                            }
                        )
                        persist(updated, binding.repoPath)
                        if (selectedBinding?.repoPath == binding.repoPath) {
                            selectedPath = null
                        }
                        pendingRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("移除")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text("取消") }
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
            Text("还没有项目", style = MaterialTheme.typography.titleMedium)
            Text(
                "添加一个 Git 仓库，为不同分支绑定身份",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onAddProject) { Text("添加项目") }
            if (!hasIdentities) {
                TextButton(onClick = onManageIdentities) { Text("第一步：创建一个身份") }
            }
        }
    }
}
