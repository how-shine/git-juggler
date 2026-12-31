package org.howshine.gitjuggler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.model.ConfigScope
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.RepoHealth
import org.howshine.gitjuggler.model.RepoStatus
import org.howshine.gitjuggler.util.HookScripts
import org.howshine.gitjuggler.util.RepoError

internal enum class ExpectedIdentitySource {
    BRANCH_RULE,
    FALLBACK,
}

@Composable
internal fun StatusCard(
    status: RepoStatus,
    onRepair: () -> Unit,
    onDiagnostics: () -> Unit,
    onPreviewPush: () -> Unit,
    expectedSource: ExpectedIdentitySource? = null,
) {
    val strings = LocalStrings.current
    val health = status.health
    val statusColor = health.statusColor()
    val detachedHead = status.valid && status.currentBranch == null
    val expectedText =
        when {
            detachedHead -> {
                strings.detail.expectedDetachedHead
            }

            status.ruleBroken -> {
                strings.detail.expectedUnavailable
            }

            status.expectedIdentity != null -> {
                val identity = status.expectedIdentity
                "${identity.userName} <${identity.userEmail}>"
            }

            else -> {
                strings.detail.expectedNoRule
            }
        }
    val expectedMeta =
        when {
            status.expectedIdentity == null || status.ruleBroken -> {
                null
            }

            expectedSource == ExpectedIdentitySource.BRANCH_RULE -> {
                strings.expectedFromBranchRule(
                    status.currentBranch.orEmpty(),
                    status.expectedIdentity.name,
                )
            }

            expectedSource == ExpectedIdentitySource.FALLBACK -> {
                strings.expectedFromFallback(status.expectedIdentity.name)
            }

            else -> {
                null
            }
        }
    val actualText =
        listOfNotNull(
            status.actualName,
            status.actualEmail?.let { "<$it>" },
        ).joinToString(" ").ifBlank { strings.common.notSet }
    val matchBadge =
        when {
            status.expectedIdentity == null -> null
            !status.emailMatches -> strings.detail.emailMismatch to MaterialTheme.colorScheme.error
            status.nameMismatch -> strings.detail.nameMismatchBadge to RepoHealth.HOOK_MISSING.statusColor()
            else -> strings.detail.identityMatches to RepoHealth.OK.statusColor()
        }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    health.icon(),
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (detachedHead) strings.status.detachedHead else strings.healthTitle(health),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                )
            }

            if (health == RepoHealth.INVALID) {
                Text(
                    strings.repoError(status.error ?: RepoError.ReadFailed),
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                )
            } else {
                InfoLine(
                    strings.detail.expected,
                    expectedText,
                    secondaryText = expectedMeta,
                )
                InfoLine(
                    strings.detail.actual,
                    actualText,
                    trailingText = matchBadge?.first,
                    trailingColor = matchBadge?.second ?: Color.Unspecified,
                )
                if (status.nameMismatch) {
                    Text(
                        strings.detail.nameMismatchHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IdentitySourceRow(status)
                if (status.unmanagedLocalIdentity) {
                    Text(
                        strings.detail.unmanagedLocalWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = RepoHealth.HOOK_MISSING.statusColor(),
                    )
                }
                val remoteLocation =
                    status.remoteHost?.let { host ->
                        status.remoteProtocol
                            ?.takeIf { it == "http" || it == "https" }
                            ?.let { protocol -> "$protocol://$host" }
                            ?: host
                    }
                val remoteText =
                    when {
                        remoteLocation == null -> strings.detail.noRemote
                        status.remoteName != null -> "${status.remoteName} · $remoteLocation"
                        else -> remoteLocation
                    }
                InfoLine(strings.detail.remote, remoteText)
                if (!status.hasRules) {
                    InfoLine(strings.detail.hooks, strings.detail.hooksNotEnabled)
                } else {
                    val postCheckout = if (status.postCheckoutInstalled) "✓" else "✗"
                    val prePush =
                        when {
                            status.guardMode == GuardMode.OFF -> strings.detail.guardOff
                            status.prePushInstalled -> "✓"
                            else -> "✗"
                        }
                    InfoLine(strings.detail.hooks, "post-checkout $postCheckout · pre-push $prePush")
                }
                if (status.hookVersion != null && status.hookVersion != HookScripts.VERSION) {
                    Text(
                        strings.hookVersionMismatch(status.hookVersion, HookScripts.VERSION),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (status.ruleBroken) {
                    Text(
                        strings.detail.ruleBrokenHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (health == RepoHealth.DRIFT || health == RepoHealth.HOOK_MISSING) {
                    Button(onClick = onRepair) { Text(strings.common.repair) }
                }
                TextButton(onClick = onPreviewPush, enabled = health != RepoHealth.INVALID) {
                    Text(strings.detail.previewPush)
                }
                TextButton(onClick = onDiagnostics) { Text(strings.common.copyDiagnostics) }
            }
        }
    }
}

@Composable
private fun InfoLine(
    label: String,
    value: String,
    trailingText: String? = null,
    trailingColor: Color = Color.Unspecified,
    secondaryText: String? = null,
) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            label,
            modifier = Modifier.width(110.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    value,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (trailingText != null) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = trailingColor.copy(alpha = 0.14f),
                        contentColor = trailingColor,
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Text(
                            trailingText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
            if (secondaryText != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    secondaryText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun IdentitySourceRow(status: RepoStatus) {
    val strings = LocalStrings.current
    val origins =
        status.identityLayers
            .filter {
                (it.scope == status.effectiveNameScope && it.name != null) ||
                    (it.scope == status.effectiveEmailScope && it.email != null)
            }.mapNotNull { it.origin?.takeIf(String::isNotBlank) }
            .distinct()
    Row(verticalAlignment = Alignment.Top) {
        Text(
            strings.detail.source,
            modifier = Modifier.width(110.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            IdentityScopeBadge(status)
            if (origins.isNotEmpty()) {
                Text(
                    origins.joinToString("\n"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (status.managedByJuggler) {
                Text(
                    strings.detail.managedHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun IdentityScopeBadge(status: RepoStatus) {
    val strings = LocalStrings.current
    val scope = status.effectiveScope
    val isRepoSpecific = scope == ConfigScope.LOCAL || scope == ConfigScope.WORKTREE

    val container =
        when {
            status.mixedIdentityScopes -> MaterialTheme.colorScheme.tertiaryContainer
            isRepoSpecific -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        }
    val content =
        when {
            status.mixedIdentityScopes -> MaterialTheme.colorScheme.onTertiaryContainer
            isRepoSpecific -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    Surface(color = container, contentColor = content, shape = RoundedCornerShape(6.dp)) {
        Text(
            strings.scopeBadge(scope, status.managedByJuggler, status.mixedIdentityScopes),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
