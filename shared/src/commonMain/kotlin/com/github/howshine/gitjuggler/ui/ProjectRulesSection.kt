package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding

@Composable
internal fun RulesSection(
    binding: ProjectBinding,
    identities: List<Identity>,
    currentBranch: String?,
    onAddRule: () -> Unit,
    onEditRule: (BranchRule) -> Unit,
    onDeleteRule: (BranchRule) -> Unit,
    onFallbackIdentityChange: (String?) -> Unit,
) {
    val strings = LocalStrings.current
    var fallbackMenu by remember { mutableStateOf(false) }
    val fallbackIdentity = identities.find { it.id == binding.fallbackIdentityId }
    val fallbackLabel =
        when {
            fallbackIdentity != null ->
                fallbackIdentity.name + if (fallbackIdentity.enable) "" else " (${strings.common.disabled})"
            binding.fallbackIdentityId != null -> strings.detail.stateIdentityMissing
            else -> strings.common.notSet
        }
    val selectableFallback = identities.filter { it.enable || it.id == binding.fallbackIdentityId }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.detail.branchRules,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onAddRule) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.detail.addRule)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        strings.detail.fallbackIdentity,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        fallbackLabel,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Box {
                    OutlinedButton(
                        onClick = { fallbackMenu = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(fallbackLabel)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = fallbackMenu,
                        onDismissRequest = { fallbackMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.common.notSet) },
                            onClick = {
                                fallbackMenu = false
                                if (binding.fallbackIdentityId != null) onFallbackIdentityChange(null)
                            },
                        )
                        selectableFallback.forEach { identity ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        identity.name +
                                            if (identity.enable) "" else " (${strings.common.disabled})",
                                    )
                                },
                                onClick = {
                                    fallbackMenu = false
                                    if (binding.fallbackIdentityId != identity.id) {
                                        onFallbackIdentityChange(identity.id)
                                    }
                                },
                            )
                        }
                    }
                }
            }
            Text(
                strings.detail.fallbackHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()

            if (binding.branches.isEmpty()) {
                Text(
                    strings.detail.noRulesHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onAddRule) { Text(strings.detail.addRuleForCurrent) }
            } else {
                RulesHeader()
                HorizontalDivider()
                binding.branches.forEach { rule ->
                    RuleRow(
                        rule = rule,
                        identities = identities,
                        currentBranch = currentBranch,
                        onEdit = { onEditRule(rule) },
                        onDelete = { onDeleteRule(rule) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun RulesHeader() {
    val strings = LocalStrings.current
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(strings.detail.columnBranch, Modifier.weight(1.2f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(strings.detail.columnIdentity, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(strings.detail.columnState, Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(64.dp))
    }
}

@Composable
private fun RuleRow(
    rule: BranchRule,
    identities: List<Identity>,
    currentBranch: String?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = LocalStrings.current
    val identity = identities.find { it.id == rule.identityId }
    val state =
        when {
            rule.identityId == null -> strings.detail.stateNoIdentity
            identity == null -> strings.detail.stateIdentityMissing
            !identity.enable -> strings.detail.stateIdentityDisabled
            rule.branchName == currentBranch -> strings.detail.stateCurrent
            else -> strings.detail.stateEffective
        }
    val stateColor =
        when {
            rule.identityId == null || identity == null || !identity.enable -> MaterialTheme.colorScheme.error
            rule.branchName == currentBranch -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1.2f), verticalAlignment = Alignment.CenterVertically) {
            if (rule.branchName == currentBranch) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(rule.branchName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            identity?.name ?: "—",
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(state, Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall, color = stateColor)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = strings.common.edit,
                    modifier = Modifier.size(14.dp),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = strings.common.delete,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
