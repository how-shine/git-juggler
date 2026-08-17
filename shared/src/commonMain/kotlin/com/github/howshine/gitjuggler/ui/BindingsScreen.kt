package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.util.LocalSettings
import kotlinx.coroutines.launch

@Composable
fun BindingsScreen() {
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val saveSettings = settingsContext.saveSettings
    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var editingBinding by remember { mutableStateOf<ProjectBinding?>(null) }
    var deletingBinding by remember { mutableStateOf<ProjectBinding?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("📦 项目绑定", style = MaterialTheme.typography.headlineMedium)
            Button(onClick = { showAddDialog = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("添加绑定")
                }
            }
        }
        HorizontalDivider()

        if (settings.projectBindings.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(48.dp))
                        Text("暂无项目绑定", style = MaterialTheme.typography.bodyLarge)
                        Text("为特定仓库绑定默认提交人或远程认证", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("仓库路径", modifier = Modifier.weight(2f), style = MaterialTheme.typography.labelMedium)
                        Text("提交人", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("远程认证", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("操作", modifier = Modifier.weight(0.6f), style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider()

                    settings.projectBindings.forEach { binding ->
                        val identityName = settings.identities.find { it.id == binding.identityId }?.name ?: "未设置"
                        val remoteName =
                            settings.remoteAccounts.find { it.id == binding.remoteAccountId }?.name ?: "未设置"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                binding.repoPath,
                                modifier = Modifier.weight(2f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                identityName,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                remoteName,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(modifier = Modifier.weight(0.6f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = {
                                    editingBinding = binding
                                    showEditDialog = true
                                }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "编辑",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = {
                                    deletingBinding = binding
                                    showDeleteDialog = true
                                }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "删除",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 添加对话框
    if (showAddDialog) {
        BindingDialog(
            title = "添加项目绑定",
            binding = null,
            identities = settings.identities,
            remoteAccounts = settings.remoteAccounts,
            existingPaths = settings.projectBindings.map { it.repoPath },
            onDismiss = { showAddDialog = false },
            onConfirm = { newBinding ->
                scope.launch {
                    val newBindings = settings.projectBindings + newBinding
                    saveSettings(settings.copy(projectBindings = newBindings))
                    showAddDialog = false
                }
            }
        )
    }

    // 编辑对话框
    if (showEditDialog && editingBinding != null) {
        BindingDialog(
            title = "编辑项目绑定",
            binding = editingBinding,
            identities = settings.identities,
            remoteAccounts = settings.remoteAccounts,
            existingPaths = settings.projectBindings.map { it.repoPath }.filter { it != editingBinding?.repoPath },
            onDismiss = {
                showEditDialog = false
                editingBinding = null
            },
            onConfirm = { updatedBinding ->
                scope.launch {
                    val updatedBindings = settings.projectBindings.map {
                        if (it.repoPath == updatedBinding.repoPath) updatedBinding else it
                    }
                    saveSettings(settings.copy(projectBindings = updatedBindings))
                    showEditDialog = false
                    editingBinding = null
                }
            }
        )
    }

    // 删除对话框
    if (showDeleteDialog && deletingBinding != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                deletingBinding = null
            },
            title = { Text("确认删除") },
            text = { Text("确定要删除项目绑定吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val updatedBindings =
                                settings.projectBindings.filter { it.repoPath != deletingBinding!!.repoPath }
                            saveSettings(settings.copy(projectBindings = updatedBindings))
                            showDeleteDialog = false
                            deletingBinding = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    deletingBinding = null
                }) {
                    Text("取消")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BindingDialog(
    title: String,
    binding: ProjectBinding?,
    identities: List<com.github.howshine.gitjuggler.model.Identity>,
    remoteAccounts: List<com.github.howshine.gitjuggler.model.RemoteAccount>,
    existingPaths: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (ProjectBinding) -> Unit
) {
    var repoPath by remember(binding) { mutableStateOf(binding?.repoPath ?: "") }
    var identityId by remember(binding) { mutableStateOf(binding?.identityId ?: "") }
    var remoteAccountId by remember(binding) { mutableStateOf(binding?.remoteAccountId ?: "") }

    var repoPathError by remember { mutableStateOf(false) }
    var pathExistsError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = repoPath,
                    onValueChange = {
                        repoPath = it
                        repoPathError = it.isBlank()
                        pathExistsError = false
                    },
                    label = { Text("仓库路径 *") },
                    placeholder = { Text("如: /path/to/repo") },
                    isError = repoPathError || pathExistsError,
                    supportingText = {
                        if (repoPathError) Text("路径不能为空", color = MaterialTheme.colorScheme.error)
                        else if (pathExistsError) Text(
                            "该路径已绑定，请勿重复添加",
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 提交人下拉选择（可选）
                var identityExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = identityExpanded,
                    onExpandedChange = { identityExpanded = it }
                ) {
                    OutlinedTextField(
                        value = identities.find { it.id == identityId }?.name ?: "未选择",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("提交人 (可选)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = identityExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = identityExpanded,
                        onDismissRequest = { identityExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("未设置") },
                            onClick = {
                                identityId = ""
                                identityExpanded = false
                            }
                        )
                        identities.filter { it.enable }.forEach { identity ->
                            DropdownMenuItem(
                                text = { Text("${identity.name} (${identity.userEmail})") },
                                onClick = {
                                    identityId = identity.id
                                    identityExpanded = false
                                }
                            )
                        }
                    }
                }

                // 远程认证下拉选择（可选）
                var remoteExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = remoteExpanded,
                    onExpandedChange = { remoteExpanded = it }
                ) {
                    OutlinedTextField(
                        value = remoteAccounts.find { it.id == remoteAccountId }?.name ?: "未选择",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("远程认证 (可选)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = remoteExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = remoteExpanded,
                        onDismissRequest = { remoteExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("未设置") },
                            onClick = {
                                remoteAccountId = ""
                                remoteExpanded = false
                            }
                        )
                        remoteAccounts.filter { it.enable }.forEach { account ->
                            DropdownMenuItem(
                                text = { Text("${account.name} (${account.type})") },
                                onClick = {
                                    remoteAccountId = account.id
                                    remoteExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    repoPathError = repoPath.isBlank()
                    pathExistsError = false
                    if (repoPath.isBlank()) return@Button
                    // 检查路径是否已存在（编辑时排除自身）
                    if (existingPaths.contains(repoPath)) {
                        pathExistsError = true
                        return@Button
                    }
                    val newBinding = ProjectBinding(
                        repoPath = repoPath.trim(),
                        identityId = identityId.ifBlank { null },
                        remoteAccountId = remoteAccountId.ifBlank { null }
                    )
                    onConfirm(newBinding)
                }
            ) {
                Text(if (binding == null) "添加" else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}