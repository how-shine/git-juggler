package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 分支规则 (Branch Rule)
 *
 * 定义特定分支的提交身份配置。
 *
 * 远程认证已移除，由 Git 原生管理（Credential Manager / SSH Agent）。
 */
@Serializable
data class BranchRule(
    val id: String,
    val branchName: String,
    val remoteBranchName: String? = null,
    val identityId: String? = null
)
