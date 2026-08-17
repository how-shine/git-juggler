package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.file.Path

actual object SshConfigUtils {
    private val sshConfigPath = Path.of(System.getProperty("user.home"), ".ssh", "config").toFile()

    /**
     * 应用所有远程映射规则到系统
     * 1. 生成 ~/.ssh/config 的 Host 别名
     * 2. 执行 git config --global url."...".insteadOf
     */
    actual suspend fun applyMappings(settings: Settings) = withContext(Dispatchers.IO) {
        if (settings.remoteMappings.isEmpty()) {
            println("[SSH Config] 没有远程映射规则，跳过")
        }

        // 确保 .ssh 目录存在
        sshConfigPath.parentFile.mkdirs()

        // 生成所有 Host 别名配置
        val hostConfigs = buildHostConfigs(settings)

        // 写入 ~/.ssh/config（追加或更新）
        updateSshConfig(hostConfigs)

        // 配置 Git URL 重写
        configureGitUrlRewrites(settings)
    }

    /**
     * 根据远程映射和远程账户构建 Host 配置列表
     */
    private fun buildHostConfigs(settings: Settings): List<String> {
        return settings.remoteMappings.mapNotNull { mapping ->
            val account = settings.remoteAccounts.find { it.id == mapping.remoteAccountId }
            if (account == null || !account.enable) {
                println("[SSH Config] 跳过无效映射: ${mapping.urlPattern} (账户不存在或已禁用)")
                return@mapNotNull null
            }

            // 提取 Host 别名：从 URL 中提取域名并添加 -work 后缀
            val hostAlias = extractHostAlias(mapping.urlPattern)
            val identityFile = account.sshKeyPath?.replace("~", System.getProperty("user.home"))
                ?: return@mapNotNull null

            """
                Host $hostAlias
                    HostName ${extractHostName(mapping.urlPattern)}
                    User git
                    IdentityFile $identityFile
                    IdentitiesOnly yes
            """.trimIndent()
        }
    }

    /**
     * 从 URL 模式中提取 Host 别名（如 git@github.com:company/ * -> github.com-work）
     */
    private fun extractHostAlias(urlPattern: String): String {
        val host = extractHostName(urlPattern)
        return "$host-work"
    }

    /**
     * 从 URL 模式中提取 HostName（如 git@github.com:company/ * -> github.com）
     */
    private fun extractHostName(urlPattern: String): String {
        val pattern = urlPattern.replace("*", "").trimEnd('/')
        return when {
            pattern.startsWith("git@") -> {
// git@github.com:company/... -> github.com
                pattern.substringAfter("@").substringBefore(":")
            }

            pattern.startsWith("https://") -> {
// https://github.com/... -> github.com
                pattern.substringAfter("https://").substringBefore("/")
            }

            pattern.startsWith("http://") -> {
                pattern.substringAfter("http://").substringBefore("/")
            }

            else -> pattern // 简单回退
        }
    }

    /**
     * 更新 ~/.ssh/config 文件
     * 移除旧的 Git Juggler 管理的配置块，然后追加新的
     */
    private fun updateSshConfig(newConfigs: List<String>) {
        if (newConfigs.isEmpty()) return

// 读取现有文件内容
        val existingContent = if (sshConfigPath.exists()) {
            sshConfigPath.readText()
        } else {
            ""
        }

// 移除旧的 Git Juggler 管理块（以 # Git Juggler 开始，到 # End Git Juggler 结束）
        val cleanedContent = existingContent.replace(
            Regex("""# Git Juggler - Start.*?# Git Juggler - End\n?""", RegexOption.DOT_MATCHES_ALL),
            ""
        ).trimEnd()

// 构建新的管理块
        val newBlock = buildString {
            appendLine("\n# Git Juggler - Start")
            appendLine("# 以下配置由 Git Juggler 自动生成，请勿手动修改")
            newConfigs.forEach { appendLine(it) }
            appendLine("# Git Juggler - End")
        }

// 写入文件
        sshConfigPath.writeText(cleanedContent + newBlock)
        println("[SSH Config] 已更新 ~/.ssh/config")
    }

    /**
     * 配置 Git 全局 URL 重写规则
     * 为每个映射添加 url."git@<host>-work:".insteadOf <原始URL模式>
     */
    private fun configureGitUrlRewrites(settings: Settings) {
        settings.remoteMappings.forEach { mapping ->
            val hostAlias = extractHostAlias(mapping.urlPattern)
// 将原始 URL 模式转换为代替前缀
            val originalPrefix = mapping.urlPattern.replace("*", "").trimEnd('/')
            val newPrefix = "git@$hostAlias:"
// 构建 git config 命令
            runGitConfig("url.$newPrefix.insteadOf", originalPrefix)
        }
        println("[SSH Config] Git URL 重写规则已应用")
    }

    /**
     * 执行 git config --global 设置
     */
    private fun runGitConfig(key: String, value: String) {
        try {
            val process = ProcessBuilder("git", "config", "--global", key, value)
                .redirectErrorStream(true)
                .start()
            val exitCode = process.waitFor()
            if (exitCode != 0) {
                println("[SSH Config] Git config 设置失败: $key=$value, 退出码: $exitCode")
            }
        } catch (e: Exception) {
            println("[SSH Config] 执行 git config 异常: ${e.message}")
        }
    }

    /**
     * 清除所有由 Git Juggler 设置的 URL 重写规则
     * 注意：这会删除所有匹配的 url.insteadOf，但只删除以 "url.git@*-work:.insteadOf" 的键
     */
    actual suspend fun clearAllGitRewrites() = withContext(Dispatchers.IO) {
        // 列出所有包含 "url." 的配置
        try {
            val process = ProcessBuilder("git", "config", "--global", "--list")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText()
            val lines = output.lines()
            lines.forEach { line ->
                if (line.startsWith("url.") && line.contains("insteadOf")) {
                    val key = line.substringBefore("=")
                    if (key.contains("-work:")) {
                        // 卸载该配置
                        runGitConfig("--unset", key)
                    }
                }
            }
        } catch (e: Exception) {
            println("[SSH Config] 清理 Git 重写规则异常: ${e.message}")
        }
    }

    /**
     * 检查当前 SSH Config 是否已经包含 Git Juggler 管理的配置
     */
    actual suspend fun isSshConfigApplied(): Boolean = withContext(Dispatchers.Default) {
        if (!sshConfigPath.exists()) return@withContext false
        val content = sshConfigPath.readText()
        return@withContext content.contains("# Git Juggler - Start")
    }
}