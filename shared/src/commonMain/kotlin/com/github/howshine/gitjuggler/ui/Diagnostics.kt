package com.github.howshine.gitjuggler.ui

import com.github.howshine.gitjuggler.AppInfo
import com.github.howshine.gitjuggler.getPlatform
import com.github.howshine.gitjuggler.i18n.Strings
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RepoStatus
import com.github.howshine.gitjuggler.util.AppLog
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.HookScripts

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
        appendLine("${d.health}: ${status.health.name}")
        appendLine("${d.configFile}: ${DotGitJugglerDirectoryUtils.getSettingsPath()}")
        appendLine("${d.log}: ${AppLog.path()}")
    }
