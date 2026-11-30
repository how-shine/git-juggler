package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding

/**
 * 分支规则解析。
 *
 * UI 计算"期望身份"、安装钩子时立即应用身份，都走这一份逻辑，
 * 避免界面上显示的和实际写入的不一致。
 */
object RuleResolver {

    /**
     * 返回当前分支在绑定里对应的、启用中的身份；没有规则或身份不可用时返回 null。
     *
     * 精确分支名优先，其次按声明顺序匹配通配符规则（例如以 `feature/` 开头的分支、`release-?`）。
     */
    fun resolve(binding: ProjectBinding, identities: List<Identity>, branch: String?): Identity? {
        if (branch.isNullOrBlank()) return null
        val rule = binding.branches.firstOrNull { it.branchName == branch }
            ?: binding.branches.firstOrNull { matches(it.branchName, branch) }
            ?: return null
        return identities.firstOrNull { it.id == rule.identityId && it.enable }
    }

    /**
     * 分支通配符匹配。
     *
     * 只支持 `*`（任意长度）和 `?`（单个字符）——Git 分支名本身不允许这两个字符，
     * 因此不会和真实分支名冲突。
     */
    fun matches(pattern: String, branch: String): Boolean {
        if (pattern == branch) return true
        if ('*' !in pattern && '?' !in pattern) return false

        val regex = buildString {
            append('^')
            pattern.forEach { char ->
                when (char) {
                    '*' -> append(".*")
                    '?' -> append('.')
                    else -> append(Regex.escape(char.toString()))
                }
            }
            append('$')
        }
        return Regex(regex).matches(branch)
    }
}
