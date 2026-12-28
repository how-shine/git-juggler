package org.howshine.gitjuggler.ui

import org.howshine.gitjuggler.AppInfo
import org.howshine.gitjuggler.getPlatform
import org.howshine.gitjuggler.i18n.Strings
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.RepoStatus
import org.howshine.gitjuggler.util.AppLog
import org.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import org.howshine.gitjuggler.util.HookScripts

/** 组装一段可直接粘贴到 issue / 聊天里的诊断文本。 */
internal fun buildDiagnosticsText(
    binding: ProjectBinding,
    status: RepoStatus,
    strings: Strings,
): String =
    buildString {
        val d = strings.diagnostics
        appendLine("${d.project}: ${binding.repoPath}")
        appendLine("${d.appVersion}: ${AppInfo.VERSION}")
        appendLine("${d.environment}: ${getPlatform().name}")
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
        appendLine("${d.actualIdentity}: ${formatDiagnosticsIdentity(status.actualName, status.actualEmail, strings)}")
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
                    "  ${strings.scopeLabel(layer.scope)}  " +
                        formatDiagnosticsIdentity(layer.name, layer.email, strings) +
                        if (tags.isNotEmpty()) " [${tags.joinToString("+")}]" else "",
                )
            }
        }
        appendLine("${d.postCheckout}: ${if (status.postCheckoutInstalled) d.installed else d.notInstalled}")
        appendLine("${d.prePush}: ${if (status.prePushInstalled) d.installed else d.notInstalled} (${status.guardMode.name})")
        appendLine("${d.hookVersion}: ${status.hookVersion ?: d.none} (${HookScripts.VERSION})")
        appendLine("${d.hooksDir}: ${status.hooksDir ?: strings.common.notSet}")
        appendLine("${d.gitVersion}: ${status.gitVersion ?: strings.common.notSet}")
        appendLine("${d.ruleStatus}: ${if (status.ruleBroken) d.broken else d.normal}")
        appendLine("${d.health}: ${status.health.name}")
        appendLine("${d.configFile}: ${DotGitJugglerDirectoryUtils.getSettingsPath()}")
        appendLine("${d.log}: ${AppLog.path()}")
    }

private fun formatDiagnosticsIdentity(
    name: String?,
    email: String?,
    strings: Strings,
): String {
    val parts =
        listOfNotNull(
            name?.takeIf { it.isNotBlank() },
            email?.takeIf { it.isNotBlank() }?.let { "<$it>" },
        )
    return parts.joinToString(" ").ifBlank { strings.common.notSet }
}
