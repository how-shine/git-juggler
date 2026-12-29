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

@Composable
internal fun PushAuthSection(
    binding: ProjectBinding,
    onGithubUsernameChange: (String?) -> Unit,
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
                strings.detail.githubUsernameTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    binding.githubUsername ?: strings.common.notSet,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(onClick = { editing = true }) {
                    Text(
                        if (binding.githubUsername == null) {
                            strings.detail.githubUsernameSetAction
                        } else {
                            strings.detail.githubUsernameEditAction
                        },
                    )
                }
            }
            Text(
                strings.detail.githubUsernameDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (editing) {
        GithubUsernameDialog(
            current = binding.githubUsername,
            onDismiss = { editing = false },
            onSave = { value ->
                editing = false
                onGithubUsernameChange(value)
            },
        )
    }
}

@Composable
private fun GithubUsernameDialog(
    current: String?,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    val strings = LocalStrings.current
    var value by remember(current) { mutableStateOf(current.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    fun validate(raw: String): String? {
        val trimmed = raw.trim()
        val invalid =
            trimmed.isEmpty() ||
                trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }
        return if (invalid) strings.detail.githubUsernameValidationError else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.detail.githubUsernameTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = {
                        value = it
                        error = null
                    },
                    label = { Text(strings.detail.githubUsernameLabel) },
                    placeholder = { Text(strings.detail.githubUsernamePlaceholder) },
                    singleLine = true,
                    isError = error != null,
                    supportingText = {
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    strings.detail.githubUsernameHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val failure = validate(value)
                    if (failure == null) {
                        onSave(value.trim())
                    } else {
                        error = failure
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
