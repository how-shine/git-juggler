package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.RemoteUrlRule

@Composable
internal fun RemoteRuleDialog(
    existingRule: RemoteUrlRule?,
    usedPatterns: List<String>,
    identities: List<Identity>,
    remoteUrls: List<String>,
    onDismiss: () -> Unit,
    onSave: (urlPattern: String, identityId: String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val strings = LocalStrings.current
    var pattern by remember(existingRule) { mutableStateOf(existingRule?.urlPattern ?: "") }
    var identityId by remember(existingRule) { mutableStateOf(existingRule?.identityId) }
    var identityMenu by remember { mutableStateOf(false) }
    var urlMenu by remember { mutableStateOf(false) }
    var error by remember(existingRule) { mutableStateOf<String?>(null) }

    val selectableIdentities = identities.filter { it.enable || it.id == identityId }
    val selectedIdentity = identities.find { it.id == identityId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existingRule == null) strings.detail.remoteRuleTitleAdd else strings.detail.remoteRuleTitleEdit,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = pattern,
                    onValueChange = {
                        pattern = it
                        error = null
                    },
                    label = { Text(strings.detail.remoteRulePattern) },
                    placeholder = { Text(strings.detail.remoteRulePatternPlaceholder) },
                    supportingText = { Text(strings.detail.remoteRulePatternHint) },
                    isError = error != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (remoteUrls.isEmpty()) {
                    Text(
                        strings.detail.remoteRuleNoUrls,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Box {
                        TextButton(onClick = { urlMenu = true }) {
                            Text(strings.detail.remoteRuleUseUrl)
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(expanded = urlMenu, onDismissRequest = { urlMenu = false }) {
                            remoteUrls.forEach { url ->
                                DropdownMenuItem(
                                    text = { Text(url, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    onClick = {
                                        pattern = url
                                        urlMenu = false
                                        error = null
                                    },
                                )
                            }
                        }
                    }
                }

                DropdownField(
                    label = strings.ruleDialog.identity,
                    value = selectedIdentity?.name ?: strings.ruleDialog.selectIdentity,
                    enabled = selectableIdentities.isNotEmpty(),
                    expanded = identityMenu,
                    onExpandedChange = { identityMenu = it },
                ) {
                    selectableIdentities.forEach { identity ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "${identity.name} (${identity.userEmail})" +
                                        if (identity.enable) "" else " (${strings.common.disabled})",
                                )
                            },
                            onClick = {
                                identityId = identity.id
                                identityMenu = false
                                error = null
                            },
                        )
                    }
                }

                if (selectableIdentities.isEmpty()) {
                    Text(
                        strings.ruleDialog.noIdentities,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            val selected = identityId
            Button(
                onClick = {
                    val name = pattern.trim()
                    when {
                        name.isEmpty() -> error = strings.detail.remoteRulePatternRequired
                        selected == null -> error = strings.ruleDialog.errorSelectIdentity
                        (existingRule == null || name != existingRule.urlPattern) &&
                            usedPatterns.contains(name) -> error = strings.detail.remoteRuleDuplicate
                        else -> onSave(name, selected)
                    }
                },
                enabled = pattern.isNotBlank() && selected != null,
            ) {
                Text(strings.common.save)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors =
                            ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                    ) {
                        Text(strings.common.delete)
                    }
                }
                TextButton(onClick = onDismiss) { Text(strings.common.cancel) }
            }
        },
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box {
            OutlinedButton(
                onClick = { onExpandedChange(true) },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    value,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
                content()
            }
        }
    }
}
