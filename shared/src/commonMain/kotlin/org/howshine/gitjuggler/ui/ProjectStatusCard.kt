package org.howshine.gitjuggler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
internal fun StatusCard(
    status: RepoStatus,
    onRepair: () -> Unit,
    onDiagnostics: () -> Unit,
    onPreviewPush: () -> Unit,
) {
    val strings = LocalStrings.current
    val health = status.health
    val statusColor = health.statusColor()
    var layersExpanded by remember(status.repoPath) { mutableStateOf(false) }
    val expectedText =
        when {
            status.ruleBroken -> {
                strings.detail.expectedUnavailable
            }

            status.expectedIdentity != null -> {
                val identity = status.expectedIdentity
                "${identity.name} · ${identity.userName} <${identity.userEmail}>"
            }

            else -> {
                strings.detail.expectedNoRule
            }
        }
    val actualText =
        listOfNotNull(
            status.actualName,
            status.actualEmail?.let { "<$it>" },
        ).joinToString(" ").ifBlank { strings.common.notSet }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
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
                    strings.healthTitle(health),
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
                InfoLine(strings.detail.expected, expectedText)
                InfoLine(strings.detail.actual, actualText)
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
                TextButton(
                    onClick = { layersExpanded = !layersExpanded },
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text(
                        if (layersExpanded) strings.detail.hideLayers else strings.detail.showLayers,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (layersExpanded) {
                    if (status.identityLayers.isEmpty()) {
                        Text(
                            strings.detail.layersUnavailable,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        IdentityLayers(status)
                    }
                }
                InfoLine(strings.detail.remote, status.remoteHost ?: strings.detail.noRemote)
                val postCheckout = if (status.postCheckoutInstalled) "✓" else "✗"
                val prePush =
                    when {
                        status.guardMode == GuardMode.OFF -> strings.detail.guardOff
                        status.prePushInstalled -> "✓"
                        else -> "✗"
                    }
                InfoLine(strings.detail.hooks, "post-checkout $postCheckout · pre-push $prePush")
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
) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            label,
            modifier = Modifier.width(110.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun IdentitySourceRow(status: RepoStatus) {
    val strings = LocalStrings.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            strings.detail.source,
            modifier = Modifier.width(110.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IdentityScopeBadge(status)
        val origin =
            status.identityLayers.lastOrNull { it.email != null }?.origin
                ?: status.identityLayers.lastOrNull { it.name != null }?.origin
        if (!origin.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                origin,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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

@Composable
private fun IdentityLayers(status: RepoStatus) {
    val strings = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        status.identityLayers.forEach { layer ->
            val nameEffective = layer.scope == status.effectiveNameScope
            val emailEffective = layer.scope == status.effectiveEmailScope

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Text(
                    strings.scopeLabel(layer.scope),
                    modifier = Modifier.width(110.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(Modifier.weight(1f)) {
                    Text(layer.name ?: "—", style = MaterialTheme.typography.bodySmall)
                    Text(
                        layer.email ?: "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val tag =
                    when {
                        nameEffective && emailEffective -> strings.detail.effective
                        emailEffective -> strings.detail.emailEffective
                        nameEffective -> strings.detail.nameEffective
                        else -> null
                    }
                if (tag != null) {
                    Text(
                        tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
