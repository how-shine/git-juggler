package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onDismiss: () -> Unit,
    onSave: (branchName: String, identityId: String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var branch by remember(existingRule) { mutableStateOf(existingRule?.branchName ?: "") }
    var identityId by remember(existingRule) { mutableStateOf(existingRule?.identityId) }
    var branches by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var branchMenu by remember { mutableStateOf(false) }
    var identityMenu by remember { mutableStateOf(false) }
    var error by remember(existingRule) { mutableStateOf<String?>(null) }

    LaunchedEffect(repoPath, existingRule) {
        val (allBranches, _) = withContext(Dispatchers.IO) {
            GitRepositoryUtils.getBranches(repoPath)
        }
        branches = allBranches.filter { candidate ->
            candidate == existingRule?.branchName || !usedBranches.contains(candidate)
        }
        loading = false
    }

    val selectableIdentities = identities.filter { it.enable || it.id == identityId }
    val selectedIdentity = identities.find { it.id == identityId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingRule == null) "添加分支规则" else "编辑规则") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DropdownField(
                    label = "分支",
                    value = branch.ifBlank { if (loading) "加载中…" else "选择分支" },
                    enabled = !loading && branches.isNotEmpty(),
                    expanded = branchMenu,
                    onExpandedChange = { branchMenu = it }
                ) {
                    branches.forEach { candidate ->
                        DropdownMenuItem(
                            text = { Text(candidate) },
                            onClick = {
                                branch = candidate
                                branchMenu = false
                                error = null
                            }
                        )
                    }
                }

                if (!loading && branches.isEmpty()) {
                    Text(
                        "没有可配置的本地分支。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (existingRule != null) {
                    Text(
                        "修改分支后，旧分支的规则会在保存时一并更新。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownField(
                    label = "身份",
                    value = selectedIdentity?.name ?: "选择身份",
                    enabled = selectableIdentities.isNotEmpty(),
                    expanded = identityMenu,
                    onExpandedChange = { identityMenu = it }
                ) {
                    selectableIdentities.forEach { identity ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "${identity.name} (${identity.userEmail})" +
                                        if (identity.enable) "" else "（已禁用）"
                                )
                            },
                            onClick = {
                                identityId = identity.id
                                identityMenu = false
                                error = null
                            }
                        )
                    }
                }

                if (selectableIdentities.isEmpty()) {
                    Text(
                        "还没有可用身份，请先在「身份」里创建。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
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
                        name.isEmpty() -> error = "请选择分支"
                        selected == null -> error = "请选择一个身份"
                        existingRule == null && usedBranches.contains(name) -> error = "该分支已有规则"
                        else -> onSave(name, selected)
                    }
                },
                enabled = branch.isNotBlank() && selected != null
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("删除规则")
                    }
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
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
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box {
            OutlinedButton(
                onClick = { onExpandedChange(true) },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    value,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
                content()
            }
        }
    }
}
