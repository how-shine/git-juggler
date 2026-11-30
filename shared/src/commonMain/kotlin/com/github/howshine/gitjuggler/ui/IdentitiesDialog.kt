package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.util.IdGeneratorUtils
import kotlinx.coroutines.launch

@Composable
internal fun IdentitiesDialog(
    identities: List<Identity>,
    bindings: List<ProjectBinding>,
    /** 返回 null 表示成功；返回字符串表示失败原因。 */
    onUpdate: suspend (List<Identity>) -> String?,
    onDismiss: () -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Identity?>(null) }
    var deleting by remember { mutableStateOf<Identity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun apply(updated: List<Identity>) {
        scope.launch {
            saving = true
            error = onUpdate(updated)
            saving = false
        }
    }

    val showForm = adding || editing != null

    if (showForm) {
        IdentityForm(
            identity = editing,
            onDismiss = {
                adding = false
                editing = null
            },
            onSave = { identity ->
                val updated = if (editing == null) {
                    identities + identity
                } else {
                    identities.map { if (it.id == identity.id) identity else it }
                }
                apply(updated)
                adding = false
                editing = null
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("身份") },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    error?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (identities.isEmpty()) {
                        Text(
                            "还没有身份。创建一个「工作」或「个人」身份，再给分支绑定。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        identities.forEach { identity ->
                            val usage = bindings.sumOf { binding ->
                                binding.branches.count { it.identityId == identity.id }
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            identity.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (!identity.enable) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                "已禁用",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    Text(
                                        "${identity.userName} <${identity.userEmail}>",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (usage == 0) "未使用" else "被 $usage 条规则使用",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = identity.enable,
                                    enabled = !saving,
                                    onCheckedChange = { enabled ->
                                        apply(
                                            identities.map {
                                                if (it.id == identity.id) it.copy(enable = enabled) else it
                                            }
                                        )
                                    }
                                )
                                IconButton(
                                    onClick = { editing = identity },
                                    enabled = !saving,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "编辑",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deleting = identity },
                                    enabled = !saving,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "删除",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { adding = true }) { Text("添加身份") }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("关闭") }
            }
        )
    }

    deleting?.let { target ->
        val usage = bindings.sumOf { binding ->
            binding.branches.count { it.identityId == target.id }
        }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除身份") },
            text = {
                Text(
                    if (usage == 0) {
                        "确定删除「${target.name}」吗？"
                    } else {
                        "确定删除「${target.name}」吗？它正被 $usage 条规则使用，删除后这些规则会显示「身份已失效」。"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        apply(identities.filterNot { it.id == target.id })
                        deleting = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun IdentityForm(
    identity: Identity?,
    onDismiss: () -> Unit,
    onSave: (Identity) -> Unit,
) {
    var name by remember(identity) { mutableStateOf(identity?.name ?: "") }
    var userName by remember(identity) { mutableStateOf(identity?.userName ?: "") }
    var userEmail by remember(identity) { mutableStateOf(identity?.userEmail ?: "") }
    var enabled by remember(identity) { mutableStateOf(identity?.enable ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun invalid(value: String): Boolean =
        value.trim().isEmpty() || value.any { it.code < 0x20 || it.code == 0x7F }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (identity == null) "添加身份" else "编辑身份") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("显示名称") },
                    placeholder = { Text("如：工作 / 个人") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it; error = null },
                    label = { Text("user.name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = userEmail,
                    onValueChange = { userEmail = it; error = null },
                    label = { Text("user.email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                    Spacer(Modifier.width(8.dp))
                    Text("启用")
                }
                error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (invalid(name) || invalid(userName) || invalid(userEmail)) {
                        error = "三项都必填，且不能包含换行等控制字符"
                        return@Button
                    }
                    onSave(
                        Identity(
                            id = identity?.id ?: IdGeneratorUtils.generateId(),
                            name = name.trim(),
                            userName = userName.trim(),
                            userEmail = userEmail.trim(),
                            enable = enabled
                        )
                    )
                }
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
