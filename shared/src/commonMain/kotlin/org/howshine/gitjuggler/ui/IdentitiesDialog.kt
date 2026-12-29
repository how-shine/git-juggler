package org.howshine.gitjuggler.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.model.Identity
import org.howshine.gitjuggler.model.ProjectBinding

private data class IdentityUsageEntry(
    val projectName: String,
    val repoPath: String,
    val branches: List<String>,
    val isFallback: Boolean,
)

private data class IdentityUsage(
    val entries: List<IdentityUsageEntry>,
) {
    val branchRules: Int get() = entries.sumOf { it.branches.size }
    val fallbacks: Int get() = entries.count { it.isFallback }
    val total: Int get() = branchRules + fallbacks
}

private fun identityUsage(
    identityId: String,
    bindings: List<ProjectBinding>,
): IdentityUsage {
    val ambiguousNames =
        bindings
            .groupingBy { it.baseName() }
            .eachCount()
            .filterValues { it > 1 }
            .keys
    return IdentityUsage(
        entries =
            bindings.mapNotNull { binding ->
                val branches =
                    binding.branches
                        .filter { it.identityId == identityId }
                        .map { it.branchName }
                val isFallback = binding.fallbackIdentityId == identityId
                if (branches.isEmpty() && !isFallback) {
                    null
                } else {
                    IdentityUsageEntry(
                        projectName = binding.sidebarTitle(binding.baseName() in ambiguousNames),
                        repoPath = binding.repoPath,
                        branches = branches,
                        isFallback = isFallback,
                    )
                }
            },
    )
}

@Composable
internal fun IdentitiesDialog(
    identities: List<Identity>,
    bindings: List<ProjectBinding>,
    /** 返回 null 表示成功；返回字符串表示失败原因。 */
    onUpdate: suspend (List<Identity>) -> String?,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Identity?>(null) }
    var deleting by remember { mutableStateOf<Identity?>(null) }
    var pendingDisable by remember { mutableStateOf<Identity?>(null) }
    var viewingUsage by remember { mutableStateOf<Identity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun apply(
        updated: List<Identity>,
        successText: String,
    ) {
        scope.launch {
            saving = true
            success = null
            error = onUpdate(updated)
            if (error == null) success = successText
            saving = false
        }
    }

    val showForm = adding || editing != null

    if (showForm) {
        IdentityForm(
            identity = editing,
            onDismiss = {
                adding = false
                editing = null
            },
            onSave = { identity ->
                val updated =
                    if (editing == null) {
                        identities + identity
                    } else {
                        identities.map { if (it.id == identity.id) identity else it }
                    }
                val failure = onUpdate(updated)
                if (failure == null) {
                    error = null
                    success = strings.identityDialog.saved
                }
                failure
            },
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(strings.identityDialog.title) },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    error?.let { NoticeText(Notice(it, NoticeLevel.ERROR)) }
                    success?.let { NoticeText(Notice(it, NoticeLevel.SUCCESS)) }
                    if (identities.isEmpty()) {
                        Text(
                            strings.identityDialog.emptyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        identities.forEach { identity ->
                            val usage = identityUsage(identity.id, bindings)
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            identity.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        if (!identity.enable) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                strings.identityDialog.disabled,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                    Text(
                                        "${identity.userName} <${identity.userEmail}>",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            strings.identityUsage(usage.branchRules, usage.fallbacks),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (usage.total > 0) {
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                strings.identityDialog.viewDetails,
                                                modifier =
                                                    Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .clickable {
                                                            error = null
                                                            success = null
                                                            viewingUsage = identity
                                                        }.padding(horizontal = 4.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                                Switch(
                                    checked = identity.enable,
                                    enabled = !saving,
                                    onCheckedChange = { enabled ->
                                        if (!enabled && usage.total > 0) {
                                            pendingDisable = identity
                                        } else {
                                            apply(
                                                identities.map {
                                                    if (it.id == identity.id) it.copy(enable = enabled) else it
                                                },
                                                strings.identityDialog.saved,
                                            )
                                        }
                                    },
                                )
                                IconButton(
                                    onClick = {
                                        error = null
                                        success = null
                                        editing = identity
                                    },
                                    enabled = !saving,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = strings.common.edit,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { deleting = identity },
                                    enabled = !saving,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = strings.common.delete,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        error = null
                        success = null
                        adding = true
                    },
                    enabled = !saving,
                ) {
                    Text(strings.identityDialog.add)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(strings.common.close) }
            },
        )
    }

    viewingUsage?.let { target ->
        val usage = identityUsage(target.id, bindings)
        AlertDialog(
            onDismissRequest = { viewingUsage = null },
            title = { Text(strings.identityUsageTitle(target.name)) },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        strings.identityUsage(usage.branchRules, usage.fallbacks),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IdentityUsageList(usage)
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingUsage = null }) {
                    Text(strings.common.close)
                }
            },
        )
    }

    deleting?.let { target ->
        val usage = identityUsage(target.id, bindings)
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(strings.identityDialog.deleteTitle) },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(strings.identityDeleteConfirm(target.name, usage.branchRules, usage.fallbacks))
                    if (usage.total > 0) {
                        HorizontalDivider()
                        IdentityUsageList(usage)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        apply(identities.filterNot { it.id == target.id }, strings.identityDialog.deleted)
                        deleting = null
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                        ),
                ) {
                    Text(strings.common.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(strings.common.cancel) }
            },
        )
    }

    pendingDisable?.let { target ->
        val usage = identityUsage(target.id, bindings)
        AlertDialog(
            onDismissRequest = { pendingDisable = null },
            title = { Text(strings.identityDialog.disableTitle) },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(strings.identityDisableConfirm(target.name, usage.branchRules, usage.fallbacks))
                    if (usage.total > 0) {
                        HorizontalDivider()
                        IdentityUsageList(usage)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        apply(
                            identities.map {
                                if (it.id == target.id) it.copy(enable = false) else it
                            },
                            strings.identityDialog.saved,
                        )
                        pendingDisable = null
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                        ),
                ) {
                    Text(strings.common.disable)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDisable = null }) { Text(strings.common.cancel) }
            },
        )
    }
}

@Composable
private fun IdentityUsageList(usage: IdentityUsage) {
    val strings = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        usage.entries.forEach { entry ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    entry.projectName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    entry.repoPath,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                entry.branches.forEach { branch ->
                    Text(
                        "· ${strings.identityBranchUsage(branch)}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (entry.isFallback) {
                    Text(
                        "· ${strings.detail.fallbackIdentity}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
