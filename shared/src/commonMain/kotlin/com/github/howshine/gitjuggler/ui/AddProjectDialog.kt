package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.util.DesktopUtils
import com.github.howshine.gitjuggler.util.RepoPathUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AddProjectDialog(
    existingPaths: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var path by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun submit() {
        val normalized = RepoPathUtils.normalize(path)
        when {
            normalized.isBlank() -> error = "路径不能为空"
            !RepoPathUtils.isValidGitRepo(normalized) -> error = "该目录不是有效的 Git 仓库"
            existingPaths.any { RepoPathUtils.matches(it, normalized) } -> error = "项目已存在"
            else -> onConfirm(normalized)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加项目") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = path,
                    onValueChange = {
                        path = it
                        error = null
                    },
                    label = { Text("仓库路径") },
                    placeholder = { Text("D:\\projects\\my-repo 或 ~/projects/my-repo") },
                    isError = error != null,
                    supportingText = {
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        scope.launch {
                            val picked = withContext(Dispatchers.IO) {
                                DesktopUtils.pickDirectory("选择 Git 仓库")
                            }
                            if (picked != null) {
                                path = picked
                                error = null
                            }
                        }
                    }
                ) {
                    Text("选择文件夹…")
                }
            }
        },
        confirmButton = {
            Button(onClick = { submit() }) { Text("添加") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
