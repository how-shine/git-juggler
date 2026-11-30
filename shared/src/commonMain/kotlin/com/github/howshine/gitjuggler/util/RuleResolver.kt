package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding

/**
 * 分支规则解析。
 *
 * UI 计算"期望身份"、安装钩子时立即应用身份，都走这一份逻辑，
 * 避免界面上显示的和实际写入的不一致。
 *
 * 分支名精确匹配；不支持通配符，保持配置简单、可预测。
 */
object RuleResolver {

    /** 返回当前分支在绑定里对应的、启用中的身份；没有规则或身份不可用时返回 null。 */
    fun resolve(binding: ProjectBinding, identities: List<Identity>, branch: String?): Identity? {
        if (branch.isNullOrBlank()) return null
        val rule = binding.branches.firstOrNull { it.branchName == branch } ?: return null
        return identities.firstOrNull { it.id == rule.identityId && it.enable }
    }
}
