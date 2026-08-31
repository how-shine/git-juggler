package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.util.IdGeneratorUtils
import com.github.howshine.gitjuggler.util.LocalSettings
import kotlinx.coroutines.launch

@Composable
fun IdentitiesScreen() {
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val saveSettings = settingsContext.saveSettings

    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var editingIdentity by remember { mutableStateOf<Identity?>(null) }
    var deletingIdentity by remember { mutableStateOf<Identity?>(null) }

    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("👤 提交人管理", style = MaterialTheme.typography.headlineMedium)
            // ✅ 修复：使用 Row 包裹 Icon 和 Text，避免实验性 icon 参数
            Button(onClick = { showAddDialog = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("添加提交人")
                }
            }
        }
        HorizontalDivider()

        // --- 列表或空状态（保持不变）---
        if (settings.identities.isEmpty()) {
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
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("暂无提交人", style = MaterialTheme.typography.bodyLarge)
                        Text("点击「添加提交人」创建第一个身份", style = MaterialTheme.typography.bodySmall)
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
                        Text("用户名", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("邮箱", modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.labelMedium)
                        Text("状态", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium)
                        Text("操作", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider()

                    settings.identities.forEach { identity ->
                        IdentityListItem(
                            identity = identity,
                            onEdit = {
                                editingIdentity = identity
                                showEditDialog = true
                            },
                            onDelete = {
                                deletingIdentity = identity
                                showDeleteDialog = true
                            },
                            onToggleDefault = {
                                val updatedIdentities = settings.identities.map { id ->
                                    id.copy(isDefault = (id.id == identity.id))
                                }
                                saveSettings(settings.copy(identities = updatedIdentities))
                            },
                            onToggleEnable = {
                                val updatedIdentities = settings.identities.map { id ->
                                    if (id.id == identity.id) {
                                        id.copy(enable = !id.enable)
                                    } else {
                                        id
                                    }
                                }
                                saveSettings(settings.copy(identities = updatedIdentities))
                            }
                        )
                    }
                }
            }
        }
    }

    // --- 对话框（完全不变）---
    if (showAddDialog) {
        IdentityDialog(
            title = "添加提交人",
            identity = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { newIdentity ->
                coroutineScope.launch {
                    val updatedIdentities = if (newIdentity.isDefault) {
                        settings.identities.map { it.copy(isDefault = false) } + newIdentity
                    } else {
                        settings.identities + newIdentity
                    }
                    saveSettings(settings.copy(identities = updatedIdentities))
                    showAddDialog = false
                }
            }
        )
    }

    if (showEditDialog && editingIdentity != null) {
        IdentityDialog(
            title = "编辑提交人",
            identity = editingIdentity,
            onDismiss = {
                showEditDialog = false
                editingIdentity = null
            },
            onConfirm = { updatedIdentity ->
                coroutineScope.launch {
                    val updatedIdentities = if (updatedIdentity.isDefault) {
                        settings.identities.map { it.copy(isDefault = (it.id == updatedIdentity.id)) }
                    } else {
                        settings.identities.map { id ->
                            if (id.id == updatedIdentity.id) updatedIdentity else id
                        }
                    }
                    saveSettings(settings.copy(identities = updatedIdentities))
                    showEditDialog = false
                    editingIdentity = null
                }
            }
        )
    }

    if (showDeleteDialog && deletingIdentity != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                deletingIdentity = null
            },
            title = { Text("确认删除") },
            text = {
                Text("确定要删除提交人「${deletingIdentity!!.name}」吗？\n此操作不可撤销。")
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val updatedIdentities = settings.identities.filter { it.id != deletingIdentity!!.id }
                            val finalIdentities = if (deletingIdentity!!.isDefault && updatedIdentities.isNotEmpty()) {
                                updatedIdentities.mapIndexed { index, id ->
                                    if (index == 0) id.copy(isDefault = true) else id.copy(isDefault = false)
                                }
                            } else {
                                updatedIdentities
                            }
                            saveSettings(settings.copy(identities = finalIdentities))
                            showDeleteDialog = false
                            deletingIdentity = null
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
                    deletingIdentity = null
                }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
fun IdentityListItem(
    identity: Identity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleDefault: () -> Unit,
    onToggleEnable: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                when {
                    !identity.enable -> MaterialTheme.colorScheme.errorContainer
                    identity.isDefault -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }
            )
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1.2f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(identity.name, style = MaterialTheme.typography.bodyMedium)
            if (identity.isDefault) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        "默认",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            if (!identity.enable) {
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

        Text(identity.userName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(identity.userEmail, modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.bodyMedium)

        Switch(
            checked = identity.enable,
            onCheckedChange = { onToggleEnable() },
            modifier = Modifier.weight(0.8f)
        )

        Row(
            modifier = Modifier.weight(0.8f),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!identity.isDefault && identity.enable) {
                IconButton(
                    onClick = onToggleDefault,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.StarBorder,
                        contentDescription = "设为默认",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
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
fun IdentityDialog(
    title: String,
    identity: Identity?,
    onDismiss: () -> Unit,
    onConfirm: (Identity) -> Unit
) {
    var name by remember(identity) { mutableStateOf(identity?.name ?: "") }
    var userName by remember(identity) { mutableStateOf(identity?.userName ?: "") }
    var userEmail by remember(identity) { mutableStateOf(identity?.userEmail ?: "") }
    var signingKey by remember(identity) { mutableStateOf(identity?.signingKey ?: "") }
    var isDefault by remember(identity) { mutableStateOf(identity?.isDefault ?: false) }
    var enable by remember(identity) { mutableStateOf(identity?.enable ?: true) }

    var nameError by remember { mutableStateOf(false) }
    var userNameError by remember { mutableStateOf(false) }
    var userEmailError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            // ⭐ 关键修改：添加滚动 + 最大高度限制
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(max = 500.dp), // 超过此高度滚动
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = it.isBlank()
                    },
                    label = { Text("显示名称 *") },
                    isError = nameError,
                    supportingText = {
                        if (nameError) Text("显示名称不能为空", color = MaterialTheme.colorScheme.error)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = userName,
                    onValueChange = {
                        userName = it
                        userNameError = it.isBlank()
                    },
                    label = { Text("Git user.name *") },
                    isError = userNameError,
                    supportingText = {
                        if (userNameError) Text("user.name 不能为空", color = MaterialTheme.colorScheme.error)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = userEmail,
                    onValueChange = {
                        userEmail = it
                        userEmailError = it.isBlank()
                    },
                    label = { Text("Git user.email *") },
                    isError = userEmailError,
                    supportingText = {
                        if (userEmailError) Text("user.email 不能为空", color = MaterialTheme.colorScheme.error)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = signingKey,
                    onValueChange = { signingKey = it },
                    label = { Text("签名密钥 (可选)") },
                    placeholder = { Text("如: A1B2C3D4E5F6 或 ~/.ssh/id_rsa.pub") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 默认身份
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = isDefault,
                        onCheckedChange = { isDefault = it }
                    )
                    Text("设为默认提交人", style = MaterialTheme.typography.bodyMedium)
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
                    userNameError = userName.isBlank()
                    userEmailError = userEmail.isBlank()
                    if (name.isBlank() || userName.isBlank() || userEmail.isBlank()) {
                        return@Button
                    }

                    val newIdentity = Identity(
                        id = identity?.id ?: IdGeneratorUtils.generateId(),
                        name = name.trim(),
                        userName = userName.trim(),
                        userEmail = userEmail.trim(),
                        signingKey = signingKey.ifBlank { null },
                        isDefault = isDefault,
                        enable = enable
                    )
                    onConfirm(newIdentity)
                }
            ) {
                Text(if (identity == null) "添加" else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}