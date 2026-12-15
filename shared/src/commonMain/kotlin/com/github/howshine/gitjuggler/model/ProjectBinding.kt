package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

@Serializable
data class ProjectBinding(
    val repoPath: String,
    val branches: List<BranchRule> = emptyList(),
    val guardMode: GuardMode = GuardMode.BLOCK,
    val identityMode: IdentityMode = IdentityMode.HOOK,
)
