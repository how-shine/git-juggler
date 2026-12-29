package org.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

@Serializable
data class ProjectBinding(
    val repoPath: String,
    val branches: List<BranchRule> = emptyList(),
    val guardMode: GuardMode = GuardMode.BLOCK,
    /** 未匹配任何分支规则时使用的兜底身份；null 表示使用仓库原有 local 或全局身份。 */
    val fallbackIdentityId: String? = null,
    /** 可选的仓库级 HTTPS 推送账号；非 null 时写入仓库本地 credential.https://<host>.username。 */
    val pushCredential: PushCredential? = null,
)

/** 项目是否配置了任何身份规则（分支规则或兜底身份）。 */
fun ProjectBinding.hasIdentityConfig(): Boolean = branches.isNotEmpty() || fallbackIdentityId != null
