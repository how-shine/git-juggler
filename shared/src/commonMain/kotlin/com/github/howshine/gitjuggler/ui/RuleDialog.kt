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
    var branch by remember { mutableStateOf(existingRule?.branchName ?: "") }
    var identityId by remember { mutableStateOf(existingRule?.identityId) }
    var branches by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(existingRule == null) }
    var branchMenu by remember { mutableStateOf(false) }
    var identityMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(repoPath, existingRule) {
        if (existingRule == null) {
            val (allBranches, _) = withContext(Dispatchers.IO) {
                GitRepositoryUtils.getBranches(repoPath)
            }
            branches = allBranches.filterNot { usedBranches.contains(it) }
            loading = false
        }
    }

    val selectableIdentities = identities.filter { it.enable || it.id == identityId }
    val selectedIdentity = identities.find { it.id == identityId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existingRule == null) "添加分支规则" else "编辑规则：${existingRule.branchName}")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (existingRule == null) {
                    OutlinedTextField(
                        value = branch,
                        onValueChange = {
                            branch = it
                            error = null
                        },
                        label = { Text("分支或通配符") },
                        placeholder = { Text("master、feature/*、release-?") },
                        supportingText = { Text("支持 * 和 ?；精确分支名优先匹配。") },
                        isError = error != null,
                        singleLine = true,
                        trailingIcon = {
                            Box {
                                IconButton(
                                    onClick = { branchMenu = true },
                                    enabled = branches.isNotEmpty()
                                ) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "选择本地分支")
                                }
                                DropdownMenu(
                                    expanded = branchMenu,
                                    onDismissRequest = { branchMenu = false }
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
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(
                            error!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (!loading && branches.isEmpty()) {
                        Text(
                            "没有可配置的本地分支；也可以直接输入通配符。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = existingRule.branchName,
                        onValueChange = {},
                        label = { Text("分支") },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth()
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
                } else if (identityId == null) {
                    Text(
                        "必须选择一个身份；规则不会保存为空。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            val selected = identityId
            Button(
                onClick = {
                    val name = branch.ifBlank { existingRule?.branchName.orEmpty() }.trim()
                    when {
                        name.isEmpty() -> error = "分支不能为空"
                        name.any { it.isWhitespace() } -> error = "分支名不能包含空格"
                        existingRule == null && usedBranches.any { it == name } -> error = "该分支已有规则"
                        selected == null -> error = "请选择一个身份"
                        else -> onSave(name, selected)
                    }
                },
                enabled = (existingRule != null || branch.isNotBlank()) && selected != null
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
