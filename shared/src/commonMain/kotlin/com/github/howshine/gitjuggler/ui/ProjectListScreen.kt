package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RemoteAccount
import com.github.howshine.gitjuggler.util.LocalSettings
import com.github.howshine.gitjuggler.util.GitHookUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ProjectInfo(
    val path: String,
    val branches: List<String> = emptyList(),
    val currentBranch: String? = null,
    val isLoading: Boolean = false,
    val isError: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectListScreen() {
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val saveSettings = settingsContext.saveSettings

    var projects by remember { mutableStateOf<List<ProjectInfo>>(emptyList()) }
    var showAddProjectDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<Triple<String, String, BranchRule>?>(null) }
    var deleteBranch by remember { mutableStateOf<Pair<String, String>?>(null) }
    var creatingBranch by remember { mutableStateOf<Pair<String, String>?>(null) }
    var deleteProject by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun loadProjects() {
        projects = settings.projectBindings.map { binding ->
            ProjectInfo(path = binding.repoPath)
        }
    }

    fun getProjectRules(projectPath: String): List<BranchRule> {
        return settings.projectBindings.find { it.repoPath == projectPath }?.branches ?: emptyList()
    }

    fun saveProjectRules(projectPath: String, rules: List<BranchRule>) {
        val updatedBindings = settings.projectBindings.map { binding ->
            if (binding.repoPath == projectPath) {
                binding.copy(branches = rules)
            } else {
                binding
            }
        }
        saveSettings(settings.copy(projectBindings = updatedBindings))
    }

    fun refreshProject(projectPath: String) {
        scope.launch {
            val index = projects.indexOfFirst { it.path == projectPath }
            if (index >= 0) {
                val updatedProject = projects[index].copy(isLoading = true)
                projects = projects.toMutableList().apply { set(index, updatedProject) }

                try {
                    val (branches, currentBranch) = withContext(Dispatchers.IO) { getBranches(projectPath) }
                    projects = projects.toMutableList().apply {
                        set(index, updatedProject.copy(branches = branches, currentBranch = currentBranch, isLoading = false))
                    }
                } catch (e: Exception) {
                    projects = projects.toMutableList().apply {
                        set(index, updatedProject.copy(isError = true, errorMessage = e.message, isLoading = false))
                    }
                }
            }
        }
    }

    fun createBranch(projectPath: String, baseBranch: String, newBranchName: String) {
        scope.launch {
            try {
                val process = ProcessBuilder("git", "checkout", "-b", newBranchName, baseBranch)
                    .directory(File(projectPath))
                    .redirectErrorStream(true)
                    .start()
                process.waitFor()
                refreshProject(projectPath)
            } catch (e: Exception) {
                println("创建分支失败: ${e.message}")
            }
        }
    }

    fun addRule(projectPath: String, rule: BranchRule) {
        val binding = settings.projectBindings.find { it.repoPath == projectPath }
        if (binding != null) {
            val updatedRules = binding.branches + rule
            saveProjectRules(projectPath, updatedRules)
        }
        editingRule = null
        scope.launch { GitHookUtils.installHook(projectPath, settings) }
    }

    fun updateRule(projectPath: String, oldBranchName: String, newRule: BranchRule) {
        val binding = settings.projectBindings.find { it.repoPath == projectPath }
        if (binding != null) {
            val updatedRules = binding.branches.map { rule ->
                if (rule.branchName == oldBranchName) newRule else rule
            }
            saveProjectRules(projectPath, updatedRules)
        }
        editingRule = null
        scope.launch { GitHookUtils.installHook(projectPath, settings) }
    }

    fun deleteRule(projectPath: String, branchName: String) {
        val binding = settings.projectBindings.find { it.repoPath == projectPath }
        if (binding != null) {
            val updatedRules = binding.branches.filter { it.branchName != branchName }
            saveProjectRules(projectPath, updatedRules)
        }
        deleteBranch = null
        scope.launch { GitHookUtils.installHook(projectPath, settings) }
    }

    fun deleteProject(projectPath: String) {
        val updatedBindings = settings.projectBindings.filter { it.repoPath != projectPath }
        projects = updatedBindings.map { binding -> ProjectInfo(path = binding.repoPath) }
        saveSettings(settings.copy(projectBindings = updatedBindings))
        deleteProject = null
    }

    LaunchedEffect(Unit) {
        loadProjects()
        projects.forEach { project ->
            refreshProject(project.path)
        }
    }

    fun getBranchRules(projectPath: String): Map<String, BranchRule> {
        return getProjectRules(projectPath).associateBy { it.branchName }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = { showAddProjectDialog = true },
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("添加项目")
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 顶部标题栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📋 项目列表",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            if (projects.isEmpty()) {
                // 空状态
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "暂无项目",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "点击下方「添加项目」开始配置",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // 项目列表
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    items(projects) { project ->
                        val rules = getBranchRules(project.path)
                        ProjectCard(
                            project = project,
                            rules = rules,
                            identities = settings.identities,
                            remoteAccounts = settings.remoteAccounts,
                            onRefresh = { refreshProject(project.path) },
                            onCreateBranch = { baseBranch -> creatingBranch = project.path to baseBranch },
                            onEditRule = { branch ->
                                val rule = rules[branch]
                                editingRule = Triple(project.path, branch, rule ?: BranchRule(id = "", branchName = branch))
                            },
                            onDeleteRule = { branch -> deleteBranch = project.path to branch },
                            onDeleteProject = { deleteProject = project.path }
                        )
                    }
                }
            }
        }
    }

    if (showAddProjectDialog) {
        AddProjectDialog(
            onDismiss = { showAddProjectDialog = false },
            existingPaths = settings.projectBindings.map { it.repoPath },
            onConfirm = { projectPath ->
                val newBinding = ProjectBinding(repoPath = projectPath, branches = emptyList())
                val updatedBindings = settings.projectBindings + newBinding
                projects = updatedBindings.map { binding -> ProjectInfo(path = binding.repoPath) }
                saveSettings(settings.copy(projectBindings = updatedBindings))
                // 异步加载新项目的分支列表
                scope.launch { refreshProject(projectPath) }
                showAddProjectDialog = false
            }
        )
    }

    if (creatingBranch != null) {
        CreateBranchDialog(
            projectPath = creatingBranch!!.first,
            baseBranch = creatingBranch!!.second,
            onDismiss = { creatingBranch = null },
            onCreate = { newBranchName ->
                createBranch(creatingBranch!!.first, creatingBranch!!.second, newBranchName)
                creatingBranch = null
            }
        )
    }

    editingRule?.let { (projectPath, branchName, currentRule) ->
        EditRuleDialog(
            branchName = branchName,
            currentIdentityId = currentRule.identityId,
            currentRemoteAccountId = currentRule.remoteAccountId,
            currentRemoteBranchName = currentRule.remoteBranchName,
            identities = settings.identities,
            remoteAccounts = settings.remoteAccounts,
            onDismiss = { editingRule = null },
            onSave = { identityId, remoteAccountId, remoteBranchName ->
                val newRule = BranchRule(
                    id = currentRule.id.takeIf { it.isNotEmpty() } ?: java.util.UUID.randomUUID().toString(),
                    branchName = branchName,
                    remoteBranchName = remoteBranchName,
                    identityId = identityId,
                    remoteAccountId = remoteAccountId
                )
                if (currentRule.id.isEmpty()) {
                    addRule(projectPath, newRule)
                } else {
                    updateRule(projectPath, branchName, newRule)
                }
            }
        )
    }

    deleteBranch?.let { (projectPath, branchName) ->
        AlertDialog(
            onDismissRequest = { deleteBranch = null },
            title = { Text("确认删除") },
            text = { Text("确定要删除分支 $branchName 的规则吗？") },
            confirmButton = {
                Button(onClick = { deleteRule(projectPath, branchName); deleteBranch = null }) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteBranch = null }) { Text("取消") }
                scope.launch { GitHookUtils.installHook(projectPath, settings) }
    }
        )
    }

    deleteProject?.let { projectPath ->
        AlertDialog(
            onDismissRequest = { deleteProject = null },
            title = { Text("确认删除项目") },
            text = { Text("确定要删除项目 $projectPath 及其所有规则吗？此操作不可撤销。") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = { deleteProject(projectPath); deleteProject = null }
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deleteProject = null }) { Text("取消") }
            }
        )
    }
}

@Composable
fun ProjectCard(
    project: ProjectInfo,
    rules: Map<String, BranchRule>,
    identities: List<Identity>,
    remoteAccounts: List<RemoteAccount>,
    onRefresh: () -> Unit,
    onCreateBranch: (String) -> Unit,
    onEditRule: (String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onDeleteProject: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // 项目头
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Folder, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(project.path.substringAfterLast(File.separator),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                }
                // 显示当前分支
                if (project.currentBranch != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary)
                        Text(project.currentBranch!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium)
                        Text("当前",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (project.branches.isEmpty() && !project.isLoading) {
                    // 空仓库提示
                    Text("空仓库",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (project.isLoading) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            } else if (project.isError) {
                Text("加载失败: ${project.errorMessage}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            } else if (!expanded) {
                // 收起状态
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${project.branches.size} 个分支",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { onRefresh() }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Refresh, contentDescription = "刷新",
                                modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { expanded = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ExpandMore, contentDescription = "展开",
                                modifier = Modifier.size(16.dp))
                        }
                        // 新建分支按钮（始终显示）
                        IconButton(onClick = {
                            val baseBranch = project.branches.firstOrNull() ?: "main"
                            onCreateBranch(baseBranch)
                        }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Add, contentDescription = "新建分支",
                                modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onDeleteProject() }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "删除项目",
                                modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                // 展开状态
                if (project.branches.isEmpty()) {
                    Text("暂无分支", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val currentBranch = project.currentBranch
                        project.branches.forEach { branch ->
                            val rule = rules[branch]
                            BranchRow(
                                branchName = branch,
                                rule = rule,
                                identities = identities,
                                remoteAccounts = remoteAccounts,
                                isCurrentBranch = branch == currentBranch,
                                onEdit = { onEditRule(branch) },
                                onDelete = { onDeleteRule(branch) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // 按钮区域
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = { onRefresh() }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新",
                            modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { expanded = false }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ExpandLess, contentDescription = "收起",
                            modifier = Modifier.size(16.dp))
                    }
                    // 新建分支按钮（始终显示）
                    IconButton(onClick = {
                        val baseBranch = project.branches.firstOrNull() ?: "main"
                        onCreateBranch(baseBranch)
                    }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "新建分支",
                            modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onDeleteProject() }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "删除项目",
                            modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun BranchRow(
    branchName: String,
    rule: BranchRule?,
    identities: List<Identity>,
    remoteAccounts: List<RemoteAccount>,
    isCurrentBranch: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isCurrentBranch) 0.3f else 0.5f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                if (isCurrentBranch) Icons.Default.Star else Icons.Default.Public,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (isCurrentBranch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(branchName, style = MaterialTheme.typography.bodyMedium,
                color = if (isCurrentBranch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isCurrentBranch || rule != null) FontWeight.Medium else FontWeight.Normal)
            if (isCurrentBranch) {
                Text("当前", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (rule != null) {
                val identity = identities.find { it.id == rule.identityId }
                val account = remoteAccounts.find { it.id == rule.remoteAccountId }
                val remoteBranch = rule.remoteBranchName?.let { " → $it" } ?: ""
                Text(
                    "${identity?.name ?: "?"} · ${account?.name ?: "?"}$remoteBranch",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text("未配置", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "编辑", modifier = Modifier.size(14.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "删除", modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun AddProjectDialog(
    onDismiss: () -> Unit,
    existingPaths: List<String>,
    onConfirm: (String) -> Unit
) {
    var projectPath by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加项目") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = projectPath,
                    onValueChange = {
                        projectPath = it
                        isError = false
                        errorMessage = null
                    },
                    label = { Text("项目路径 *") },
                    placeholder = { Text("如: ~/projects/my-app") },
                    isError = isError,
                    supportingText = {
                        when {
                            isError -> Text(errorMessage ?: "", color = MaterialTheme.colorScheme.error)
                            projectPath.isNotBlank() && existingPaths.contains(projectPath) ->
                                Text("项目已存在", color = MaterialTheme.colorScheme.error)
                            else -> null
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (projectPath.isBlank()) {
                        isError = true
                        errorMessage = "路径不能为空"
                        return@Button
                    }
                    val gitDir = File(projectPath, ".git")
                    if (!gitDir.exists()) {
                        isError = true
                        errorMessage = "该目录不是有效的 Git 仓库"
                        return@Button
                    }
                    if (existingPaths.contains(projectPath)) {
                        isError = true
                        errorMessage = "项目已存在"
                        return@Button
                    }
                    onConfirm(projectPath)
                },
                enabled = projectPath.isNotBlank()
            ) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRuleDialog(
    branchName: String,
    currentIdentityId: String?,
    currentRemoteAccountId: String?,
    currentRemoteBranchName: String?,
    identities: List<Identity>,
    remoteAccounts: List<RemoteAccount>,
    onDismiss: () -> Unit,
    onSave: (String?, String?, String?) -> Unit
) {
    var selectedIdentityId by remember { mutableStateOf(currentIdentityId) }
    var selectedRemoteAccountId by remember { mutableStateOf(currentRemoteAccountId) }
    var selectedRemoteBranchName by remember { mutableStateOf(currentRemoteBranchName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑规则：$branchName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = branchName,
                    onValueChange = {},
                    label = { Text("分支名称") },
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                )

                var identityExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = identityExpanded,
                    onExpandedChange = { identityExpanded = it }
                ) {
                    OutlinedTextField(
                        value = identities.find { it.id == selectedIdentityId }?.name ?: "选择提交身份",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("提交身份") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = identityExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = identityExpanded, onDismissRequest = { identityExpanded = false }) {
                        DropdownMenuItem(text = { Text("不设置") }, onClick = { selectedIdentityId = null; identityExpanded = false })
                        identities.filter { it.enable }.forEach { identity ->
                            DropdownMenuItem(
                                text = { Text("${identity.name} (${identity.userEmail})") },
                                onClick = { selectedIdentityId = identity.id; identityExpanded = false }
                            )
                        }
                    }
                }

                var remoteExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = remoteExpanded,
                    onExpandedChange = { remoteExpanded = it }
                ) {
                    OutlinedTextField(
                        value = remoteAccounts.find { it.id == selectedRemoteAccountId }?.name ?: "选择认证方式",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("认证方式") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = remoteExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = remoteExpanded, onDismissRequest = { remoteExpanded = false }) {
                        DropdownMenuItem(text = { Text("不设置") }, onClick = { selectedRemoteAccountId = null; remoteExpanded = false })
                        remoteAccounts.filter { it.enable }.forEach { account ->
                            DropdownMenuItem(
                                text = { Text("${account.name} (${account.type})") },
                                onClick = { selectedRemoteAccountId = account.id; remoteExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = selectedRemoteBranchName ?: "",
                    onValueChange = { selectedRemoteBranchName = if (it.isBlank()) null else it },
                    label = { Text("远程分支（可选）") },
                    placeholder = { Text("如: production, release/v1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedIdentityId, selectedRemoteAccountId, selectedRemoteBranchName) }) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBranchDialog(
    projectPath: String,
    baseBranch: String,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var newBranchName by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建分支") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("基于分支: $baseBranch", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = newBranchName,
                    onValueChange = { newBranchName = it; isError = false },
                    label = { Text("新分支名称 *") },
                    placeholder = { Text("如: feature/login") },
                    isError = isError,
                    supportingText = { if (isError) Text("分支名不能为空") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newBranchName.isBlank()) {
                        isError = true
                        return@Button
                    }
                    onCreate(newBranchName)
                },
                enabled = newBranchName.isNotBlank()
            ) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

fun getBranches(projectPath: String): Pair<List<String>, String?> {
    return try {
        val gitDir = File(projectPath, ".git")
        if (!gitDir.exists()) return Pair(emptyList(), null)

        val currentBranchProcess = ProcessBuilder("git", "rev-parse", "--abbrev-ref", "HEAD")
            .directory(File(projectPath))
            .redirectErrorStream(true)
            .start()
        val currentBranchOutput = currentBranchProcess.inputStream.bufferedReader().readText().trim()
        val currentBranch = if (currentBranchOutput.startsWith("fatal") || currentBranchOutput.startsWith("error")) null else currentBranchOutput
        
        val process = ProcessBuilder("git", "branch", "--format=%(refname:short)")
            .directory(File(projectPath))
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        val exitCode = process.waitFor()

        val branches = mutableListOf<String>()
        var currentDetectedBranch: String? = null

        if (exitCode == 0) {
            for (line in output.trim().split("\n")) {
                val branch = line.trim()
                if (branch.startsWith("* ")) {
                    currentDetectedBranch = branch.substring(2).trim()
                    branches.add(branch)
                } else if (branch.isNotBlank() && branch != "*") {
                    branches.add(branch)
                }
            }
        }

        Pair(branches, currentBranch ?: currentDetectedBranch)
    } catch (e: Exception) {
        Pair(emptyList(), null)
    }
}
