package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.util.GitRepositoryUtils
import com.github.howshine.gitjuggler.util.PushGuard
import com.github.howshine.gitjuggler.util.PushPreview
import com.github.howshine.gitjuggler.util.RuleResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * 推送守卫预检：不实际 push，按目标分支列出会被拦下的提交。
 *
 * 判定逻辑复用 [PushGuard]，与 `pre-push` 钩子保持一致。
 */
@Composable
internal fun PushPreviewDialog(
    repoPath: String,
    binding: ProjectBinding,
    identities: List<Identity>,
    currentBranch: String?,
    onDismiss: () -> Unit,
) {
    var target by remember { mutableStateOf(currentBranch.orEmpty()) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var preview by remember { mutableStateOf<PushPreview?>(null) }
    var loading by remember { mutableStateOf(true) }
    var menuExpanded by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(repoPath) {
        val (branches, _) = withContext(Dispatchers.IO) { GitRepositoryUtils.getBranches(repoPath) }
        suggestions = (
            listOfNotNull(currentBranch) +
                binding.branches.map { it.branchName } +
                branches
            ).distinct()
    }

    LaunchedEffect(target, reloadKey) {
        val name = target.trim()
        if (name.isEmpty()) {
            preview = null
            loading = false
            return@LaunchedEffect
        }
        // 输入目标分支时防抖，避免每敲一个字符就跑一次 git
        delay(350)
        loading = true
        preview = withContext(Dispatchers.IO) { GitRepositoryUtils.previewPush(repoPath, name) }
        loading = false
    }

    val expected = RuleResolver.resolve(binding, identities, target.trim())
    val evaluation = preview?.let { PushGuard.evaluate(it.commits, expected, identities) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("预检推送") },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("目标分支") },
                    placeholder = { Text("master") },
                    singleLine = true,
                    trailingIcon = {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                enabled = suggestions.isNotEmpty()
                            ) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "选择分支")
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                suggestions.forEach { candidate ->
                                    DropdownMenuItem(
                                        text = { Text(candidate) },
                                        onClick = {
                                            target = candidate
                                            menuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "默认检查当前分支的同名远端；也可以改成实际要推送的目标分支。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when {
                    loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("读取提交…", style = MaterialTheme.typography.bodySmall)
                    }

                    preview?.errorMessage != null -> Text(
                        preview!!.errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )

                    preview != null && evaluation != null -> {
                        HorizontalDivider()
                        Text("期望身份", style = MaterialTheme.typography.labelMedium)
                        Text(
                            expected?.let { "${it.name} · ${it.userName} <${it.userEmail}>" }
                                ?: "无规则（守卫会跳过）",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            if (preview!!.usedRemoteRef) {
                                "检查范围：目标分支远端引用之后的提交"
                            } else {
                                "检查范围：所有远端都没有的提交（按新分支处理）"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "待检查提交：${evaluation.checkedCount} 条",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "基于本地远端跟踪引用，结果可能过期；预检前建议先 git fetch。",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        when {
                            !evaluation.hasRule -> Text(
                                "目标分支没有可用规则，推送守卫不会检查这些提交。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            evaluation.violations.isEmpty() -> Text(
                                "没有发现身份不符的提交。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )

                            else -> {
                                Text(
                                    "发现 ${evaluation.violations.size} 条不符：",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                evaluation.violations.take(10).forEach { violation ->
                                    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                        Text(
                                            "${violation.commit.hash.take(7)}  ${violation.kinds.joinToString(" + ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            "作者 ${violation.commit.authorName} <${violation.commit.authorEmail}>",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "提交者 ${violation.commit.committerName} <${violation.commit.committerEmail}>",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                val remaining = evaluation.violations.size - 10
                                if (remaining > 0) {
                                    Text(
                                        "还有 $remaining 条未显示。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                HorizontalDivider()
                                Text("修复", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "git commit --amend --reset-author",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    "git rebase -i --exec 'git commit --amend --reset-author --no-edit'",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    "确认要推：git push --no-verify",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        if (evaluation.nameWarnings.isNotEmpty()) {
                            Text(
                                "有 ${evaluation.nameWarnings.size} 条提交姓名不一致（仅提醒，守卫以邮箱为准）。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
        dismissButton = {
            TextButton(onClick = { reloadKey++ }) { Text("重新检查") }
        }
    )
}
