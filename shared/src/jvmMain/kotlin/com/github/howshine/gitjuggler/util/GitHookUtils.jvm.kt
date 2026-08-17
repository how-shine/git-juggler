package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.time.LocalDateTime

/**
 * Git Hook 生成服务
 * 根据分支规则生成 pre-commit 钩子，实现分支级身份自动切换
 */
actual object GitHookUtils {

    /**
     * 为指定仓库安装/更新 pre-commit 钩子
     *
     * @param repoPath 仓库绝对路径
     * @param settings 当前配置（包含 branchRules 和 identities）
     * @return 是否成功
     */
    actual suspend fun installHook(repoPath: String, settings: Settings): Boolean {
        return withContext(Dispatchers.IO) {
            val gitDir = File(repoPath, ".git")
            if (!gitDir.exists() || !gitDir.isDirectory) {
                println("[GitHook] 错误：不是有效的 Git 仓库: $repoPath")
                return@withContext false
            }

            val hooksDir = File(gitDir, "hooks")
            if (!hooksDir.exists()) {
                hooksDir.mkdirs()
            }

            // 获取该仓库适用的分支规则
            val applicableRules = settings.branchRules.filter { rule ->
                rule.repoPath == null || rule.repoPath == repoPath
            }

            if (applicableRules.isEmpty()) {
                println("[GitHook] 警告：该仓库没有关联的分支规则，钩子将不会做任何切换")
                // 仍然生成钩子，但只包含一个提示或空操作
            }

            // 构建钩子脚本内容
            val scriptContent = generateHookScript(applicableRules, settings.identities)

            // 写入钩子文件
            val hookFile = File(hooksDir, "pre-commit")
            hookFile.writeText(scriptContent)

            // 设置可执行权限（Unix/Linux/macOS）
            try {
                val path = hookFile.toPath()
                val permissions = Files.getPosixFilePermissions(path)
                permissions.add(PosixFilePermission.OWNER_EXECUTE)
                permissions.add(PosixFilePermission.GROUP_EXECUTE)
                permissions.add(PosixFilePermission.OTHERS_EXECUTE)
                Files.setPosixFilePermissions(path, permissions)
            } catch (e: Exception) {
                // Windows 不支持 POSIX 权限，忽略异常
                println("[GitHook] 警告：无法设置可执行权限（可能为 Windows 系统）")
            }

            println("[GitHook] 钩子已安装至: ${hookFile.absolutePath}")

            return@withContext true
        }

    }

    /**
     * 生成钩子脚本内容
     */
    private fun generateHookScript(rules: List<BranchRule>, identities: List<Identity>): String {
        // 构建规则匹配分支（按顺序）
        val ruleLines = rules.mapIndexed { index, rule ->
            val identity = identities.find { it.id == rule.identityId }
            if (identity == null || !identity.enable) {
                return@mapIndexed null
            }
            val pattern = rule.branchPattern
            val userName = identity.userName
            val userEmail = identity.userEmail
            """
            # Rule ${index + 1}: $pattern -> $userName <$userEmail>
            if echo "${'$'}branch" | grep -E "^$pattern$" > /dev/null 2>&1; then
                export GIT_AUTHOR_NAME="$userName"
                export GIT_AUTHOR_EMAIL="$userEmail"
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

        return $$"""
        #!/usr/bin/env bash
        # Git Juggler 自动生成的 pre-commit 钩子
        # 根据分支自动切换提交人身份
        # 生成时间: $${LocalDateTime.now()}

        # 获取当前分支名
        branch=$(git symbolic-ref --short HEAD 2>/dev/null)
        if [ -z "$branch" ]; then
            # 如果无法获取分支名（如 detached HEAD），不进行切换
            echo "Git Juggler: 当前不在分支上，跳过身份切换"
            exit 0
        fi

        echo "Git Juggler: 当前分支: $branch"

        $$ruleBlock

        # 未匹配任何规则，不修改环境变量
        echo "Git Juggler: 未匹配到规则，保留原身份配置"

        exit 0
    """.trimIndent()
    }

    /**
     * 检查指定仓库是否已安装 Git Juggler 钩子
     * 判断依据：文件存在且包含 "Git Juggler" 标识
     */
    actual suspend fun isHookInstalled(repoPath: String): Boolean {
        return withContext(Dispatchers.IO) {
            val hookFile = File(repoPath, ".git/hooks/pre-commit")
            return@withContext hookFile.exists() && hookFile.readText().contains("Git Juggler")
        }
    }

    /**
     * 卸载钩子（删除 pre-commit 文件）
     */
    actual suspend fun uninstallHook(repoPath: String): Boolean {
        return withContext(Dispatchers.IO) {
            val hookFile = File(repoPath, ".git/hooks/pre-commit")
            return@withContext hookFile.exists() && hookFile.delete()
        }
    }
}