package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding

/**
 * 分支规则解析。
 * UI 计算"期望身份"、安装钩子时立即应用身份，都走这一份逻辑，
 * 避免界面上显示的和实际写入的不一致。
 * 优先级：
 * 1. 精确分支规则；规则存在但身份不可用时视为失效，不回退；
 * 2. 项目兜底身份；
 * 3. 都没有时返回 null（由调用方回退仓库原有 local / 全局身份）。
 * 分支名精确匹配；不支持通配符，保持配置简单、可预测。
 */
object RuleResolver {
    /** 返回当前分支在绑定里对应的、启用中的身份；没有规则或身份不可用时返回 null。 */
    fun resolve(
        binding: ProjectBinding,
        identities: List<Identity>,
        branch: String?,
    ): Identity? {
        if (branch.isNullOrBlank()) return null
        val rule = binding.branches.firstOrNull { it.branchName == branch }
        if (rule != null) {
            return identities.firstOrNull { it.id == rule.identityId && it.enable }
        }
        return resolveFallback(binding, identities)
    }

    /** 项目兜底身份；未配置或不可用时返回 null。 */
    fun resolveFallback(
        binding: ProjectBinding,
        identities: List<Identity>,
    ): Identity? {
        val id = binding.fallbackIdentityId ?: return null
        return identities.firstOrNull { it.id == id && it.enable }
    }

    /** 配置了兜底身份，但它引用的身份已删除或已禁用。 */
    fun fallbackBroken(
        binding: ProjectBinding,
        identities: List<Identity>,
    ): Boolean = binding.fallbackIdentityId != null && resolveFallback(binding, identities) == null
}
