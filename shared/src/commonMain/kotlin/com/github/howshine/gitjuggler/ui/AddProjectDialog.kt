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
    initialPath: String = "",
    title: String = "添加项目",
    confirmLabel: String = "添加",
    onDismiss: () -> Unit,
    /** 返回 null 表示成功；返回字符串表示失败原因。 */
    onConfirm: suspend (String) -> String?,
) {
    var path by remember(initialPath) { mutableStateOf(initialPath) }
    var error by remember(initialPath) { mutableStateOf<String?>(null) }
    var saving by remember(initialPath) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun submit() {
        val normalized = RepoPathUtils.normalize(path)
        when {
            normalized.isBlank() -> error = "路径不能为空"
            !RepoPathUtils.isValidGitRepo(normalized) -> error = "该目录不是有效的 Git 仓库"
            existingPaths.any { RepoPathUtils.matches(it, normalized) } -> error = "项目已存在"
            else -> scope.launch {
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
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(title) },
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
                    enabled = !saving,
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
                    },
                    enabled = !saving
                ) {
                    Text("选择文件夹…")
                }
            }
        },
        confirmButton = {
            Button(onClick = { submit() }, enabled = !saving) {
                if (saving) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("取消") }
        }
    )
}
