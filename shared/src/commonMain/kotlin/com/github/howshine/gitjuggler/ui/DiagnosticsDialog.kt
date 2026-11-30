package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RepoStatus
import com.github.howshine.gitjuggler.util.AppLog
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.HookScripts

@Composable
internal fun DiagnosticsDialog(
    binding: ProjectBinding,
    status: RepoStatus?,
    onDismiss: () -> Unit,
) {
    val text = buildString {
        appendLine("项目: ${binding.repoPath}")
        if (status == null) {
            appendLine("状态: 读取中")
            return@buildString
        }
        appendLine("路径有效: ${status.valid}")
        appendLine("当前分支: ${status.currentBranch ?: "分离 HEAD"}")
        appendLine("远端: ${status.remoteHost ?: "无"}")
        appendLine(
            "期望身份: " + (
                status.expectedIdentity?.let { "${it.name} / ${it.userName} <${it.userEmail}>" }
                    ?: "无规则"
                )
        )
        appendLine("实际身份: ${status.actualName ?: "?"} <${status.actualEmail ?: "?"}>")
        appendLine("姓名一致: ${status.nameMatches}（仅提醒，守卫以邮箱为准）")
        appendLine("托管: ${if (status.managedByJuggler) "是" else "否"}")
        appendLine("身份层级:")
        if (status.identityLayers.isEmpty()) {
            appendLine("  (无)")
        } else {
            status.identityLayers.forEach { layer ->
                val tags = buildList {
                    if (layer.scope == status.effectiveNameScope) add("姓名")
                    if (layer.scope == status.effectiveEmailScope) add("邮箱")
                }
                appendLine(
                    "  ${layer.scope.label()}  ${layer.name ?: "—"} <${layer.email ?: "—"}>" +
                        if (tags.isNotEmpty()) " [${tags.joinToString("+")}生效]" else ""
                )
            }
        }
        appendLine("post-checkout: ${if (status.postCheckoutInstalled) "已安装" else "未安装"}")
        appendLine("pre-push: ${if (status.prePushInstalled) "已安装" else "未安装"}（${status.guardMode.name}）")
        appendLine("钩子版本: ${status.hookVersion ?: "无"}（当前 ${HookScripts.VERSION}）")
        appendLine("钩子目录: ${status.hooksDir ?: "?"}")
        appendLine("Git 版本: ${status.gitVersion ?: "?"}")
        appendLine("规则状态: ${if (status.ruleBroken) "身份不可用" else "正常"}")
        appendLine("健康状态: ${status.health.name}")
        appendLine("配置文件: ${DotGitJugglerDirectoryUtils.getSettingsPath()}")
        appendLine("日志: ${AppLog.path()}")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("诊断") },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
