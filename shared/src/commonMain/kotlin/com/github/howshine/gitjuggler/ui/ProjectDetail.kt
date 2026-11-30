package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.ConfigScope
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RepoHealth
import com.github.howshine.gitjuggler.model.RepoStatus
import com.github.howshine.gitjuggler.util.HookScripts
import kotlin.time.TimeMark

@Composable
internal fun ProjectDetail(
    binding: ProjectBinding,
    status: RepoStatus?,
    identities: List<Identity>,
    refreshing: Boolean,
    lastRefresh: TimeMark? = null,
    onRefresh: () -> Unit,
    onRepair: () -> Unit,
    onDiagnostics: () -> Unit,
    onPreviewPush: () -> Unit,
    onAddRule: () -> Unit,
    onEditRule: (BranchRule) -> Unit,
    onDeleteRule: (BranchRule) -> Unit,
    onGuardModeChange: (GuardMode) -> Unit,
    onOpenFolder: () -> Unit,
    onEditPath: () -> Unit,
    onUninstallHooks: () -> Unit,
    onRemoveProject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DetailHeader(
            binding = binding,
            status = status,
            refreshing = refreshing,
            lastRefresh = lastRefresh,
            onRefresh = onRefresh,
            onOpenFolder = onOpenFolder,
            onEditPath = onEditPath,
            onUninstallHooks = onUninstallHooks,
            onRemoveProject = onRemoveProject
        )

        if (status == null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            StatusCard(
                status = status,
                onRepair = onRepair,
                onDiagnostics = onDiagnostics,
                onPreviewPush = onPreviewPush
            )
            RulesSection(
                binding = binding,
                identities = identities,
                currentBranch = status.currentBranch,
                onAddRule = onAddRule,
                onEditRule = onEditRule,
                onDeleteRule = onDeleteRule
            )
            GuardSection(binding = binding, onGuardModeChange = onGuardModeChange)
        }
    }
}

@Composable
private fun DetailHeader(
    binding: ProjectBinding,
    status: RepoStatus?,
    refreshing: Boolean,
    lastRefresh: TimeMark?,
    onRefresh: () -> Unit,
    onOpenFolder: () -> Unit,
    onEditPath: () -> Unit,
    onUninstallHooks: () -> Unit,
    onRemoveProject: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val name = binding.repoPath.substringAfterLast('/').substringAfterLast('\\').ifBlank { binding.repoPath }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    binding.repoPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (refreshing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "刷新")
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "更多")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("修改路径") },
                        onClick = { menuExpanded = false; onEditPath() }
                    )
                    DropdownMenuItem(
                        text = { Text("打开目录") },
                        onClick = { menuExpanded = false; onOpenFolder() }
                    )
                    DropdownMenuItem(
                        text = { Text("卸载钩子") },
                        onClick = { menuExpanded = false; onUninstallHooks() }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("移除项目", color = MaterialTheme.colorScheme.error) },
                        onClick = { menuExpanded = false; onRemoveProject() }
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "当前分支",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            Text(
                status?.currentBranch ?: "—",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
        lastRefresh?.let {
            Text(
                "更新于 ${formatElapsed(it)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatElapsed(mark: TimeMark): String {
    val seconds = mark.elapsedNow().inWholeSeconds
    return when {
        seconds < 5 -> "刚刚"
        seconds < 60 -> "${seconds} 秒前"
        seconds < 3600 -> "${seconds / 60} 分钟前"
        else -> "${seconds / 3600} 小时前"
    }
}

@Composable
private fun StatusCard(
    status: RepoStatus,
    onRepair: () -> Unit,
    onDiagnostics: () -> Unit,
    onPreviewPush: () -> Unit,
) {
    val health = status.health
    val statusColor = health.statusColor()
    var layersExpanded by remember(status.repoPath) { mutableStateOf(false) }
    val expectedText = when {
        status.ruleBroken -> "规则引用的身份不可用"
        status.expectedIdentity != null -> {
            val identity = status.expectedIdentity
            "${identity.name} · ${identity.userName} <${identity.userEmail}>"
        }
        else -> "未匹配规则（使用全局身份）"
    }
    val actualText = listOfNotNull(
        status.actualName,
        status.actualEmail?.let { "<$it>" }
    ).joinToString(" ").ifBlank { "未设置" }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    health.icon(),
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    health.title(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor
                )
            }

            if (health == RepoHealth.INVALID) {
                Text(
                    status.errorMessage ?: "路径不可用",
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor
                )
            } else {
                InfoLine("期望", expectedText)
                InfoLine("实际", actualText)
                if (status.nameMismatch) {
                    Text(
                        "姓名与规则不一致（仅提醒，推送守卫以邮箱为准）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IdentitySourceRow(status)
                if (status.unmanagedLocalIdentity) {
                    Text(
                        "⚠ 仓库级身份不是 Git Juggler 写入的，切换分支时可能被覆盖。",
                        style = MaterialTheme.typography.bodySmall,
                        color = RepoHealth.HOOK_MISSING.statusColor()
                    )
                }
                TextButton(
                    onClick = { layersExpanded = !layersExpanded },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        if (layersExpanded) "收起配置层级" else "查看配置层级",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (layersExpanded) {
                    if (status.identityLayers.isEmpty()) {
                        Text(
                            "无法读取配置层级（Git 版本可能过旧）。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        IdentityLayers(status)
                    }
                }
                InfoLine("当前分支", status.currentBranch ?: "分离 HEAD")
                InfoLine("远端", status.remoteHost ?: "无")
                val postCheckout = if (status.postCheckoutInstalled) "✓" else "✗"
                val prePush = when {
                    status.guardMode == GuardMode.OFF -> "关闭"
                    status.prePushInstalled -> "✓"
                    else -> "✗"
                }
                InfoLine("钩子", "post-checkout $postCheckout · pre-push $prePush")
                if (status.hookVersion != null && status.hookVersion != HookScripts.VERSION) {
                    Text(
                        "钩子版本 ${status.hookVersion}，当前版本 ${HookScripts.VERSION}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (status.ruleBroken) {
                    Text(
                        "请在下方「分支规则」里为当前分支重新选择一个有效身份。",
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (health == RepoHealth.DRIFT || health == RepoHealth.HOOK_MISSING) {
                    Button(onClick = onRepair) { Text("修复") }
                }
                TextButton(onClick = onPreviewPush, enabled = health != RepoHealth.INVALID) {
                    Text("预检推送")
                }
                TextButton(onClick = onDiagnostics) { Text("诊断") }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            label,
            modifier = Modifier.width(96.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RulesSection(
    binding: ProjectBinding,
    identities: List<Identity>,
    currentBranch: String?,
    onAddRule: () -> Unit,
    onEditRule: (BranchRule) -> Unit,
    onDeleteRule: (BranchRule) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "分支规则",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onAddRule) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("添加")
                }
            }

            if (binding.branches.isEmpty()) {
                Text(
                    "还没有规则。当前分支会使用全局身份。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onAddRule) { Text("为当前分支添加规则") }
            } else {
                RulesHeader()
                HorizontalDivider()
                binding.branches.forEach { rule ->
                    RuleRow(
                        rule = rule,
                        identities = identities,
                        currentBranch = currentBranch,
                        onEdit = { onEditRule(rule) },
                        onDelete = { onDeleteRule(rule) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun RulesHeader() {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("分支", Modifier.weight(1.2f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("身份", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("状态", Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(64.dp))
    }
}

@Composable
private fun RuleRow(
    rule: BranchRule,
    identities: List<Identity>,
    currentBranch: String?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val identity = identities.find { it.id == rule.identityId }
    val state = when {
        rule.identityId == null -> "未设置身份"
        identity == null -> "身份已失效"
        !identity.enable -> "身份已禁用"
        rule.branchName == currentBranch -> "当前"
        else -> "生效"
    }
    val stateColor = when {
        rule.identityId == null || identity == null || !identity.enable -> MaterialTheme.colorScheme.error
        rule.branchName == currentBranch -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1.2f), verticalAlignment = Alignment.CenterVertically) {
            if (rule.branchName == currentBranch) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(rule.branchName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            identity?.name ?: "—",
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(state, Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall, color = stateColor)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "编辑", modifier = Modifier.size(14.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "删除",
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun GuardSection(
    binding: ProjectBinding,
    onGuardModeChange: (GuardMode) -> Unit,
) {
    val enabled = binding.branches.isNotEmpty()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "推送守卫",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GuardMode.entries.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(enabled = enabled) { onGuardModeChange(mode) }
                    ) {
                        RadioButton(
                            selected = binding.guardMode == mode,
                            onClick = { onGuardModeChange(mode) },
                            enabled = enabled
                        )
                        Text(mode.label(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Text(
                "推送前检查本次提交的作者/提交者，不符则中止推送。绕过：git push --no-verify",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!enabled) {
                Text(
                    "先给分支配规则，守卫才有意义。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun GuardMode.label(): String = when (this) {
    GuardMode.BLOCK -> "阻止"
    GuardMode.WARN -> "仅警告"
    GuardMode.OFF -> "关闭"
}

@Composable
private fun IdentitySourceRow(status: RepoStatus) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "来源",
            modifier = Modifier.width(96.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        IdentityScopeBadge(status)
        val origin = status.identityLayers.lastOrNull { it.email != null }?.origin
            ?: status.identityLayers.lastOrNull { it.name != null }?.origin
        if (!origin.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                origin,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IdentityScopeBadge(status: RepoStatus) {
    val scope = status.effectiveScope
    val managed = status.managedByJuggler
    val isRepoSpecific = scope == ConfigScope.LOCAL || scope == ConfigScope.WORKTREE

    val label = buildString {
        append(
            when {
                status.mixedIdentityScopes -> "混合层级"
                scope == null -> "未设置"
                else -> scope.label()
            }
        )
        if (!status.mixedIdentityScopes && isRepoSpecific) {
            append(if (managed) " · 托管" else " · 手动")
        }
    }

    val container = when {
        status.mixedIdentityScopes -> MaterialTheme.colorScheme.tertiaryContainer
        isRepoSpecific -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when {
        status.mixedIdentityScopes -> MaterialTheme.colorScheme.onTertiaryContainer
        isRepoSpecific -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(color = container, contentColor = content, shape = RoundedCornerShape(6.dp)) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun IdentityLayers(status: RepoStatus) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        status.identityLayers.forEach { layer ->
            val nameEffective = layer.scope == status.effectiveNameScope
            val emailEffective = layer.scope == status.effectiveEmailScope

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Text(
                    layer.scope.label(),
                    modifier = Modifier.width(96.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(Modifier.weight(1f)) {
                    Text(layer.name ?: "—", style = MaterialTheme.typography.bodySmall)
                    Text(
                        layer.email ?: "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val tag = when {
                    nameEffective && emailEffective -> "生效"
                    emailEffective -> "邮箱生效"
                    nameEffective -> "姓名生效"
                    else -> null
                }
                if (tag != null) {
                    Text(
                        tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
