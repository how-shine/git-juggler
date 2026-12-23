package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.util.IdGeneratorUtils
import kotlinx.coroutines.launch

@Composable
internal fun IdentityForm(
    identity: Identity?,
    onDismiss: () -> Unit,
    onSave: suspend (Identity) -> String?,
) {
    val strings = LocalStrings.current
    var name by remember(identity) { mutableStateOf(identity?.name ?: "") }
    var userName by remember(identity) { mutableStateOf(identity?.userName ?: "") }
    var userEmail by remember(identity) { mutableStateOf(identity?.userEmail ?: "") }
    var enabled by remember(identity) { mutableStateOf(identity?.enable ?: true) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun invalid(value: String): Boolean = value.trim().isEmpty() || value.any { it.code < 0x20 || it.code == 0x7F }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = {
            Text(
                if (identity == null) strings.identityDialog.formAddTitle else strings.identityDialog.formEditTitle,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text(strings.identityDialog.displayName) },
                    placeholder = { Text(strings.identityDialog.displayNamePlaceholder) },
                    singleLine = true,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = userName,
                    onValueChange = {
                        userName = it
                        error = null
                    },
                    label = { Text(strings.identityDialog.userName) },
                    singleLine = true,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = userEmail,
                    onValueChange = {
                        userEmail = it
                        error = null
                    },
                    label = { Text(strings.identityDialog.userEmail) },
                    singleLine = true,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = enabled, onCheckedChange = { enabled = it }, enabled = !saving)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.identityDialog.enable)
                }
                error?.let {
                    NoticeText(Notice(it, NoticeLevel.ERROR))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (invalid(name) || invalid(userName) || invalid(userEmail)) {
                        error = strings.identityDialog.validationError
                        return@Button
                    }
                    val candidate =
                        Identity(
                            id = identity?.id ?: IdGeneratorUtils.generateId(),
                            name = name.trim(),
                            userName = userName.trim(),
                            userEmail = userEmail.trim(),
                            enable = enabled,
                        )
                    scope.launch {
                        saving = true
                        error = null
                        val failure = onSave(candidate)
                        saving = false
                        if (failure == null) {
                            onDismiss()
                        } else {
                            error = failure
                        }
                    }
                },
                enabled = !saving,
            ) {
                if (saving) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(strings.common.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text(strings.common.cancel) }
        },
    )
}
