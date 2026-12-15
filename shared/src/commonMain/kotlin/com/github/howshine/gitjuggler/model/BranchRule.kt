package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 分支规则 (Branch Rule)
 *
 * 定义特定分支的提交身份配置。
 *
 */
@Serializable
data class BranchRule(
    val id: String,
    val branchName: String,
    val identityId: String? = null,
)
