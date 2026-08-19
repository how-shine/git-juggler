package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.time.LocalDateTime

actual object GitHookUtils {

    actual suspend fun installHook(repoPath: String, settings: Settings): Boolean = withContext(Dispatchers.IO) {
        // 展开 ~ 为用户主目录
        val resolvedPath = if (repoPath.startsWith("~")) {
            System.getProperty("user.home") + repoPath.substring(1)
        } else {
            repoPath
        }

        val gitDir = File(resolvedPath, ".git")
        if (!gitDir.exists() || !gitDir.isDirectory) {
            println("[GitHook] 错误：不是有效的 Git 仓库: $resolvedPath")
            return@withContext false
        }

        val hooksDir = File(gitDir, "hooks")
        if (!hooksDir.exists()) {
            hooksDir.mkdirs()
        }

        // 获取该仓库适用的分支规则
        val applicableRules = settings.branchRules.filter { rule ->
            rule.repoPath == null || rule.repoPath == resolvedPath
        }

        // 生成 pre-commit 和 post-checkout 钩子
        val preCommitScript = generatePreCommitScript(applicableRules, settings.identities)
        val postCheckoutScript = generatePostCheckoutScript(applicableRules, settings.identities)

        // 写入两个钩子文件（强制使用 LF 换行符）
        val preCommitFile = File(hooksDir, "pre-commit")
        preCommitFile.writeText(preCommitScript.replace("\r\n", "\n"), StandardCharsets.UTF_8)
        val postCheckoutFile = File(hooksDir, "post-checkout")
        postCheckoutFile.writeText(postCheckoutScript.replace("\r\n", "\n"), StandardCharsets.UTF_8)

        // 设置可执行权限（Unix/Linux/macOS）
        try {
            listOf(preCommitFile, postCheckoutFile).forEach { file ->
                val path = file.toPath()
                val permissions = Files.getPosixFilePermissions(path)
                permissions.add(PosixFilePermission.OWNER_EXECUTE)
                permissions.add(PosixFilePermission.GROUP_EXECUTE)
                permissions.add(PosixFilePermission.OTHERS_EXECUTE)
                Files.setPosixFilePermissions(path, permissions)
            }
        } catch (e: Exception) {
            // Windows 不支持 POSIX 权限，忽略
            println("[GitHook] 信息：无法设置可执行权限（Windows 系统正常忽略）")
        }

        println("[GitHook] 钩子已安装至: ${preCommitFile.absolutePath} 和 ${postCheckoutFile.absolutePath}")
        return@withContext true
    }

    /**
     * 生成 pre-commit 钩子脚本（使用 git config --local 设置身份，立即生效）
     */
    private fun generatePreCommitScript(rules: List<BranchRule>, identities: List<Identity>): String {
        val ruleLines = rules.mapIndexed { index, rule ->
            val identity = identities.find { it.id == rule.identityId }
            if (identity == null || !identity.enable) return@mapIndexed null
            val regex = patternToRegex(rule.branchPattern)
            val userName = identity.userName
            val userEmail = identity.userEmail
            """
# Rule ${index + 1}: ${rule.branchPattern} -> $userName <$userEmail>
if echo "${'$'}branch" | grep -E "$regex" > /dev/null 2>&1; then
    git config --local user.name "$userName"
    git config --local user.email "$userEmail"
    echo "Git Juggler: 切换到身份 '$userName' <$userEmail>'"
    exit 0
fi
""".trimIndent()
        }.filterNotNull()

        val ruleBlock = if (ruleLines.isEmpty()) {
            """
# 没有匹配的分支规则
echo "Git Juggler: 未配置分支规则，使用默认身份"
""".trimIndent()
        } else {
            ruleLines.joinToString("\n\n")
        }

        return """
#!/bin/sh
# Git Juggler 自动生成的 pre-commit 钩子
# 根据分支自动切换提交人身份
# 生成时间: ${LocalDateTime.now()}

# 获取当前分支名
branch=${'$'}(git symbolic-ref --short HEAD 2>/dev/null)
if [ -z "${'$'}branch" ]; then
    echo "Git Juggler: 当前不在分支上，跳过身份切换"
    exit 0
fi

echo "Git Juggler: 当前分支: ${'$'}branch"

$ruleBlock

# 未匹配任何规则，清除本地配置以使用全局身份
git config --local --unset user.name 2>/dev/null
git config --local --unset user.email 2>/dev/null
echo "Git Juggler: 未匹配到规则，恢复全局身份"
exit 0
""".trimIndent()
    }

    /**
     * 生成 post-checkout 钩子脚本（切换分支时立即调整身份）
     */
    private fun generatePostCheckoutScript(rules: List<BranchRule>, identities: List<Identity>): String {
        val ruleLines = rules.mapIndexed { index, rule ->
            val identity = identities.find { it.id == rule.identityId }
            if (identity == null || !identity.enable) return@mapIndexed null
            val regex = patternToRegex(rule.branchPattern)
            val userName = identity.userName
            val userEmail = identity.userEmail
            """
# Rule ${index + 1}: ${rule.branchPattern} -> $userName <$userEmail>
if echo "${'$'}new_branch" | grep -E "$regex" > /dev/null 2>&1; then
    git config --local user.name "$userName"
    git config --local user.email "$userEmail"
    echo "Git Juggler: 切换到身份 '$userName' <$userEmail>'"
    exit 0
fi
""".trimIndent()
        }.filterNotNull()

        val ruleBlock = if (ruleLines.isEmpty()) {
            """
# 没有匹配的分支规则
echo "Git Juggler: 未配置分支规则，使用默认身份"
""".trimIndent()
        } else {
            ruleLines.joinToString("\n\n")
        }

        return """
#!/bin/sh
# Git Juggler 自动生成的 post-checkout 钩子
# 在切换分支后立即设置提交人身份
# 生成时间: ${LocalDateTime.now()}

# 获取新切换到的分支名
new_branch=${'$'}(git symbolic-ref --short HEAD 2>/dev/null)
if [ -z "${'$'}new_branch" ]; then
    echo "Git Juggler: 当前不在分支上，跳过身份切换"
    exit 0
fi

echo "Git Juggler: 切换到分支: ${'$'}new_branch"

$ruleBlock

# 未匹配任何规则，清除本地配置以使用全局身份
git config --local --unset user.name 2>/dev/null
git config --local --unset user.email 2>/dev/null
echo "Git Juggler: 未匹配到规则，恢复全局身份"
exit 0
""".trimIndent()
    }

    private fun patternToRegex(pattern: String): String {
        val parts = pattern.split("|").map { it.trim() }
        val regexParts = parts.map { part ->
            "^" + part.replace("*", ".*") + "$"
        }
        return if (regexParts.size == 1) {
            regexParts.first()
        } else {
            "(" + regexParts.joinToString("|") + ")"
        }
    }

    actual suspend fun isHookInstalled(repoPath: String): Boolean = withContext(Dispatchers.IO) {
        val resolvedPath = if (repoPath.startsWith("~")) {
            System.getProperty("user.home") + repoPath.substring(1)
        } else {
            repoPath
        }
        val preCommitFile = File(resolvedPath, ".git/hooks/pre-commit")
        if (!preCommitFile.exists()) return@withContext false
        return@withContext preCommitFile.readText().contains("Git Juggler")
    }

    actual suspend fun uninstallHook(repoPath: String): Boolean = withContext(Dispatchers.IO) {
        val resolvedPath = if (repoPath.startsWith("~")) {
            System.getProperty("user.home") + repoPath.substring(1)
        } else {
            repoPath
        }
        val preCommitFile = File(resolvedPath, ".git/hooks/pre-commit")
        val postCheckoutFile = File(resolvedPath, ".git/hooks/post-checkout")
        var deleted = false
        if (preCommitFile.exists()) {
            deleted = preCommitFile.delete()
        }
        if (postCheckoutFile.exists()) {
            postCheckoutFile.delete()
        }
        return@withContext deleted
    }
}