package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.ConfigScope
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.IdentityMode
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RemoteUrlRule
import com.github.howshine.gitjuggler.model.RepoHealth
import com.github.howshine.gitjuggler.model.RepoStatus
import com.github.howshine.gitjuggler.model.hasIdentityConfig
import com.github.howshine.gitjuggler.util.HookScripts
import com.github.howshine.gitjuggler.util.RepoError
import com.github.howshine.gitjuggler.util.gitSupportsIncludeIf

@Composable
internal fun ProjectDetail(
    binding: ProjectBinding,
    status: RepoStatus?,
    identities: List<Identity>,
    refreshing: Boolean,
    lastRefreshLabel: String? = null,
    onRefresh: () -> Unit,
    onRepair: () -> Unit,
    onDiagnostics: () -> Unit,
    onPreviewPush: () -> Unit,
    onAddRule: () -> Unit,
    onEditRule: (BranchRule) -> Unit,
    onDeleteRule: (BranchRule) -> Unit,
    onFallbackIdentityChange: (String?) -> Unit,
    onAddRemoteRule: () -> Unit,
    onEditRemoteRule: (RemoteUrlRule) -> Unit,
    onDeleteRemoteRule: (RemoteUrlRule) -> Unit,
    onGuardModeChange: (GuardMode) -> Unit,
    onIdentityModeChange: (IdentityMode) -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DetailHeader(
            binding = binding,
            status = status,
            refreshing = refreshing,
            lastRefreshLabel = lastRefreshLabel,
            onRefresh = onRefresh,
            onOpenFolder = onOpenFolder,
            onEditPath = onEditPath,
            onUninstallHooks = onUninstallHooks,
            onRemoveProject = onRemoveProject,
        )

        if (status == null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            StatusCard(
                status = status,
                onRepair = onRepair,
                onDiagnostics = onDiagnostics,
                onPreviewPush = onPreviewPush,
            )
            IdentityModeSection(
                binding = binding,
                status = status,
                onIdentityModeChange = onIdentityModeChange,
            )
            RulesSection(
                binding = binding,
                identities = identities,
                currentBranch = status.currentBranch,
                onAddRule = onAddRule,
                onEditRule = onEditRule,
                onDeleteRule = onDeleteRule,
                onFallbackIdentityChange = onFallbackIdentityChange,
            )
            RemoteRulesSection(
                binding = binding,
                identities = identities,
                nativeMode = binding.identityMode == IdentityMode.INCLUDE_IF,
                onAdd = onAddRemoteRule,
                onEdit = onEditRemoteRule,
                onDelete = onDeleteRemoteRule,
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
    lastRefreshLabel: String?,
    onRefresh: () -> Unit,
    onOpenFolder: () -> Unit,
    onEditPath: () -> Unit,
    onUninstallHooks: () -> Unit,
    onRemoveProject: () -> Unit,
) {
    val strings = LocalStrings.current
    var menuExpanded by remember { mutableStateOf(false) }
    val name =
        binding.repoPath
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .ifBlank { binding.repoPath }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    binding.repoPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (refreshing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = strings.detail.refresh)
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = strings.detail.more)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(strings.detail.editPath) },
                        onClick = {
                            menuExpanded = false
                            onEditPath()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(strings.detail.openFolder) },
                        onClick = {
                            menuExpanded = false
                            onOpenFolder()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(strings.detail.uninstallHooks) },
                        onClick = {
                            menuExpanded = false
                            onUninstallHooks()
                        },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Text(
                                strings.detail.removeProject,
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRemoveProject()
                        },
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.detail.currentBranch,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                status?.currentBranch ?: "—",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
        lastRefreshLabel?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusCard(
    status: RepoStatus,
    onRepair: () -> Unit,
    onDiagnostics: () -> Unit,
    onPreviewPush: () -> Unit,
) {
    val strings = LocalStrings.current
    val health = status.health
    val statusColor = health.statusColor()
    var layersExpanded by remember(status.repoPath) { mutableStateOf(false) }
    val expectedText =
        when {
            status.ruleBroken -> strings.detail.expectedUnavailable
            status.expectedIdentity != null -> {
                val identity = status.expectedIdentity
                "${identity.name} · ${identity.userName} <${identity.userEmail}>"
            }
            else -> strings.detail.expectedNoRule
        }
    val actualText =
        listOfNotNull(
            status.actualName,
            status.actualEmail?.let { "<$it>" },
        ).joinToString(" ").ifBlank { strings.common.notSet }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    health.icon(),
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    strings.healthTitle(health),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                )
            }

            if (health == RepoHealth.INVALID) {
                Text(
                    strings.repoError(status.error ?: RepoError.ReadFailed),
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                )
            } else {
                InfoLine(strings.detail.expected, expectedText)
                InfoLine(strings.detail.actual, actualText)
                if (status.nameMismatch) {
                    Text(
                        strings.detail.nameMismatchHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IdentitySourceRow(status)
                if (status.unmanagedLocalIdentity) {
                    Text(
                        strings.detail.unmanagedLocalWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = RepoHealth.HOOK_MISSING.statusColor(),
                    )
                }
                TextButton(
                    onClick = { layersExpanded = !layersExpanded },
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text(
                        if (layersExpanded) strings.detail.hideLayers else strings.detail.showLayers,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (layersExpanded) {
                    if (status.identityLayers.isEmpty()) {
                        Text(
                            strings.detail.layersUnavailable,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        IdentityLayers(status)
                    }
                }
                InfoLine(
                    strings.detail.identityMode,
                    strings.identityModeLabel(status.identityMode),
                )
                InfoLine(
                    strings.detail.currentBranch,
                    status.currentBranch ?: strings.detail.detachedHead,
                )
                InfoLine(strings.detail.remote, status.remoteHost ?: strings.detail.noRemote)
                val postCheckout =
                    when {
                        status.identityMode == IdentityMode.INCLUDE_IF -> strings.detail.notApplicable
                        status.postCheckoutInstalled -> "✓"
                        else -> "✗"
                    }
                val prePush =
                    when {
                        status.guardMode == GuardMode.OFF -> strings.detail.guardOff
                        status.prePushInstalled -> "✓"
                        else -> "✗"
                    }
                InfoLine(strings.detail.hooks, "post-checkout $postCheckout · pre-push $prePush")
                if (status.hookVersion != null && status.hookVersion != HookScripts.VERSION) {
                    Text(
                        strings.hookVersionMismatch(status.hookVersion, HookScripts.VERSION),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (status.ruleBroken) {
                    Text(
                        strings.detail.ruleBrokenHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (health == RepoHealth.DRIFT || health == RepoHealth.HOOK_MISSING) {
                    Button(onClick = onRepair) { Text(strings.common.repair) }
                }
                TextButton(onClick = onPreviewPush, enabled = health != RepoHealth.INVALID) {
                    Text(strings.detail.previewPush)
                }
                TextButton(onClick = onDiagnostics) { Text(strings.common.diagnostics) }
            }
        }
    }
}

@Composable
private fun InfoLine(
    label: String,
    value: String,
) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            label,
            modifier = Modifier.width(110.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun IdentityModeSection(
    binding: ProjectBinding,
    status: RepoStatus?,
    onIdentityModeChange: (IdentityMode) -> Unit,
) {
    val strings = LocalStrings.current
    val nativeSupported = gitSupportsIncludeIf(status?.gitVersion)
    val current = binding.identityMode

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                strings.detail.identityMode,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    IdentityMode.HOOK to strings.detail.modeHook,
                    IdentityMode.INCLUDE_IF to strings.detail.modeNative,
                ).forEach { (mode, label) ->
                    val enabled = mode != IdentityMode.INCLUDE_IF || nativeSupported
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier.clickable(enabled = enabled) {
                                if (mode != current) onIdentityModeChange(mode)
                            },
                    ) {
                        RadioButton(
                            selected = current == mode,
                            onClick = { if (mode != current) onIdentityModeChange(mode) },
                            enabled = enabled,
                        )
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Text(
                if (current == IdentityMode.INCLUDE_IF) {
                    strings.detail.modeNativeHint
                } else {
                    strings.detail.modeHookHint
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!nativeSupported) {
                Text(
                    strings.detail.modeUnsupported,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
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
    onFallbackIdentityChange: (String?) -> Unit,
) {
    val strings = LocalStrings.current
    var fallbackMenu by remember { mutableStateOf(false) }
    val fallbackIdentity = identities.find { it.id == binding.fallbackIdentityId }
    val selectableFallback = identities.filter { it.enable || it.id == binding.fallbackIdentityId }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.detail.branchRules,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onAddRule) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.detail.addRule)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        strings.detail.fallbackIdentity,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        fallbackIdentity?.name ?: strings.common.notSet,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Box {
                    OutlinedButton(
                        onClick = { fallbackMenu = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(fallbackIdentity?.name ?: strings.common.notSet)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = fallbackMenu,
                        onDismissRequest = { fallbackMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.common.notSet) },
                            onClick = {
                                fallbackMenu = false
                                if (binding.fallbackIdentityId != null) onFallbackIdentityChange(null)
                            },
                        )
                        selectableFallback.forEach { identity ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        identity.name +
                                            if (identity.enable) "" else " (${strings.common.disabled})",
                                    )
                                },
                                onClick = {
                                    fallbackMenu = false
                                    if (binding.fallbackIdentityId != identity.id) {
                                        onFallbackIdentityChange(identity.id)
                                    }
                                },
                            )
                        }
                    }
                }
            }
            Text(
                strings.detail.fallbackHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()

            if (binding.branches.isEmpty()) {
                Text(
                    strings.detail.noRulesHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onAddRule) { Text(strings.detail.addRuleForCurrent) }
            } else {
                RulesHeader()
                HorizontalDivider()
                binding.branches.forEach { rule ->
                    RuleRow(
                        rule = rule,
                        identities = identities,
                        currentBranch = currentBranch,
                        onEdit = { onEditRule(rule) },
                        onDelete = { onDeleteRule(rule) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun RulesHeader() {
    val strings = LocalStrings.current
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(strings.detail.columnBranch, Modifier.weight(1.2f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(strings.detail.columnIdentity, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(strings.detail.columnState, Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val strings = LocalStrings.current
    val identity = identities.find { it.id == rule.identityId }
    val state =
        when {
            rule.identityId == null -> strings.detail.stateNoIdentity
            identity == null -> strings.detail.stateIdentityMissing
            !identity.enable -> strings.detail.stateIdentityDisabled
            rule.branchName == currentBranch -> strings.detail.stateCurrent
            else -> strings.detail.stateEffective
        }
    val stateColor =
        when {
            rule.identityId == null || identity == null || !identity.enable -> MaterialTheme.colorScheme.error
            rule.branchName == currentBranch -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1.2f), verticalAlignment = Alignment.CenterVertically) {
            if (rule.branchName == currentBranch) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary,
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
            overflow = TextOverflow.Ellipsis,
        )
        Text(state, Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall, color = stateColor)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = strings.common.edit,
                    modifier = Modifier.size(14.dp),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = strings.common.delete,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun RemoteRulesSection(
    binding: ProjectBinding,
    identities: List<Identity>,
    nativeMode: Boolean,
    onAdd: () -> Unit,
    onEdit: (RemoteUrlRule) -> Unit,
    onDelete: (RemoteUrlRule) -> Unit,
) {
    val strings = LocalStrings.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.detail.remoteRules,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onAdd, enabled = nativeMode) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.detail.addRule)
                }
            }

            Text(
                if (nativeMode) strings.detail.remoteRulesHint else strings.detail.remoteRulesNativeOnly,
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (nativeMode) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
            )

            if (binding.remoteRules.isEmpty()) {
                Text(
                    strings.detail.noRemoteRulesHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                HorizontalDivider()
                binding.remoteRules.forEach { rule ->
                    val identity = identities.find { it.id == rule.identityId }
                    val state =
                        when {
                            rule.identityId == null -> strings.detail.stateNoIdentity
                            identity == null -> strings.detail.stateIdentityMissing
                            !identity.enable -> strings.detail.stateIdentityDisabled
                            else -> strings.detail.stateEffective
                        }
                    val stateColor =
                        when {
                            rule.identityId == null || identity == null || !identity.enable ->
                                MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                rule.urlPattern,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                identity?.name ?: "—",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            state,
                            style = MaterialTheme.typography.labelSmall,
                            color = stateColor,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { onEdit(rule) },
                                enabled = nativeMode,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = strings.common.edit,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            IconButton(
                                onClick = { onDelete(rule) },
                                enabled = nativeMode,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = strings.common.delete,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun GuardSection(
    binding: ProjectBinding,
    onGuardModeChange: (GuardMode) -> Unit,
) {
    val strings = LocalStrings.current
    val enabled = binding.hasIdentityConfig()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                strings.detail.guardTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GuardMode.entries.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(enabled = enabled) { onGuardModeChange(mode) },
                    ) {
                        RadioButton(
                            selected = binding.guardMode == mode,
                            onClick = { onGuardModeChange(mode) },
                            enabled = enabled,
                        )
                        Text(strings.guardModeLabel(mode), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Text(
                strings.detail.guardDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!enabled) {
                Text(
                    strings.detail.guardNeedsRules,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun IdentitySourceRow(status: RepoStatus) {
    val strings = LocalStrings.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            strings.detail.source,
            modifier = Modifier.width(110.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IdentityScopeBadge(status)
        val origin =
            status.identityLayers.lastOrNull { it.email != null }?.origin
                ?: status.identityLayers.lastOrNull { it.name != null }?.origin
        if (!origin.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                origin,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun IdentityScopeBadge(status: RepoStatus) {
    val strings = LocalStrings.current
    val scope = status.effectiveScope
    val isRepoSpecific = scope == ConfigScope.LOCAL || scope == ConfigScope.WORKTREE

    val container =
        when {
            status.mixedIdentityScopes -> MaterialTheme.colorScheme.tertiaryContainer
            isRepoSpecific -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        }
    val content =
        when {
            status.mixedIdentityScopes -> MaterialTheme.colorScheme.onTertiaryContainer
            isRepoSpecific -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    Surface(color = container, contentColor = content, shape = RoundedCornerShape(6.dp)) {
        Text(
            strings.scopeBadge(scope, status.managedByJuggler, status.mixedIdentityScopes),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun IdentityLayers(status: RepoStatus) {
    val strings = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        status.identityLayers.forEach { layer ->
            val nameEffective = layer.scope == status.effectiveNameScope
            val emailEffective = layer.scope == status.effectiveEmailScope

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Text(
                    strings.scopeLabel(layer.scope),
                    modifier = Modifier.width(110.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(Modifier.weight(1f)) {
                    Text(layer.name ?: "—", style = MaterialTheme.typography.bodySmall)
                    Text(
                        layer.email ?: "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val tag =
                    when {
                        nameEffective && emailEffective -> strings.detail.effective
                        emailEffective -> strings.detail.emailEffective
                        nameEffective -> strings.detail.nameEffective
                        else -> null
                    }
                if (tag != null) {
                    Text(
                        tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
