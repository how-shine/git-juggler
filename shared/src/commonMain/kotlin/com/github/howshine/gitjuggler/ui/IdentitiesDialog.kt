package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding
import kotlinx.coroutines.launch

private data class IdentityUsage(
    val branchRules: Int,
    val fallbacks: Int,
) {
    val total: Int get() = branchRules + fallbacks
}

private fun identityUsage(
    identityId: String,
    bindings: List<ProjectBinding>,
): IdentityUsage =
    IdentityUsage(
        branchRules = bindings.sumOf { binding -> binding.branches.count { it.identityId == identityId } },
        fallbacks = bindings.count { it.fallbackIdentityId == identityId },
    )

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
                                    Text(
                                        strings.identityUsage(usage.branchRules, usage.fallbacks),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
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

    deleting?.let { target ->
        val usage = identityUsage(target.id, bindings)
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(strings.identityDialog.deleteTitle) },
            text = { Text(strings.identityDeleteConfirm(target.name, usage.branchRules, usage.fallbacks)) },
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
            text = { Text(strings.identityDisableConfirm(target.name, usage.branchRules, usage.fallbacks)) },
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
