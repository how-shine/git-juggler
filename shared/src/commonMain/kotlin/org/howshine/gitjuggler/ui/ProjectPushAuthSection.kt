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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.PushCredential
import org.howshine.gitjuggler.util.GitHookUtils

@Composable
internal fun PushAuthSection(
    binding: ProjectBinding,
    suggestedHost: String? = null,
    suggestedScheme: String = "https",
    commitUserName: String? = null,
    onPushCredentialChange: (PushCredential?) -> Unit,
) {
    val strings = LocalStrings.current
    var editing by remember { mutableStateOf(false) }
    val remoteHost = suggestedHost?.trim()?.takeIf { it.isNotEmpty() }
    val remoteScheme = suggestedScheme.takeIf { it == "http" || it == "https" } ?: "https"
    val existingUsername by
        produceState<String?>(null, binding.repoPath, binding.pushCredential, remoteHost, remoteScheme) {
            val credential = binding.pushCredential
            value =
                if (credential == null && remoteHost != null) {
                    GitHookUtils.readPushUsername(binding.repoPath, remoteScheme, remoteHost)
                } else {
                    null
                }
        }

    val credential = binding.pushCredential
    val displayValue =
        when {
            credential != null -> "${credential.username} · ${credential.scheme}://${credential.host}"
            existingUsername != null && remoteHost != null -> "$existingUsername · $remoteScheme://$remoteHost"
            else -> strings.common.notSet
        }
    val statusText =
        when {
            credential != null -> strings.detail.pushUsernameManaged
            existingUsername != null && remoteHost != null -> strings.detail.pushUsernameExisting
            else -> null
        }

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
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        displayValue,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (statusText != null) {
                        Text(
                            statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color =
                                if (credential != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }
                }
                OutlinedButton(onClick = { editing = true }) {
                    Text(
                        if (credential == null) {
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
            repoPath = binding.repoPath,
            current = credential,
            suggestedHost = suggestedHost,
            suggestedScheme = remoteScheme,
            commitUserName = commitUserName,
            onDismiss = { editing = false },
            onSave = { next ->
                editing = false
                onPushCredentialChange(next)
            },
        )
    }
}

@Composable
private fun PushCredentialDialog(
    repoPath: String,
    current: PushCredential?,
    suggestedHost: String?,
    suggestedScheme: String,
    commitUserName: String?,
    onDismiss: () -> Unit,
    onSave: (PushCredential?) -> Unit,
) {
    val strings = LocalStrings.current
    var scheme by remember(current) { mutableStateOf(current?.scheme ?: suggestedScheme) }
    var host by remember(current) { mutableStateOf(current?.host ?: suggestedHost.orEmpty()) }
    var username by remember(current) { mutableStateOf(current?.username.orEmpty()) }
    var autoFilledUsername by remember(current) { mutableStateOf<String?>(null) }
    var loadingExisting by remember(current) { mutableStateOf(false) }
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

    LaunchedEffect(current, repoPath, scheme, host) {
        loadingExisting = validateHost(host) == null
        try {
            if (!loadingExisting) return@LaunchedEffect
            delay(250)
            val existing = GitHookUtils.readPushUsername(repoPath, scheme, host.trim())
            if (existing != null) {
                if (username.isEmpty() || username == autoFilledUsername) {
                    username = existing
                    autoFilledUsername = existing
                    usernameError = null
                }
            } else if (username.isEmpty() || username == autoFilledUsername) {
                username = ""
                autoFilledUsername = null
            }
        } finally {
            loadingExisting = false
        }
    }

    val commitUserNameCandidate =
        commitUserName
            ?.trim()
            ?.takeIf { candidate ->
                candidate.isNotEmpty() &&
                    candidate.none { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }
            }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.detail.pushUsernameTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    strings.detail.pushSchemeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("https", "http").forEach { option ->
                        FilterChip(
                            selected = scheme == option,
                            onClick = { scheme = option },
                            label = { Text(option.uppercase()) },
                        )
                    }
                }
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
                        autoFilledUsername = null
                        usernameError = null
                    },
                    label = { Text(strings.detail.pushUsernameLabel) },
                    placeholder = { Text(strings.detail.pushUsernamePlaceholder) },
                    singleLine = true,
                    isError = usernameError != null,
                    supportingText = {
                        when {
                            usernameError != null -> {
                                Text(usernameError.orEmpty(), color = MaterialTheme.colorScheme.error)
                            }

                            loadingExisting -> {
                                Text(
                                    strings.detail.pushUsernameLoading,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (commitUserNameCandidate != null && username != commitUserNameCandidate) {
                    TextButton(
                        onClick = {
                            username = commitUserNameCandidate
                            autoFilledUsername = null
                            usernameError = null
                        },
                    ) {
                        Text(strings.pushUsernameUseCommitUser(commitUserNameCandidate))
                    }
                }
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
                        onSave(
                            PushCredential(
                                host = host.trim(),
                                username = username.trim(),
                                scheme = scheme,
                            ),
                        )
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
