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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.AuthType
import com.github.howshine.gitjuggler.model.RemoteAccount
import com.github.howshine.gitjuggler.util.LocalSettings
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
        // ===== 标题栏 + 添加按钮 =====
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🔑 远程认证管理",
                style = MaterialTheme.typography.headlineMedium
            )
            Button(onClick = { showAddDialog = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("添加远程认证")
                }
            }
        }
        HorizontalDivider()

        // ===== 认证列表 =====
        val enabledAccounts = settings.remoteAccounts.filter { it.enable }
        val disabledAccounts = settings.remoteAccounts.filter { !it.enable }

        if (settings.remoteAccounts.isEmpty()) {
            // 空状态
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
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "暂无远程认证",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "点击「添加远程认证」创建 SSH 密钥或 HTTPS 凭证",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            // 列表卡片
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 表头
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("名称", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("类型", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium)
                        Text("凭证", modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.labelMedium)
                        Text("状态", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium)
                        Text("操作", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider()

                    // 已启用的认证
                    enabledAccounts.forEach { account ->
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

                    // 已禁用的认证（带分隔和标识）
                    if (disabledAccounts.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text(
                            text = "已禁用",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        disabledAccounts.forEach { account ->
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
    }

    // ===== 添加对话框 =====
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

    // ===== 编辑对话框 =====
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

    // ===== 删除确认对话框 =====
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

/**
 * 单个远程认证列表项
 */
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
                    Color.Transparent
                }
            )
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(account.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)

        // 类型标签
        Surface(
            color = if (account.type == AuthType.SSH) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.weight(0.8f)
        ) {
            Text(
                account.type.name,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = if (account.type == AuthType.SSH) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }
            )
        }

        // 凭证信息
        val credentialText = when (account.type) {
            AuthType.SSH -> account.sshKeyPath ?: "未设置"
            AuthType.HTTPS -> account.httpUsername ?: "未设置"
        }
        Text(
            credentialText,
            modifier = Modifier.weight(1.5f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // 启用/禁用开关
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

/**
 * 远程认证编辑/添加对话框
 */
@OptIn(ExperimentalMaterial3Api::class)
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
                    .heightIn(max = 450.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 显示名称
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = it.isBlank()
                    },
                    label = { Text("显示名称 *") },
                    isError = nameError,
                    supportingText = {
                        if (nameError) Text("名称不能为空", color = MaterialTheme.colorScheme.error)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 认证类型下拉选择
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = type.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("认证类型 *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        AuthType.entries.forEach { authType ->
                            DropdownMenuItem(
                                text = { Text(authType.name) },
                                onClick = {
                                    type = authType
                                    expanded = false
                                    // 切换类型时清空对应字段的错误状态
                                    sshKeyPathError = false
                                    httpUsernameError = false
                                }
                            )
                        }
                    }
                }

                // 根据类型显示不同的凭证输入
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
                                if (sshKeyPathError) Text(
                                    "SSH 私钥路径不能为空",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "💡 支持 ~ 表示用户主目录，工具会自动展开为绝对路径",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AuthType.HTTPS -> {
                        OutlinedTextField(
                            value = httpUsername,
                            onValueChange = {
                                httpUsername = it
                                httpUsernameError = it.isBlank()
                            },
                            label = { Text("HTTPS 用户名 *") },
                            placeholder = { Text("如: your_username") },
                            isError = httpUsernameError,
                            supportingText = {
                                if (httpUsernameError) Text(
                                    "HTTPS 用户名不能为空",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = httpPassword,
                            onValueChange = { httpPassword = it },
                            label = { Text("HTTPS 密码/Token") },
                            placeholder = { Text("留空则使用系统凭据管理器") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "💡 密码/Token 将存储在系统凭据管理器中，不会明文保存在 settings.json",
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
                    val hasCredentialError = when (type) {
                        AuthType.SSH -> {
                            sshKeyPathError = sshKeyPath.isBlank()
                            sshKeyPathError
                        }

                        AuthType.HTTPS -> {
                            httpUsernameError = httpUsername.isBlank()
                            httpUsernameError
                        }
                    }
                    if (name.isBlank() || hasCredentialError) {
                        return@Button
                    }

                    val newAccount = RemoteAccount(
                        id = account?.id ?: generateId(),
                        name = name.trim(),
                        type = type,
                        sshKeyPath = sshKeyPath.ifBlank { null },
                        httpUsername = httpUsername.ifBlank { null },
                        httpPassword = httpPassword.ifBlank { null },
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