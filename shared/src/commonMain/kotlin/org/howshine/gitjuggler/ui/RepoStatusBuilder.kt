package org.howshine.gitjuggler.ui

import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.Identity
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.RepoStatus
import org.howshine.gitjuggler.model.hasIdentityConfig
import org.howshine.gitjuggler.util.HookInspection
import org.howshine.gitjuggler.util.HookScripts
import org.howshine.gitjuggler.util.RepoSnapshot
import org.howshine.gitjuggler.util.RuleResolver

internal fun buildRepoStatus(
    binding: ProjectBinding,
    identities: List<Identity>,
    snapshot: RepoSnapshot,
    hooks: HookInspection,
): RepoStatus {
    val expected = RuleResolver.resolve(binding, identities, snapshot.currentBranch)
    val currentRule =
        snapshot.currentBranch?.let { branch ->
            binding.branches.firstOrNull { it.branchName == branch }
        }
    val fallbackBroken =
        currentRule == null &&
            RuleResolver.fallbackBroken(binding, identities)
    val ruleBroken = (currentRule != null && expected == null) || fallbackBroken
    val guardEnabled = binding.guardMode != GuardMode.OFF
    val hooksOk =
        hooks.postCheckoutInstalled &&
            hooks.version == HookScripts.VERSION &&
            (!guardEnabled || hooks.prePushInstalled)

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
        identityLayers = snapshot.identityLayers,
        remoteUrls = snapshot.remoteUrls,
        managedByJuggler = snapshot.managedByJuggler,
        guardMode = binding.guardMode,
        hasRules = binding.hasIdentityConfig(),
        ruleBroken = ruleBroken,
        hooksOk = hooksOk,
        error = snapshot.error,
        remoteProtocol = snapshot.remoteProtocol,
        remoteName = snapshot.remoteName,
    )
}
