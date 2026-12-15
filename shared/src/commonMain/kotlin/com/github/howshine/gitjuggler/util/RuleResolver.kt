package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding

/**
 * 分支 / 远端规则解析。
 *
 * UI 计算"期望身份"、安装钩子时立即应用身份，都走这一份逻辑，
 * 避免界面上显示的和实际写入的不一致。
 *
 * 优先级：
 * 1. 精确分支规则；规则存在但身份不可用时视为失效，不回退；
 * 2. 远端 URL 规则（仅原生 includeIf 模式写入；多条同时匹配时列表中靠后的生效）；
 * 3. 项目兜底身份；
 * 4. 都没有时返回 null（由调用方回退仓库原有 local / 全局身份）。
 *
 * 分支名精确匹配；不支持通配符，保持配置简单、可预测。
 */
object RuleResolver {
    /** 返回当前分支在绑定里对应的、启用中的身份；没有规则或身份不可用时返回 null。 */
    fun resolve(
        binding: ProjectBinding,
        identities: List<Identity>,
        branch: String?,
        remoteUrls: List<String> = emptyList(),
    ): Identity? {
        if (branch.isNullOrBlank()) return null
        val rule = binding.branches.firstOrNull { it.branchName == branch }
        if (rule != null) {
            return identities.firstOrNull { it.id == rule.identityId && it.enable }
        }
        resolveRemote(binding, identities, remoteUrls)?.let { return it }
        return resolveFallback(binding, identities)
    }

    /** 匹配远端 URL 规则；多条同时匹配时靠后的覆盖靠前，与 local includeIf 块顺序一致。 */
    fun resolveRemote(
        binding: ProjectBinding,
        identities: List<Identity>,
        remoteUrls: List<String>,
    ): Identity? {
        if (remoteUrls.isEmpty()) return null
        var matched: Identity? = null
        binding.remoteRules.forEach { rule ->
            if (rule.urlPattern.isNotBlank() && matchesAny(rule.urlPattern, remoteUrls)) {
                val identity = identities.firstOrNull { it.id == rule.identityId && it.enable }
                if (identity != null) matched = identity
            }
        }
        return matched
    }

    /** 最后一条匹配的远端规则引用了已删除或已禁用的身份。 */
    fun remoteRuleBroken(
        binding: ProjectBinding,
        identities: List<Identity>,
        remoteUrls: List<String>,
    ): Boolean {
        if (remoteUrls.isEmpty()) return false
        val lastMatching =
            binding.remoteRules.lastOrNull {
                it.urlPattern.isNotBlank() && matchesAny(it.urlPattern, remoteUrls)
            } ?: return false
        return identities.none { it.id == lastMatching.identityId && it.enable }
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

    private fun matchesAny(
        pattern: String,
        urls: List<String>,
    ): Boolean = urls.any { UrlPatternMatcher.matches(pattern, it) }
}
