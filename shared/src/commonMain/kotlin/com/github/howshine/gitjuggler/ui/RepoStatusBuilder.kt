package com.github.howshine.gitjuggler.ui

import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.IdentityMode
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RepoStatus
import com.github.howshine.gitjuggler.util.GitHookUtils
import com.github.howshine.gitjuggler.util.HookInspection
import com.github.howshine.gitjuggler.util.HookScripts
import com.github.howshine.gitjuggler.util.RepoSnapshot
import com.github.howshine.gitjuggler.util.RuleResolver

internal fun buildRepoStatus(
    binding: ProjectBinding,
    identities: List<Identity>,
    snapshot: RepoSnapshot,
    hooks: HookInspection,
): RepoStatus {
    val expected = RuleResolver.resolve(binding, identities, snapshot.currentBranch)
    val currentRule = snapshot.currentBranch?.let { branch ->
        binding.branches.firstOrNull { it.branchName == branch }
    }
    val fallbackBroken = currentRule == null && RuleResolver.fallbackBroken(binding, identities)
    val ruleBroken = (currentRule != null && expected == null) || fallbackBroken
    val guardEnabled = binding.guardMode != GuardMode.OFF
    val hooksOk = if (binding.identityMode == IdentityMode.INCLUDE_IF) {
        hooks.includeIfInstalled &&
            (!guardEnabled || (hooks.prePushInstalled && hooks.version == HookScripts.VERSION))
    } else {
        hooks.postCheckoutInstalled &&
            hooks.version == HookScripts.VERSION &&
            (!guardEnabled || hooks.prePushInstalled)
    }

    return RepoStatus(
        repoPath = binding.repoPath,
        valid = snapshot.valid,
        currentBranch = snapshot.currentBranch,
        remoteHost = snapshot.remoteHost,
        expectedIdentity = expected,
        actualName = snapshot.actualName,
        actualEmail = snapshot.actualEmail,
        postCheckoutInstalled = hooks.postCheckoutInstalled,
        prePushInstalled = hooks.prePushInstalled,
        hookVersion = hooks.version,
        hooksDir = snapshot.hooksDir,
        gitVersion = snapshot.gitVersion,
        identityMode = binding.identityMode,
        includeIfInstalled = hooks.includeIfInstalled,
        identityLayers = snapshot.identityLayers,
        managedByJuggler = snapshot.managedByJuggler,
        guardMode = binding.guardMode,
        hasRules = binding.branches.isNotEmpty() || binding.fallbackIdentityId != null,
        ruleBroken = ruleBroken,
        hooksOk = hooksOk,
        error = snapshot.error,
    )
}
