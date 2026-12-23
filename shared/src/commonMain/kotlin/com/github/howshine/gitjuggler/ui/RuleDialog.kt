package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.util.GitRepositoryUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun RuleDialog(
    repoPath: String,
    existingRule: BranchRule?,
    usedBranches: List<String>,
    identities: List<Identity>,
    onCreateIdentity: suspend (Identity) -> String?,
    onDismiss: () -> Unit,
    onSave: (branchName: String, identityId: String) -> Unit,
    onDelete: (() -> Unit)?,
    initialBranch: String? = null,
) {
    val strings = LocalStrings.current
    var branch by remember(existingRule, initialBranch) {
        mutableStateOf(existingRule?.branchName ?: initialBranch.orEmpty())
    }
    val existingIdentityId = existingRule?.identityId?.takeIf { id -> identities.any { it.id == id } }
    var identityId by remember(existingRule, existingIdentityId) { mutableStateOf(existingIdentityId) }
    var createdIdentities by remember { mutableStateOf<List<Identity>>(emptyList()) }
    var creatingIdentity by remember { mutableStateOf(false) }
    var branches by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var branchMenu by remember { mutableStateOf(false) }
    var identityMenu by remember { mutableStateOf(false) }
    var error by remember(existingRule) { mutableStateOf<String?>(null) }

    LaunchedEffect(repoPath, existingRule) {
        val (allBranches, _) =
            withContext(Dispatchers.IO) {
                GitRepositoryUtils.getBranches(repoPath)
            }
        branches =
            allBranches.filter { candidate ->
                candidate == existingRule?.branchName || !usedBranches.contains(candidate)
            }
        loading = false
    }

    val availableIdentities = (identities + createdIdentities).distinctBy { it.id }
    val selectableIdentities = availableIdentities.filter { it.enable || it.id == identityId }
    val selectedIdentity = availableIdentities.find { it.id == identityId }

    if (creatingIdentity) {
        IdentityForm(
            identity = null,
            onDismiss = { creatingIdentity = false },
            onSave = { identity ->
                val failure = onCreateIdentity(identity)
                if (failure == null) {
                    createdIdentities = createdIdentities + identity
                    if (identity.enable) identityId = identity.id
                    error = null
                }
                failure
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existingRule == null) strings.ruleDialog.addTitle else strings.ruleDialog.editTitle,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DropdownField(
                    label = strings.ruleDialog.branch,
                    value =
                        branch.ifBlank {
                            if (loading) strings.ruleDialog.loading else strings.ruleDialog.selectBranch
                        },
                    enabled = !loading && branches.isNotEmpty(),
                    expanded = branchMenu,
                    onExpandedChange = { branchMenu = it },
                ) {
                    branches.forEach { candidate ->
                        DropdownMenuItem(
                            text = { Text(candidate) },
                            onClick = {
                                branch = candidate
                                branchMenu = false
                                error = null
                            },
                        )
                    }
                }

                if (!loading && branches.isEmpty()) {
                    Text(
                        strings.ruleDialog.noBranches,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (existingRule != null) {
                    Text(
                        strings.ruleDialog.editHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DropdownField(
                    label = strings.ruleDialog.identity,
                    value = selectedIdentity?.name ?: strings.ruleDialog.selectIdentity,
                    enabled = selectableIdentities.isNotEmpty(),
                    expanded = identityMenu,
                    onExpandedChange = { identityMenu = it },
                ) {
                    selectableIdentities.forEach { identity ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "${identity.name} (${identity.userEmail})" +
                                        if (identity.enable) "" else " (${strings.common.disabled})",
                                )
                            },
                            onClick = {
                                identityId = identity.id
                                identityMenu = false
                                error = null
                            },
                        )
                    }
                }

                if (selectableIdentities.isEmpty()) {
                    Text(
                        strings.ruleDialog.noIdentities,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { creatingIdentity = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.ruleDialog.createIdentity)
                    }
                }

                error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            val selected = identityId
            Button(
                onClick = {
                    val name = branch.trim()
                    when {
                        name.isEmpty() -> error = strings.ruleDialog.errorSelectBranch
                        selected == null -> error = strings.ruleDialog.errorSelectIdentity
                        existingRule == null && usedBranches.contains(name) -> error = strings.ruleDialog.errorDuplicate
                        else -> onSave(name, selected)
                    }
                },
                enabled = branch.isNotBlank() && selected != null,
            ) {
                Text(strings.common.save)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors =
                            ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                    ) {
                        Text(strings.ruleDialog.deleteRule)
                    }
                }
                TextButton(onClick = onDismiss) { Text(strings.common.cancel) }
            }
        },
    )
}

@Composable
private fun DropdownField(
    label: String,
    value: String,
    enabled: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box {
            OutlinedButton(
                onClick = { onExpandedChange(true) },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    value,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
                content()
            }
        }
    }
}
