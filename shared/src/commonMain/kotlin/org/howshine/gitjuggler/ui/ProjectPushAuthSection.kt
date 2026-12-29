package org.howshine.gitjuggler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.PushCredential

@Composable
internal fun PushAuthSection(
    binding: ProjectBinding,
    suggestedHost: String? = null,
    onPushCredentialChange: (PushCredential?) -> Unit,
) {
    val strings = LocalStrings.current
    var editing by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                strings.detail.pushUsernameTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    binding.pushCredential?.let { "${it.username} · ${it.host}" } ?: strings.common.notSet,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(onClick = { editing = true }) {
                    Text(
                        if (binding.pushCredential == null) {
                            strings.detail.pushUsernameSetAction
                        } else {
                            strings.detail.pushUsernameEditAction
                        },
                    )
                }
            }
            Text(
                strings.detail.pushUsernameDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (editing) {
        PushCredentialDialog(
            current = binding.pushCredential,
            suggestedHost = suggestedHost,
            onDismiss = { editing = false },
            onSave = { credential ->
                editing = false
                onPushCredentialChange(credential)
            },
        )
    }
}

@Composable
private fun PushCredentialDialog(
    current: PushCredential?,
    suggestedHost: String?,
    onDismiss: () -> Unit,
    onSave: (PushCredential?) -> Unit,
) {
    val strings = LocalStrings.current
    var host by remember(current) { mutableStateOf(current?.host ?: suggestedHost.orEmpty()) }
    var username by remember(current) { mutableStateOf(current?.username.orEmpty()) }
    var hostError by remember { mutableStateOf<String?>(null) }
    var usernameError by remember { mutableStateOf<String?>(null) }

    fun validateHost(raw: String): String? {
        val trimmed = raw.trim()
        val invalid =
            trimmed.isEmpty() ||
                trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F } ||
                trimmed.contains('/') ||
                trimmed.contains('@') ||
                trimmed.contains("://")
        return if (invalid) strings.detail.pushHostValidationError else null
    }

    fun validateUsername(raw: String): String? {
        val trimmed = raw.trim()
        val invalid =
            trimmed.isEmpty() ||
                trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }
        return if (invalid) strings.detail.pushUsernameValidationError else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.detail.pushUsernameTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = {
                        host = it
                        hostError = null
                    },
                    label = { Text(strings.detail.pushHostLabel) },
                    placeholder = { Text(strings.detail.pushHostPlaceholder) },
                    singleLine = true,
                    isError = hostError != null,
                    supportingText = {
                        hostError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        usernameError = null
                    },
                    label = { Text(strings.detail.pushUsernameLabel) },
                    placeholder = { Text(strings.detail.pushUsernamePlaceholder) },
                    singleLine = true,
                    isError = usernameError != null,
                    supportingText = {
                        usernameError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    strings.detail.pushUsernameHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val newHostError = validateHost(host)
                    val newUsernameError = validateUsername(username)
                    hostError = newHostError
                    usernameError = newUsernameError
                    if (newHostError == null && newUsernameError == null) {
                        onSave(PushCredential(host = host.trim(), username = username.trim()))
                    }
                },
            ) {
                Text(strings.common.save)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (current != null) {
                    TextButton(onClick = { onSave(null) }) {
                        Text(
                            strings.common.clear,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.common.cancel)
                }
            }
        },
    )
}
