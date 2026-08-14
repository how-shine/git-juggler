package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.AuthType
import com.github.howshine.gitjuggler.model.RemoteAccount
import com.github.howshine.gitjuggler.util.generateId
import kotlinx.coroutines.launch

@Composable
fun RemoteAccountsScreen() {
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val saveSettings = settingsContext.saveSettings

    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<RemoteAccount?>(null) }
    var deletingAccount by remember { mutableStateOf<RemoteAccount?>(null) }

    val coroutineScope = rememberCoroutineScope()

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
            Text("🔑 远程认证管理", style = MaterialTheme.typography.headlineMedium)
            Button(onClick = { showAddDialog = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("添加远程认证")
                }
            }
        }
        HorizontalDivider()

        if (settings.remoteAccounts.isEmpty()) {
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
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("暂无远程认证", style = MaterialTheme.typography.bodyLarge)
                        Text("点击「添加远程认证」创建 SSH 密钥或 HTTPS 凭证", style = MaterialTheme.typography.bodySmall)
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
                    // 表头
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("名称", modifier = Modifier.weight(1.2f), style = MaterialTheme.typography.labelMedium)
                        Text("类型", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium)
                        Text("凭证", modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.labelMedium)
                        Text("状态", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium)
                        Text("操作", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider()

                    settings.remoteAccounts.forEach { account ->
                        RemoteAccountListItem(
                            account = account,
                            onEdit = {
                                editingAccount = account
                                showEditDialog = true
                            },
                            onDelete = {
                                deletingAccount = account
                                showDeleteDialog = true
                            },
                            onToggleEnable = {
                                val updatedAccounts = settings.remoteAccounts.map { acc ->
                                    if (acc.id == account.id) {
                                        acc.copy(enable = !acc.enable)
                                    } else {
                                        acc
                                    }
                                }
                                saveSettings(settings.copy(remoteAccounts = updatedAccounts))
                            }
                        )
                    }
                }
            }
        }
    }

    // 添加对话框
    if (showAddDialog) {
        RemoteAccountDialog(
            title = "添加远程认证",
            account = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { newAccount ->
                coroutineScope.launch {
                    val updatedAccounts = settings.remoteAccounts + newAccount
                    saveSettings(settings.copy(remoteAccounts = updatedAccounts))
                    showAddDialog = false
                }
            }
        )
    }

    // 编辑对话框
    if (showEditDialog && editingAccount != null) {
        RemoteAccountDialog(
            title = "编辑远程认证",
            account = editingAccount,
            onDismiss = {
                showEditDialog = false
                editingAccount = null
            },
            onConfirm = { updatedAccount ->
                coroutineScope.launch {
                    val updatedAccounts = settings.remoteAccounts.map { acc ->
                        if (acc.id == updatedAccount.id) updatedAccount else acc
                    }
                    saveSettings(settings.copy(remoteAccounts = updatedAccounts))
                    showEditDialog = false
                    editingAccount = null
                }
            }
        )
    }

    // 删除确认
    if (showDeleteDialog && deletingAccount != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                deletingAccount = null
            },
            title = { Text("确认删除") },
            text = {
                Text("确定要删除远程认证「${deletingAccount!!.name}」吗？\n此操作不可撤销。")
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val updatedAccounts = settings.remoteAccounts.filter { it.id != deletingAccount!!.id }
                            saveSettings(settings.copy(remoteAccounts = updatedAccounts))
                            showDeleteDialog = false
                            deletingAccount = null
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
                    deletingAccount = null
                }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
fun RemoteAccountListItem(
    account: RemoteAccount,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleEnable: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (!account.enable) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                } else {
                    androidx.compose.ui.graphics.Color.Transparent
                }
            )
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 名称 + 禁用标记
        Row(
            modifier = Modifier.weight(1.2f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(account.name, style = MaterialTheme.typography.bodyMedium)
            if (!account.enable) {
                Surface(
                    color = MaterialTheme.colorScheme.error,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        "已禁用",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onError
                    )
                }
            }
        }

        // 类型
        Text(
            account.type.name,
            modifier = Modifier.weight(0.8f),
            style = MaterialTheme.typography.bodyMedium
        )

        // 凭证（显示路径或用户名）
        val credential = when (account.type) {
            AuthType.SSH -> account.sshKeyPath ?: "未设置"
            AuthType.HTTPS -> account.httpUsername ?: "未设置用户名"
        }
        Text(
            credential,
            modifier = Modifier.weight(1.5f),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )

        // 启用开关
        Switch(
            checked = account.enable,
            onCheckedChange = { onToggleEnable() },
            modifier = Modifier.weight(0.8f)
        )

        // 操作按钮
        Row(
            modifier = Modifier.weight(0.8f),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Edit, contentDescription = "编辑", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = "删除", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun RemoteAccountDialog(
    title: String,
    account: RemoteAccount?,
    onDismiss: () -> Unit,
    onConfirm: (RemoteAccount) -> Unit
) {
    var name by remember(account) { mutableStateOf(account?.name ?: "") }
    var type by remember(account) { mutableStateOf(account?.type ?: AuthType.SSH) }
    var sshKeyPath by remember(account) { mutableStateOf(account?.sshKeyPath ?: "") }
    var httpUsername by remember(account) { mutableStateOf(account?.httpUsername ?: "") }
    var httpPassword by remember(account) { mutableStateOf(account?.httpPassword ?: "") }
    var enable by remember(account) { mutableStateOf(account?.enable ?: true) }

    var nameError by remember { mutableStateOf(false) }
    var sshKeyPathError by remember { mutableStateOf(false) }
    var httpUsernameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 显示名称
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = it.isBlank()
                    },
                    label = { Text("认证名称 *") },
                    isError = nameError,
                    supportingText = {
                        if (nameError) Text("名称不能为空", color = MaterialTheme.colorScheme.error)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 认证类型（单选组）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("认证类型:", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = type == AuthType.SSH,
                            onClick = { type = AuthType.SSH }
                        )
                        Text("SSH", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = type == AuthType.HTTPS,
                            onClick = { type = AuthType.HTTPS }
                        )
                        Text("HTTPS", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                // 根据类型显示不同字段
                when (type) {
                    AuthType.SSH -> {
                        OutlinedTextField(
                            value = sshKeyPath,
                            onValueChange = {
                                sshKeyPath = it
                                sshKeyPathError = it.isBlank()
                            },
                            label = { Text("SSH 私钥路径 *") },
                            placeholder = { Text("如: ~/.ssh/id_rsa_work") },
                            isError = sshKeyPathError,
                            supportingText = {
                                if (sshKeyPathError) Text("私钥路径不能为空", color = MaterialTheme.colorScheme.error)
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    AuthType.HTTPS -> {
                        OutlinedTextField(
                            value = httpUsername,
                            onValueChange = {
                                httpUsername = it
                                httpUsernameError = it.isBlank()
                            },
                            label = { Text("用户名") },
                            placeholder = { Text("可选") },
                            isError = httpUsernameError,
                            supportingText = {
                                if (httpUsernameError) Text(
                                    "用户名不能为空（如果填写了密码则必填）",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = httpPassword,
                            onValueChange = { httpPassword = it },
                            label = { Text("密码 / Token") },
                            placeholder = { Text("可选，实际存储于系统凭据管理器") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        // 提示信息
                        Text(
                            text = "⚠️ 密码/Token 将存储在系统凭据管理器中，settings.json 仅存储引用。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 启用状态
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = enable,
                        onCheckedChange = { enable = it }
                    )
                    Text("启用", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    nameError = name.isBlank()
                    // 根据类型校验必填字段
                    when (type) {
                        AuthType.SSH -> sshKeyPathError = sshKeyPath.isBlank()
                        AuthType.HTTPS -> {
                            // HTTPS 用户名密码至少有一个？但我们不强制，只是建议
                            sshKeyPathError = false
                        }
                    }
                    if (name.isBlank() || (type == AuthType.SSH && sshKeyPath.isBlank())) {
                        return@Button
                    }

                    val newAccount = RemoteAccount(
                        id = account?.id ?: generateId(),
                        name = name.trim(),
                        type = type,
                        sshKeyPath = if (type == AuthType.SSH) sshKeyPath.ifBlank { null } else null,
                        httpUsername = if (type == AuthType.HTTPS) httpUsername.ifBlank { null } else null,
                        httpPassword = if (type == AuthType.HTTPS) httpPassword.ifBlank { null } else null,
                        enable = enable
                    )
                    onConfirm(newAccount)
                }
            ) {
                Text(if (account == null) "添加" else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}