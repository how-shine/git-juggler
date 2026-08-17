package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

@Serializable
data class Settings(
    val identities: List<Identity> = emptyList(),
    val remoteAccounts: List<RemoteAccount> = emptyList(),
    val branchRules: List<BranchRule> = emptyList(),
    val remoteMappings: List<RemoteMapping> = emptyList(),
    val projectBindings: List<ProjectBinding> = emptyList(),
    val preferences: Preferences = Preferences(),
)