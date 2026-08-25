package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.util.GitHookUtils
import com.github.howshine.gitjuggler.util.LocalSettings
import com.github.howshine.gitjuggler.util.SshConfigUtils
import kotlinx.coroutines.launch

@Composable
fun RulesScreen() {
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val saveSettings = settingsContext.saveSettings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("🔄 自动切换规则", style = MaterialTheme.typography.headlineMedium)

        // 提示：规则已在项目列表中管理
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("📋 规则管理", style = MaterialTheme.typography.titleMedium)
                Text("分支规则已在「项目列表」页面中管理，每个项目可以配置多个分支的规则。", style = MaterialTheme.typography.bodyMedium)
            }
        }

        // 钩子安装卡片
        HookInstallCard(settings = settings)

        // SSH Config 卡片
        SshConfigCard(settings = settings)
    }
}

@Composable
fun HookInstallCard(settings: Settings) {
    val coroutineScope = rememberCoroutineScope()
    var repoPathInput by remember { mutableStateOf("") }
    var installStatus by remember { mutableStateOf<String?>(null) }
    var isInstalled by remember { mutableStateOf(false) }

    // 检查钩子状态（当路径变化时）
    LaunchedEffect(repoPathInput) {
        if (repoPathInput.isNotBlank()) {
            isInstalled = GitHookUtils.isHookInstalled(repoPathInput)
        } else {
            isInstalled = false
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📌 安装 pre-commit 钩子", style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = repoPathInput,
                    onValueChange = { repoPathInput = it },
                    label = { Text("仓库路径 *") },
                    placeholder = { Text("如: /path/to/your/repo") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (repoPathInput.isBlank()) {
                            installStatus = "请输入仓库路径"
                            return@Button
                        }
                        coroutineScope.launch {
                            val success = GitHookUtils.installHook(repoPathInput, settings)
                            if (success) {
                                installStatus = "✅ 钩子安装成功！"
                                isInstalled = true
                            } else {
                                installStatus = "❌ 安装失败，请检查路径是否为有效 Git 仓库"
                                isInstalled = false
                            }
                        }
                    }
                ) {
                    Text("安装/更新")
                }
                if (isInstalled) {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                GitHookUtils.uninstallHook(repoPathInput)
                                isInstalled = false
                                installStatus = "已卸载钩子"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("卸载")
                    }
                }
            }

            // 状态提示
            if (installStatus != null) {
                Text(
                    text = installStatus!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (installStatus!!.contains("成功") || installStatus!!.contains("已卸载")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun SshConfigCard(settings: Settings) {
    val scope = rememberCoroutineScope()
    var applyStatus by remember { mutableStateOf<String?>(null) }

    // ✅ 使用 mutableStateOf 并初始为 false，通过 LaunchedEffect 异步加载真实状态
    var isApplied by remember { mutableStateOf(false) }

    // 加载初始状态（仅在首次组合时执行）
    LaunchedEffect(Unit) {
        isApplied = SshConfigUtils.isSshConfigApplied()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🔑 SSH Config 管家", style = MaterialTheme.typography.titleMedium)

            Text(
                text = "根据远程映射规则自动生成 ~/.ssh/config 并配置 Git URL 重写，实现按 URL 自动切换密钥。",
                style = MaterialTheme.typography.bodySmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                SshConfigUtils.applyMappings(settings)
                                // ✅ 应用成功后重新检查状态
                                isApplied = SshConfigUtils.isSshConfigApplied()
                                applyStatus = "✅ SSH Config 已应用！"
                            } catch (e: Exception) {
                                applyStatus = "❌ 应用失败: ${e.message}"
                                isApplied = false
                            }
                        }
                    }
                ) {
                    Text("应用所有映射")
                }

                if (isApplied) {
                    Button(
                        onClick = {
                            scope.launch {
                                SshConfigUtils.clearAllGitRewrites()
                                // ✅ 清除后重新检查状态
                                isApplied = SshConfigUtils.isSshConfigApplied()
                                applyStatus = "已清除 Git 重写规则"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("清除 Git 重写")
                    }
                }
            }

            // 状态提示
            if (applyStatus != null) {
                Text(
                    text = applyStatus!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (applyStatus!!.contains("成功") || applyStatus!!.contains("已清除"))
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
