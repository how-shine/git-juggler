package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

@Serializable
data class BranchRule(
    val id: String,
    val branchName: String,
    val remoteBranchName: String? = null,
    val identityId: String? = null,
    val remoteAccountId: String? = null
)
