package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RepoStatus
import com.github.howshine.gitjuggler.util.AppLog
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.HookScripts

@Composable
internal fun DiagnosticsDialog(
    binding: ProjectBinding,
    status: RepoStatus?,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val d = strings.diagnostics
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val text =
        buildString {
            appendLine("${d.project}: ${binding.repoPath}")
            if (status == null) {
                appendLine(d.statusLoading)
                return@buildString
            }
            appendLine("${d.validPath}: ${status.valid}")
            appendLine("${d.currentBranch}: ${status.currentBranch ?: d.detachedHead}")
            appendLine("${d.remote}: ${status.remoteHost ?: d.none}")
            appendLine("${d.remoteUrls}: ${status.remoteUrls.joinToString(", ").ifBlank { d.none }}")
            appendLine(
                "${d.expectedIdentity}: " + (
                    status.expectedIdentity?.let { "${it.name} / ${it.userName} <${it.userEmail}>" }
                        ?: d.noRule
                ),
            )
            appendLine("${d.actualIdentity}: ${status.actualName ?: "?"} <${status.actualEmail ?: "?"}>")
            appendLine("${d.nameMatches}: ${status.nameMatches} (${d.nameMatchesHint})")
            appendLine("${d.managed}: ${if (status.managedByJuggler) strings.common.yes else strings.common.no}")
            appendLine("${d.identityLayers}:")
            if (status.identityLayers.isEmpty()) {
                appendLine("  ${d.emptyLayers}")
            } else {
                status.identityLayers.forEach { layer ->
                    val tags =
                        buildList {
                            if (layer.scope == status.effectiveNameScope) add(d.effectiveName)
                            if (layer.scope == status.effectiveEmailScope) add(d.effectiveEmail)
                        }
                    appendLine(
                        "  ${strings.scopeLabel(layer.scope)}  ${layer.name ?: "—"} <${layer.email ?: "—"}>" +
                            if (tags.isNotEmpty()) " [${tags.joinToString("+")}]" else "",
                    )
                }
            }
            appendLine("${d.postCheckout}: ${if (status.postCheckoutInstalled) d.installed else d.notInstalled}")
            appendLine("${d.prePush}: ${if (status.prePushInstalled) d.installed else d.notInstalled} (${status.guardMode.name})")
            appendLine("${d.hookVersion}: ${status.hookVersion ?: d.none} (${HookScripts.VERSION})")
            appendLine("${d.hooksDir}: ${status.hooksDir ?: "?"}")
            appendLine("${d.gitVersion}: ${status.gitVersion ?: "?"}")
            appendLine("${d.ruleStatus}: ${if (status.ruleBroken) d.broken else d.normal}")
            appendLine("${d.identityMode}: ${strings.identityModeLabel(status.identityMode)}")
            appendLine("${d.includeIf}: ${if (status.includeIfInstalled) d.installed else d.notInstalled}")
            appendLine("${d.health}: ${status.health.name}")
            appendLine("${d.configFile}: ${DotGitJugglerDirectoryUtils.getSettingsPath()}")
            appendLine("${d.log}: ${AppLog.path()}")
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(d.title) },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
        },
        confirmButton = {
            Row {
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(text))
                        copied = true
                    },
                ) {
                    Text(if (copied) strings.common.copied else strings.common.copy)
                }
                TextButton(onClick = onDismiss) { Text(strings.common.close) }
            }
        },
    )
}
