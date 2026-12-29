package org.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.util.RepoPathUtils

@Composable
internal fun AddProjectDialog(
    existingPaths: List<String>,
    initialPath: String = "",
    title: String? = null,
    confirmLabel: String? = null,
    onDismiss: () -> Unit,
    /** 返回 null 表示成功；返回字符串表示失败原因。 */
    onConfirm: suspend (String) -> String?,
) {
    val strings = LocalStrings.current
    val dialogTitle = title ?: strings.addProject.addTitle
    val confirmText = confirmLabel ?: strings.addProject.confirmAdd
    var path by remember(initialPath) { mutableStateOf(initialPath) }
    var error by remember(initialPath) { mutableStateOf<String?>(null) }
    var saving by remember(initialPath) { mutableStateOf(false) }
    var showDirectoryPicker by remember(initialPath) { mutableStateOf(false) }
    var rootNotice by remember(initialPath) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun submit() {
        val normalized = RepoPathUtils.normalize(path)
        if (normalized.isBlank()) {
            error = strings.addProject.pathRequired
            rootNotice = null
            return
        }
        if (!RepoPathUtils.isValidGitRepo(normalized)) {
            val root = RepoPathUtils.findGitRoot(normalized)
            if (root != null && !RepoPathUtils.matches(root, normalized)) {
                path = root
                rootNotice = strings.locatedRepoRoot(root)
                error =
                    if (existingPaths.any { RepoPathUtils.matches(it, root) }) {
                        strings.addProject.alreadyExists
                    } else {
                        null
                    }
                return
            }
            error = strings.addProject.invalidRepo
            rootNotice = null
            return
        }
        if (existingPaths.any { RepoPathUtils.matches(it, normalized) }) {
            error = strings.addProject.alreadyExists
            rootNotice = null
            return
        }
        rootNotice = null
        scope.launch {
            saving = true
            val failure = onConfirm(normalized)
            saving = false
            if (failure == null) {
                onDismiss()
            } else {
                error = failure
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = path,
                    onValueChange = {
                        path = it
                        error = null
                        rootNotice = null
                    },
                    label = { Text(strings.addProject.pathLabel) },
                    placeholder = { Text(strings.addProject.pathPlaceholder) },
                    isError = error != null,
                    supportingText = {
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
                rootNotice?.let { message ->
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                OutlinedButton(
                    onClick = { showDirectoryPicker = true },
                    enabled = !saving,
                ) {
                    Icon(
                        FolderOpenIcon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.addProject.pickFolder)
                }
            }
        },
        confirmButton = {
            Button(onClick = { submit() }, enabled = !saving) {
                if (saving) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text(strings.common.cancel) }
        },
    )

    if (showDirectoryPicker) {
        DirectoryPickerDialog(
            title = strings.addProject.pickerTitle,
            initialPath = path,
            onDismiss = { showDirectoryPicker = false },
            onSelect = { picked ->
                val root = RepoPathUtils.findGitRoot(picked)
                val target = root ?: picked
                path = target
                error = null
                rootNotice =
                    if (root != null && !RepoPathUtils.matches(root, picked)) {
                        strings.locatedRepoRoot(root)
                    } else {
                        null
                    }
                showDirectoryPicker = false
            },
        )
    }
}
