package com.github.howshine.gitjuggler.ui

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.ConfigScope
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.IdentityLayer
import com.github.howshine.gitjuggler.model.IdentityMode
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RemoteUrlRule
import com.github.howshine.gitjuggler.model.RepoHealth
import com.github.howshine.gitjuggler.util.HookInspection
import com.github.howshine.gitjuggler.util.HookScripts
import com.github.howshine.gitjuggler.util.RepoSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RepoStatusBuilderTest {
    private val work = Identity(id = "work", name = "工作", userName = "Work User", userEmail = "work@test")
    private val personal = Identity(id = "personal", name = "个人", userName = "Personal", userEmail = "personal@test")

    private fun binding(
        identityId: String? = work.id,
        guardMode: GuardMode = GuardMode.BLOCK,
    ) = ProjectBinding(
        repoPath = "/repo",
        branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = identityId)),
        guardMode = guardMode,
    )

    private fun snapshot(
        branch: String? = "master",
        name: String? = "Work User",
        email: String? = "work@test",
        layers: List<IdentityLayer> = emptyList(),
        managed: Boolean = false,
        remoteUrls: List<String> = emptyList(),
    ) = RepoSnapshot(
        valid = true,
        currentBranch = branch,
        actualName = name,
        actualEmail = email,
        remoteHost = "github.com",
        identityLayers = layers,
        managedByJuggler = managed,
        remoteUrls = remoteUrls,
    )

    private val installed =
        HookInspection(
            postCheckoutInstalled = true,
            prePushInstalled = true,
            version = HookScripts.VERSION,
        )

    @Test
    fun healthyRepoIsOk() {
        val status = buildRepoStatus(binding(), listOf(work, personal), snapshot(), installed)
        assertEquals(RepoHealth.OK, status.health)
        assertFalse(status.ruleBroken)
        assertFalse(status.nameMismatch)
    }

    @Test
    fun emailMismatchIsDrift() {
        val status =
            buildRepoStatus(
                binding(),
                listOf(work, personal),
                snapshot(email = "personal@test"),
                installed,
            )
        assertEquals(RepoHealth.DRIFT, status.health)
        assertTrue(status.hasDrift)
    }

    @Test
    fun nameMismatchAloneIsOnlyAWarning() {
        val status =
            buildRepoStatus(
                binding(),
                listOf(work, personal),
                snapshot(name = "Someone Else"),
                installed,
            )
        assertEquals(RepoHealth.OK, status.health)
        assertFalse(status.hasDrift)
        assertTrue(status.nameMismatch)
    }

    @Test
    fun disabledIdentityMakesRuleBroken() {
        val disabled = work.copy(enable = false)
        val status = buildRepoStatus(binding(), listOf(disabled, personal), snapshot(), installed)
        assertEquals(RepoHealth.BROKEN_RULE, status.health)
        assertTrue(status.ruleBroken)
    }

    @Test
    fun deletedIdentityMakesRuleBroken() {
        val status = buildRepoStatus(binding(), listOf(personal), snapshot(), installed)
        assertEquals(RepoHealth.BROKEN_RULE, status.health)
        assertTrue(status.ruleBroken)
    }

    @Test
    fun branchWithoutRuleIsNoRule() {
        val status = buildRepoStatus(binding(), listOf(work), snapshot(branch = "feature"), installed)
        assertEquals(RepoHealth.NO_RULE, status.health)
        assertFalse(status.ruleBroken)
    }

    @Test
    fun missingHookIsReported() {
        val status =
            buildRepoStatus(
                binding(),
                listOf(work),
                snapshot(),
                installed.copy(postCheckoutInstalled = false),
            )
        assertEquals(RepoHealth.HOOK_MISSING, status.health)
    }

    @Test
    fun guardOffOnlyRequiresPostCheckout() {
        val status =
            buildRepoStatus(
                binding(guardMode = GuardMode.OFF),
                listOf(work),
                snapshot(),
                installed.copy(prePushInstalled = false),
            )
        assertEquals(RepoHealth.OK, status.health)
    }

    @Test
    fun localIdentityIsReportedAndWarnsWhenUnmanaged() {
        val layers =
            listOf(
                IdentityLayer(ConfigScope.GLOBAL, "Global User", "global@test"),
                IdentityLayer(ConfigScope.LOCAL, "Work User", "work@test"),
            )

        val status = buildRepoStatus(binding(), listOf(work), snapshot(layers = layers), installed)

        assertEquals(ConfigScope.LOCAL, status.effectiveScope)
        assertEquals(ConfigScope.LOCAL, status.effectiveEmailScope)
        assertFalse(status.mixedIdentityScopes)
        assertTrue(status.unmanagedLocalIdentity)
    }

    @Test
    fun managedLocalIdentityDoesNotWarn() {
        val layers = listOf(IdentityLayer(ConfigScope.LOCAL, "Work User", "work@test"))

        val status =
            buildRepoStatus(
                binding(),
                listOf(work),
                snapshot(layers = layers, managed = true),
                installed,
            )

        assertEquals(ConfigScope.LOCAL, status.effectiveScope)
        assertFalse(status.unmanagedLocalIdentity)
    }

    @Test
    fun mixedScopesUseEmailLevelForBadge() {
        val layers =
            listOf(
                IdentityLayer(ConfigScope.GLOBAL, null, "work@test"),
                IdentityLayer(ConfigScope.LOCAL, "Work User", null),
            )

        val status = buildRepoStatus(binding(), listOf(work), snapshot(layers = layers), installed)

        assertTrue(status.mixedIdentityScopes)
        assertEquals(ConfigScope.GLOBAL, status.effectiveScope)
        assertEquals(ConfigScope.GLOBAL, status.effectiveEmailScope)
        assertEquals(ConfigScope.LOCAL, status.effectiveNameScope)
    }

    @Test
    fun globalIdentityIsNotTreatedAsUnmanagedLocal() {
        val layers = listOf(IdentityLayer(ConfigScope.GLOBAL, "Work User", "work@test"))

        val status = buildRepoStatus(binding(), listOf(work), snapshot(layers = layers), installed)

        assertEquals(ConfigScope.GLOBAL, status.effectiveScope)
        assertFalse(status.unmanagedLocalIdentity)
    }

    @Test
    fun localIdentityWithoutRulesDoesNotWarn() {
        val layers = listOf(IdentityLayer(ConfigScope.LOCAL, "Repo User", "repo@test"))

        val status =
            buildRepoStatus(
                binding().copy(branches = emptyList()),
                listOf(work),
                snapshot(name = "Repo User", email = "repo@test", layers = layers),
                installed,
            )

        assertFalse(status.unmanagedLocalIdentity)
    }

    private val nativeInstalled =
        HookInspection(
            postCheckoutInstalled = false,
            prePushInstalled = true,
            version = HookScripts.VERSION,
            includeIfInstalled = true,
        )

    @Test
    fun nativeModeIsHealthyWithIncludeIfBlock() {
        val status =
            buildRepoStatus(
                binding().copy(identityMode = IdentityMode.INCLUDE_IF),
                listOf(work),
                snapshot(),
                nativeInstalled,
            )
        assertEquals(RepoHealth.OK, status.health)
        assertTrue(status.includeIfInstalled)
        assertEquals(IdentityMode.INCLUDE_IF, status.identityMode)
    }

    @Test
    fun nativeModeWithoutIncludeIfBlockIsOutOfSync() {
        val status =
            buildRepoStatus(
                binding().copy(identityMode = IdentityMode.INCLUDE_IF),
                listOf(work),
                snapshot(),
                nativeInstalled.copy(includeIfInstalled = false),
            )
        assertEquals(RepoHealth.HOOK_MISSING, status.health)
    }

    @Test
    fun nativeModeWithGuardOffOnlyRequiresIncludeIf() {
        val status =
            buildRepoStatus(
                binding().copy(identityMode = IdentityMode.INCLUDE_IF, guardMode = GuardMode.OFF),
                listOf(work),
                snapshot(),
                nativeInstalled.copy(prePushInstalled = false, version = null),
            )
        assertEquals(RepoHealth.OK, status.health)
    }

    @Test
    fun nativeModeWithGuardOnRequiresPrePush() {
        val status =
            buildRepoStatus(
                binding().copy(identityMode = IdentityMode.INCLUDE_IF),
                listOf(work),
                snapshot(),
                nativeInstalled.copy(prePushInstalled = false),
            )
        assertEquals(RepoHealth.HOOK_MISSING, status.health)
    }

    @Test
    fun fallbackIdentityIsExpectedForUnmatchedBranch() {
        val status =
            buildRepoStatus(
                binding().copy(fallbackIdentityId = personal.id),
                listOf(work, personal),
                snapshot(branch = "feature", name = "Personal", email = "personal@test"),
                installed,
            )
        assertEquals(personal, status.expectedIdentity)
        assertEquals(RepoHealth.OK, status.health)
    }

    @Test
    fun fallbackOnlyProjectStillRequiresSync() {
        val status =
            buildRepoStatus(
                binding().copy(branches = emptyList(), fallbackIdentityId = personal.id),
                listOf(personal),
                snapshot(branch = "feature", name = "Personal", email = "personal@test"),
                installed.copy(postCheckoutInstalled = false),
            )
        assertEquals(RepoHealth.HOOK_MISSING, status.health)
        assertTrue(status.hasRules)
    }

    @Test
    fun brokenFallbackIsReported() {
        val status =
            buildRepoStatus(
                binding().copy(fallbackIdentityId = "missing"),
                listOf(work),
                snapshot(branch = "feature", name = "Someone", email = "someone@test"),
                installed,
            )
        assertEquals(RepoHealth.BROKEN_RULE, status.health)
        assertTrue(status.ruleBroken)
    }

    @Test
    fun remoteRuleIsExpectedOnlyInNativeMode() {
        val urls = listOf("git@github.com:org/repo.git")
        val native =
            binding().copy(
                branches = emptyList(),
                identityMode = IdentityMode.INCLUDE_IF,
                fallbackIdentityId = personal.id,
                remoteRules = listOf(RemoteUrlRule(id = "rr1", urlPattern = "git@github.com:org/**", identityId = work.id)),
            )

        val nativeStatus =
            buildRepoStatus(
                native,
                listOf(work, personal),
                snapshot(branch = "feature", name = "Work User", email = "work@test", remoteUrls = urls),
                nativeInstalled,
            )
        assertEquals(work, nativeStatus.expectedIdentity)
        assertEquals(RepoHealth.OK, nativeStatus.health)

        val hookStatus =
            buildRepoStatus(
                native.copy(identityMode = IdentityMode.HOOK),
                listOf(work, personal),
                snapshot(branch = "feature", name = "Personal", email = "personal@test", remoteUrls = urls),
                installed,
            )
        assertEquals(personal, hookStatus.expectedIdentity)
        assertEquals(RepoHealth.OK, hookStatus.health)
    }

    @Test
    fun brokenRemoteRuleIsReported() {
        val binding =
            binding().copy(
                branches = emptyList(),
                identityMode = IdentityMode.INCLUDE_IF,
                fallbackIdentityId = personal.id,
                remoteRules = listOf(RemoteUrlRule(id = "rr1", urlPattern = "git@github.com:org/**", identityId = "missing")),
            )

        val status =
            buildRepoStatus(
                binding,
                listOf(personal),
                snapshot(
                    branch = "feature",
                    name = "Personal",
                    email = "personal@test",
                    remoteUrls = listOf("git@github.com:org/repo.git"),
                ),
                nativeInstalled,
            )
        assertEquals(RepoHealth.BROKEN_RULE, status.health)
        assertTrue(status.ruleBroken)
    }
}
