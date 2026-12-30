package org.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.model.BranchRule
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.Identity
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.PushCredential
import org.howshine.gitjuggler.model.RepoStatus

@Composable
internal fun ProjectDetail(
    binding: ProjectBinding,
    status: RepoStatus?,
    identities: List<Identity>,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRepair: () -> Unit,
    onDiagnostics: () -> Unit,
    onPreviewPush: () -> Unit,
    onAddRule: () -> Unit,
    onEditRule: (BranchRule) -> Unit,
    onDeleteRule: (BranchRule) -> Unit,
    onFallbackIdentityChange: (String?) -> Unit,
    onGuardModeChange: (GuardMode) -> Unit,
    onPushCredentialChange: (PushCredential?) -> Unit,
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
            val expectedSource =
                when {
                    status.expectedIdentity == null -> {
                        null
                    }

                    status.currentBranch?.let { branch ->
                        binding.branches.any { it.branchName == branch }
                    } == true -> {
                        ExpectedIdentitySource.BRANCH_RULE
                    }

                    else -> {
                        ExpectedIdentitySource.FALLBACK
                    }
                }
            StatusCard(
                status = status,
                expectedSource = expectedSource,
                onRepair = onRepair,
                onDiagnostics = onDiagnostics,
                onPreviewPush = onPreviewPush,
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
            GuardSection(binding = binding, onGuardModeChange = onGuardModeChange)
            PushAuthSection(
                binding = binding,
                suggestedHost = status.remoteHost,
                suggestedScheme =
                    status.remoteProtocol?.takeIf { it == "http" || it == "https" } ?: "https",
                commitUserName = status.actualName ?: status.expectedIdentity?.userName,
                onPushCredentialChange = onPushCredentialChange,
            )
        }
    }
}

@Composable
private fun DetailHeader(
    binding: ProjectBinding,
    status: RepoStatus?,
    refreshing: Boolean,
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
                        leadingIcon = {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        onClick = {
                            menuExpanded = false
                            onEditPath()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(strings.detail.openFolder) },
                        leadingIcon = {
                            Icon(FolderOpenIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenFolder()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(strings.detail.uninstallHooks) },
                        leadingIcon = {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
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
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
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
                status?.currentBranch ?: if (status != null) strings.detail.detachedHead else "—",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
