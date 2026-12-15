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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.IdentityMode
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.util.GitRepositoryUtils
import com.github.howshine.gitjuggler.util.PushGuard
import com.github.howshine.gitjuggler.util.PushGuardViolationKind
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
    remoteUrls: List<String>,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val p = strings.pushPreview
    var target by remember { mutableStateOf(currentBranch.orEmpty()) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var preview by remember { mutableStateOf<PushPreview?>(null) }
    var loading by remember { mutableStateOf(true) }
    var menuExpanded by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }
    var copiedCommand by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(copiedCommand) {
        if (copiedCommand != null) {
            delay(1500)
            copiedCommand = null
        }
    }

    LaunchedEffect(repoPath) {
        val (branches, _) = withContext(Dispatchers.IO) { GitRepositoryUtils.getBranches(repoPath) }
        suggestions =
            (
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

    val expected =
        RuleResolver.resolve(
            binding,
            identities,
            target.trim(),
            if (binding.identityMode == IdentityMode.INCLUDE_IF) {
                remoteUrls
            } else {
                emptyList()
            },
        )
    val evaluation = preview?.let { PushGuard.evaluate(it.commits, expected, identities) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(p.title) },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text(p.targetBranch) },
                    placeholder = { Text("master") },
                    singleLine = true,
                    trailingIcon = {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                enabled = suggestions.isNotEmpty(),
                            ) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = p.selectBranch)
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                            ) {
                                suggestions.forEach { candidate ->
                                    DropdownMenuItem(
                                        text = { Text(candidate) },
                                        onClick = {
                                            target = candidate
                                            menuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    p.hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                when {
                    loading ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(p.loading, style = MaterialTheme.typography.bodySmall)
                        }

                    preview?.error != null ->
                        Text(
                            strings.repoError(preview!!.error!!),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )

                    preview != null && evaluation != null -> {
                        HorizontalDivider()
                        Text(p.expectedIdentity, style = MaterialTheme.typography.labelMedium)
                        Text(
                            expected?.let { "${it.name} · ${it.userName} <${it.userEmail}>" }
                                ?: p.noRule,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        val baseRef = preview!!.baseRef
                        if (baseRef != null) {
                            Text(
                                "${p.baseRef}: $baseRef",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                p.scopeNewBranch,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            strings.checkedCommits(evaluation.checkedCount),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            p.fetchHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        when {
                            !evaluation.hasRule ->
                                Text(
                                    p.noRuleNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                            evaluation.violations.isEmpty() ->
                                Text(
                                    p.noViolations,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )

                            else -> {
                                Text(
                                    strings.violationCount(evaluation.violations.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                evaluation.violations.take(10).forEach { violation ->
                                    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                        Text(
                                            "${violation.commit.hash.take(7)}  " +
                                                violation.kinds.joinToString(" + ") { kind ->
                                                    when (kind) {
                                                        PushGuardViolationKind.AUTHOR -> p.author
                                                        PushGuardViolationKind.COMMITTER -> p.committer
                                                    }
                                                },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                        )
                                        Text(
                                            "${p.author} ${violation.commit.authorName} <${violation.commit.authorEmail}>",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            "${p.committer} ${violation.commit.committerName} <${violation.commit.committerEmail}>",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                val remaining = evaluation.violations.size - 10
                                if (remaining > 0) {
                                    Text(
                                        strings.remainingViolations(remaining),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                HorizontalDivider()
                                Text(p.fixTitle, style = MaterialTheme.typography.labelMedium)
                                CommandRow(
                                    command = "git commit --amend --reset-author",
                                    copied = copiedCommand == "git commit --amend --reset-author",
                                    copyLabel = strings.common.copy,
                                    copiedLabel = strings.common.copied,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString("git commit --amend --reset-author"))
                                        copiedCommand = "git commit --amend --reset-author"
                                    },
                                )
                                CommandRow(
                                    command = "git rebase -i --exec 'git commit --amend --reset-author --no-edit'",
                                    copied = copiedCommand == "git rebase -i --exec 'git commit --amend --reset-author --no-edit'",
                                    copyLabel = strings.common.copy,
                                    copiedLabel = strings.common.copied,
                                    onCopy = {
                                        clipboard.setText(
                                            AnnotatedString("git rebase -i --exec 'git commit --amend --reset-author --no-edit'"),
                                        )
                                        copiedCommand = "git rebase -i --exec 'git commit --amend --reset-author --no-edit'"
                                    },
                                )
                                Text(
                                    p.bypassHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                CommandRow(
                                    command = "git push --no-verify",
                                    copied = copiedCommand == "git push --no-verify",
                                    copyLabel = strings.common.copy,
                                    copiedLabel = strings.common.copied,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString("git push --no-verify"))
                                        copiedCommand = "git push --no-verify"
                                    },
                                )
                            }
                        }

                        if (evaluation.nameWarnings.isNotEmpty()) {
                            Text(
                                strings.nameWarningCount(evaluation.nameWarnings.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.common.close) }
        },
        dismissButton = {
            TextButton(onClick = { reloadKey++ }) { Text(p.recheck) }
        },
    )
}

@Composable
private fun CommandRow(
    command: String,
    copied: Boolean,
    copyLabel: String,
    copiedLabel: String,
    onCopy: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            command,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
        )
        TextButton(
            onClick = onCopy,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        ) {
            Text(
                if (copied) copiedLabel else copyLabel,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
