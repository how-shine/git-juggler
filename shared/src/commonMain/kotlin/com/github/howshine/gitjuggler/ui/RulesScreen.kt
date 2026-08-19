package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.RemoteMapping
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.util.GitHookUtils
import com.github.howshine.gitjuggler.util.LocalSettings
import com.github.howshine.gitjuggler.util.SshConfigUtils
import com.github.howshine.gitjuggler.util.generateId
import kotlinx.coroutines.launch

@Composable
fun RulesScreen() {
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val saveSettings = settingsContext.saveSettings

    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("分支规则", "远程映射")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("🔄 自动切换规则", style = MaterialTheme.typography.headlineMedium)

        // 钩子安装卡片
        HookInstallCard(settings = settings)

        // SSH Config 卡片
        SshConfigCard(settings = settings)

        // Tab 切换
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        // 根据选中的 Tab 显示不同内容
        when (selectedTab) {
            0 -> BranchRulesTab(settings, saveSettings)
            1 -> RemoteMappingsTab(settings, saveSettings)
        }
    }
}

// ==================== 分支规则 Tab ====================

@Composable
fun BranchRulesTab(settings: Settings, saveSettings: (Settings) -> Unit) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<BranchRule?>(null) }
    var deletingRule by remember { mutableStateOf<BranchRule?>(null) }
    val coroutineScope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 标题栏 + 添加按钮
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("分支规则", style = MaterialTheme.typography.titleMedium)
            Button(onClick = { showAddDialog = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("添加规则")
                }
            }
        }

        if (settings.branchRules.isEmpty()) {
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
                    Text("暂无分支规则", style = MaterialTheme.typography.bodyLarge)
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
                        Text("仓库", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("分支模式", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("提交人", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("操作", modifier = Modifier.weight(0.6f), style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider()

                    settings.branchRules.forEach { rule ->
                        val identityName = settings.identities.find { it.id == rule.identityId }?.name ?: "未知"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                rule.repoPath ?: "全局",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                rule.branchPattern,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                identityName,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(modifier = Modifier.weight(0.6f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = {
                                    editingRule = rule
                                    showEditDialog = true
                                }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "编辑",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = {
                                    deletingRule = rule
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
        BranchRuleDialog(
            title = "添加分支规则",
            rule = null,
            identities = settings.identities,
            onDismiss = { showAddDialog = false },
            onConfirm = { newRule ->
                coroutineScope.launch {
                    saveSettings(settings.copy(branchRules = settings.branchRules + newRule))
                    showAddDialog = false
                }
            }
        )
    }

    // 编辑对话框
    if (showEditDialog && editingRule != null) {
        BranchRuleDialog(
            title = "编辑分支规则",
            rule = editingRule,
            identities = settings.identities,
            onDismiss = {
                showEditDialog = false
                editingRule = null
            },
            onConfirm = { updatedRule ->
                coroutineScope.launch {
                    val updatedRules = settings.branchRules.map {
                        if (it.id == updatedRule.id) updatedRule else it
                    }
                    saveSettings(settings.copy(branchRules = updatedRules))
                    showEditDialog = false
                    editingRule = null
                }
            }
        )
    }

    // 删除确认
    if (showDeleteDialog && deletingRule != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                deletingRule = null
            },
            title = { Text("确认删除") },
            text = { Text("确定要删除这条分支规则吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val updatedRules = settings.branchRules.filter { it.id != deletingRule!!.id }
                            saveSettings(settings.copy(branchRules = updatedRules))
                            showDeleteDialog = false
                            deletingRule = null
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
                    deletingRule = null
                }) {
                    Text("取消")
                }
            }
        )
    }
}

// ==================== 分支规则对话框 ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BranchRuleDialog(
    title: String,
    rule: BranchRule?,
    identities: List<com.github.howshine.gitjuggler.model.Identity>,
    onDismiss: () -> Unit,
    onConfirm: (BranchRule) -> Unit
) {
    var repoPath by remember(rule) { mutableStateOf(rule?.repoPath ?: "") }
    var branchPattern by remember(rule) { mutableStateOf(rule?.branchPattern ?: "") }
    var identityId by remember(rule) {
        mutableStateOf(
            rule?.identityId ?: identities.firstOrNull { it.enable }?.id ?: ""
        )
    }

    var repoPathError by remember { mutableStateOf(false) }
    var branchPatternError by remember { mutableStateOf(false) }
    var identityIdError by remember { mutableStateOf(false) }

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
                        repoPathError = false
                    },
                    label = { Text("仓库路径 (可选)") },
                    placeholder = { Text("留空表示全局规则") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = branchPattern,
                    onValueChange = {
                        branchPattern = it
                        branchPatternError = it.isBlank()
                    },
                    label = { Text("分支模式 *") },
                    placeholder = { Text("如: feature/*, main, release/*") },
                    isError = branchPatternError,
                    supportingText = {
                        if (branchPatternError) Text("分支模式不能为空", color = MaterialTheme.colorScheme.error)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 提交人下拉选择
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = identities.find { it.id == identityId }?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("选择提交人 *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        isError = identityIdError,
                        supportingText = {
                            if (identityIdError) Text("请选择提交人", color = MaterialTheme.colorScheme.error)
                        },
                        modifier = Modifier
                            .fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        println(identities)
                        identities.filter { it.enable }.forEach { identity ->
                            DropdownMenuItem(
                                text = { Text("${identity.name} (${identity.userEmail})") },
                                onClick = {
                                    identityId = identity.id
                                    identityIdError = false
                                    expanded = false
                                }
                            )
                        }
                        if (identities.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("暂无可用提交人，请先添加") },
                                enabled = false,
                                onClick = {}
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    branchPatternError = branchPattern.isBlank()
                    identityIdError = identityId.isBlank()
                    if (branchPattern.isBlank() || identityId.isBlank()) {
                        return@Button
                    }

                    val newRule = BranchRule(
                        id = rule?.id ?: generateId(),
                        repoPath = repoPath.ifBlank { null },
                        branchPattern = branchPattern.trim(),
                        identityId = identityId
                    )
                    onConfirm(newRule)
                }
            ) {
                Text(if (rule == null) "添加" else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

// ==================== 远程映射 Tab ====================

@Composable
fun RemoteMappingsTab(settings: Settings, saveSettings: (Settings) -> Unit) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var editingMapping by remember { mutableStateOf<RemoteMapping?>(null) }
    var deletingMapping by remember { mutableStateOf<RemoteMapping?>(null) }
    val coroutineScope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("远程映射", style = MaterialTheme.typography.titleMedium)
            Button(onClick = { showAddDialog = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("添加映射")
                }
            }
        }

        if (settings.remoteMappings.isEmpty()) {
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
                    Text("暂无远程映射", style = MaterialTheme.typography.bodyLarge)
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
                        Text("URL 模式", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("远程认证", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("操作", modifier = Modifier.weight(0.6f), style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider()

                    settings.remoteMappings.forEach { mapping ->
                        val accountName =
                            settings.remoteAccounts.find { it.id == mapping.remoteAccountId }?.name ?: "未知"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                mapping.urlPattern,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                accountName,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(modifier = Modifier.weight(0.6f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = {
                                    editingMapping = mapping
                                    showEditDialog = true
                                }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "编辑",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = {
                                    deletingMapping = mapping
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
        RemoteMappingDialog(
            title = "添加远程映射",
            mapping = null,
            remoteAccounts = settings.remoteAccounts,
            onDismiss = { showAddDialog = false },
            onConfirm = { newMapping ->
                coroutineScope.launch {
                    saveSettings(settings.copy(remoteMappings = settings.remoteMappings + newMapping))
                    showAddDialog = false
                }
            }
        )
    }

    // 编辑对话框
    if (showEditDialog && editingMapping != null) {
        RemoteMappingDialog(
            title = "编辑远程映射",
            mapping = editingMapping,
            remoteAccounts = settings.remoteAccounts,
            onDismiss = {
                showEditDialog = false
                editingMapping = null
            },
            onConfirm = { updatedMapping ->
                coroutineScope.launch {
                    val updatedMappings = settings.remoteMappings.map {
                        if (it.id == updatedMapping.id) updatedMapping else it
                    }
                    saveSettings(settings.copy(remoteMappings = updatedMappings))
                    showEditDialog = false
                    editingMapping = null
                }
            }
        )
    }

    // 删除确认
    if (showDeleteDialog && deletingMapping != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                deletingMapping = null
            },
            title = { Text("确认删除") },
            text = { Text("确定要删除这条远程映射吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val updatedMappings = settings.remoteMappings.filter { it.id != deletingMapping!!.id }
                            saveSettings(settings.copy(remoteMappings = updatedMappings))
                            showDeleteDialog = false
                            deletingMapping = null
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
                    deletingMapping = null
                }) {
                    Text("取消")
                }
            }
        )
    }
}

// ==================== 远程映射对话框 ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteMappingDialog(
    title: String,
    mapping: RemoteMapping?,
    remoteAccounts: List<com.github.howshine.gitjuggler.model.RemoteAccount>,
    onDismiss: () -> Unit,
    onConfirm: (RemoteMapping) -> Unit
) {
    var urlPattern by remember(mapping) { mutableStateOf(mapping?.urlPattern ?: "") }
    var remoteAccountId by remember(mapping) {
        mutableStateOf(
            mapping?.remoteAccountId ?: remoteAccounts.firstOrNull { it.enable }?.id ?: ""
        )
    }

    var urlPatternError by remember { mutableStateOf(false) }
    var remoteAccountIdError by remember { mutableStateOf(false) }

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
                    value = urlPattern,
                    onValueChange = {
                        urlPattern = it
                        urlPatternError = it.isBlank()
                    },
                    label = { Text("URL 模式 *") },
                    placeholder = { Text("如: git@github.com:company/*, https://gitee.com/*") },
                    isError = urlPatternError,
                    supportingText = {
                        if (urlPatternError) Text("URL 模式不能为空", color = MaterialTheme.colorScheme.error)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 远程认证下拉选择
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = remoteAccounts.find { it.id == remoteAccountId }?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("选择远程认证 *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        isError = remoteAccountIdError,
                        supportingText = {
                            if (remoteAccountIdError) Text("请选择远程认证", color = MaterialTheme.colorScheme.error)
                        },
                        modifier = Modifier
                            .fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        println(remoteAccounts)
                        remoteAccounts.filter { it.enable }.forEach { account ->
                            DropdownMenuItem(
                                text = { Text("${account.name} (${account.type})") },
                                onClick = {
                                    remoteAccountId = account.id
                                    remoteAccountIdError = false
                                    expanded = false
                                }
                            )
                        }
                        if (remoteAccounts.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("暂无可用远程认证，请先添加") },
                                enabled = false,
                                onClick = {}
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    urlPatternError = urlPattern.isBlank()
                    remoteAccountIdError = remoteAccountId.isBlank()
                    if (urlPattern.isBlank() || remoteAccountId.isBlank()) {
                        return@Button
                    }

                    val newMapping = RemoteMapping(
                        id = mapping?.id ?: generateId(),
                        urlPattern = urlPattern.trim(),
                        remoteAccountId = remoteAccountId
                    )
                    onConfirm(newMapping)
                }
            ) {
                Text(if (mapping == null) "添加" else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
fun HookInstallCard(settings: Settings) {
    val coroutineScope = rememberCoroutineScope()
    var repoPathInput by remember { mutableStateOf("") }
    var installStatus by remember { mutableStateOf<String?>(null) }
    var isInstalled by remember { mutableStateOf(false) }

    // 检查钩子状态（当路径变化时）
    LaunchedEffect(repoPathInput) {
        if (repoPathInput.isNotBlank()) {
            isInstalled = GitHookUtils.isHookInstalled(repoPathInput)
        } else {
            isInstalled = false
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📌 安装 pre-commit 钩子", style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = repoPathInput,
                    onValueChange = { repoPathInput = it },
                    label = { Text("仓库路径 *") },
                    placeholder = { Text("如: /path/to/your/repo") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (repoPathInput.isBlank()) {
                            installStatus = "请输入仓库路径"
                            return@Button
                        }
                        coroutineScope.launch {
                            val success = GitHookUtils.installHook(repoPathInput, settings)
                            if (success) {
                                installStatus = "✅ 钩子安装成功！"
                                isInstalled = true
                            } else {
                                installStatus = "❌ 安装失败，请检查路径是否为有效 Git 仓库"
                                isInstalled = false
                            }
                        }
                    }
                ) {
                    Text("安装/更新")
                }
                if (isInstalled) {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                GitHookUtils.uninstallHook(repoPathInput)
                                isInstalled = false
                                installStatus = "已卸载钩子"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("卸载")
                    }
                }
            }

            // 状态提示
            if (installStatus != null) {
                Text(
                    text = installStatus!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (installStatus!!.contains("成功") || installStatus!!.contains("已卸载")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

            // 显示当前仓库已应用的规则
            if (repoPathInput.isNotBlank()) {
                val rules = settings.branchRules.filter { it.repoPath == null || it.repoPath == repoPathInput }
                if (rules.isNotEmpty()) {
                    Text("当前规则:", style = MaterialTheme.typography.labelSmall)
                    rules.forEach { rule ->
                        val identity = settings.identities.find { it.id == rule.identityId }
                        Text(
                            "  • ${rule.branchPattern} -> ${identity?.name ?: "未知"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    Text("⚠️ 该仓库没有关联的分支规则，钩子将不会切换身份", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun SshConfigCard(settings: Settings) {
    val scope = rememberCoroutineScope()
    var applyStatus by remember { mutableStateOf<String?>(null) }

    // ✅ 使用 mutableStateOf 并初始为 false，通过 LaunchedEffect 异步加载真实状态
    var isApplied by remember { mutableStateOf(false) }

    // 加载初始状态（仅在首次组合时执行）
    LaunchedEffect(Unit) {
        isApplied = SshConfigUtils.isSshConfigApplied()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🔑 SSH Config 管家", style = MaterialTheme.typography.titleMedium)

            Text(
                text = "根据远程映射规则自动生成 ~/.ssh/config 并配置 Git URL 重写，实现按 URL 自动切换密钥。",
                style = MaterialTheme.typography.bodySmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                SshConfigUtils.applyMappings(settings)
                                // ✅ 应用成功后重新检查状态
                                isApplied = SshConfigUtils.isSshConfigApplied()
                                applyStatus = "✅ SSH Config 已应用！"
                            } catch (e: Exception) {
                                applyStatus = "❌ 应用失败: ${e.message}"
                                isApplied = false
                            }
                        }
                    }
                ) {
                    Text("应用所有映射")
                }

                if (isApplied) {
                    Button(
                        onClick = {
                            scope.launch {
                                SshConfigUtils.clearAllGitRewrites()
                                // ✅ 清除后重新检查状态
                                isApplied = SshConfigUtils.isSshConfigApplied()
                                applyStatus = "已清除 Git 重写规则"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("清除 Git 重写")
                    }
                }
            }

            // 状态提示
            if (applyStatus != null) {
                Text(
                    text = applyStatus!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (applyStatus!!.contains("成功") || applyStatus!!.contains("已清除"))
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error
                )
            }

            if (settings.remoteMappings.isEmpty()) {
                Text(
                    text = "⚠️ 暂无远程映射规则，请先添加",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    text = "当前有 ${settings.remoteMappings.size} 条映射规则",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // ✅ 显示当前 SSH Config 状态
            Text(
                text = if (isApplied) "✅ SSH Config 已应用" else "❌ SSH Config 未应用",
                style = MaterialTheme.typography.bodySmall,
                color = if (isApplied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}