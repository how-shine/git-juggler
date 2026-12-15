package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

@Serializable
data class ProjectBinding(
    val repoPath: String,
    val branches: List<BranchRule> = emptyList(),
    val guardMode: GuardMode = GuardMode.BLOCK,
    val identityMode: IdentityMode = IdentityMode.HOOK,
    /** 未匹配任何分支规则/远端规则时使用的兜底身份；null 表示回退原有 local / 全局身份。 */
    val fallbackIdentityId: String? = null,
    /** 远端 URL 规则；仅 [IdentityMode.INCLUDE_IF] 生效，优先级高于兜底身份、低于分支规则。 */
    val remoteRules: List<RemoteUrlRule> = emptyList(),
)

/** 项目是否配置了任何身份规则（分支规则、兜底身份或远端规则）。 */
fun ProjectBinding.hasIdentityConfig(): Boolean =
    branches.isNotEmpty() || fallbackIdentityId != null || remoteRules.isNotEmpty()
