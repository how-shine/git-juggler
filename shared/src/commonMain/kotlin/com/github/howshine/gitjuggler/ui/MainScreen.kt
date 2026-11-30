package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RepoStatus
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.util.DesktopUtils
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.GitHookUtils
import com.github.howshine.gitjuggler.util.GitRepositoryUtils
import com.github.howshine.gitjuggler.util.IdGeneratorUtils
import com.github.howshine.gitjuggler.util.LocalSettings
import com.github.howshine.gitjuggler.util.RepoPathUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class RuleRequest(
    val projectPath: String,
    val rule: BranchRule?,
)

/**
 * 单窗口主界面：左边项目列表，右边项目详情。
 */
@Composable
fun MainScreen() {
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val saveSettings = settingsContext.saveSettings
    val scope = rememberCoroutineScope()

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
    var pendingRemove by remember { mutableStateOf<ProjectBinding?>(null) }

    suspend fun refresh(useSettings: Settings, showSpinner: Boolean = true) {
        if (showSpinner) refreshing = true
        statuses = withContext(Dispatchers.IO) {
            useSettings.projectBindings.associate { binding ->
                val snapshot = GitRepositoryUtils.readSnapshot(binding.repoPath)
                val hooks = GitHookUtils.inspectHooks(binding.repoPath)
                binding.repoPath to buildRepoStatus(binding, useSettings.identities, snapshot, hooks)
            }
        }
        refreshing = false
    }

    LaunchedEffect(settings.projectBindings, settings.identities) {
        refresh(settings)
    }

    LaunchedEffect(settings.projectBindings) {
        val current = selectedPath
        if (current == null || settings.projectBindings.none { RepoPathUtils.matches(it.repoPath, current) }) {
            selectedPath = settings.projectBindings.firstOrNull()?.repoPath
        }
    }

    fun persist(updated: Settings, syncRepo: String? = null) {
        saveSettings(updated)
        scope.launch {
            if (syncRepo != null) {
                val binding = updated.projectBindings.find { RepoPathUtils.matches(it.repoPath, syncRepo) }
                if (binding == null || binding.branches.isEmpty()) {
                    GitHookUtils.uninstallHook(syncRepo)
                } else {
                    GitHookUtils.installHook(syncRepo, updated)
                }
            } else {
                updated.projectBindings
                    .filter { it.branches.isNotEmpty() }
                    .forEach { binding -> GitHookUtils.installHook(binding.repoPath, updated) }
            }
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

    Row(Modifier.fillMaxSize()) {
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
                    onRefresh = { scope.launch { refresh(settings) } },
                    onRepair = {
                        scope.launch {
                            GitHookUtils.installHook(selectedBinding.repoPath, settings)
                            refresh(settings)
                        }
                    },
                    onDiagnostics = { showDiagnostics = true },
                    onAddRule = { ruleRequest = RuleRequest(selectedBinding.repoPath, null) },
                    onEditRule = { rule -> ruleRequest = RuleRequest(selectedBinding.repoPath, rule) },
                    onDeleteRule = { rule ->
                        updateProject(selectedBinding) {
                            it.copy(branches = it.branches.filterNot { r -> r.id == rule.id })
                        }
                    },
                    onGuardModeChange = { mode ->
                        updateProject(selectedBinding) { it.copy(guardMode = mode) }
                    },
                    onOpenFolder = { DesktopUtils.openDirectory(selectedBinding.repoPath) },
                    onUninstallHooks = {
                        scope.launch {
                            GitHookUtils.uninstallHook(selectedBinding.repoPath)
                            refresh(settings)
                        }
                    },
                    onRemoveProject = { pendingRemove = selectedBinding }
                )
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
                saveSettings(updated)
                selectedPath = path
                showAddProject = false
                scope.launch { refresh(updated) }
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
                    updateProject(targetBinding) {
                        it.copy(branches = it.branches.filterNot { r -> r.id == existingRule.id })
                    }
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
            onUpdate = { updatedIdentities ->
                persist(settings.copy(identities = updatedIdentities))
            },
            onDismiss = { showIdentities = false }
        )
    }

    if (showSettings) {
        SettingsDialog(
            preferences = settings.preferences,
            settingsPath = DotGitJugglerDirectoryUtils.getSettingsPath(),
            onSave = { preferences ->
                saveSettings(settings.copy(preferences = preferences))
                showSettings = false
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
