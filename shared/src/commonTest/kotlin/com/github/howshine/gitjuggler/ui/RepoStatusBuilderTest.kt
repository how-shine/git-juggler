package com.github.howshine.gitjuggler.ui

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding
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
    ) = RepoSnapshot(
        valid = true,
        currentBranch = branch,
        actualName = name,
        actualEmail = email,
        remoteHost = "github.com",
    )

    private val installed = HookInspection(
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
        val status = buildRepoStatus(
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
        val status = buildRepoStatus(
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
        val status = buildRepoStatus(
            binding(),
            listOf(work),
            snapshot(),
            installed.copy(postCheckoutInstalled = false),
        )
        assertEquals(RepoHealth.HOOK_MISSING, status.health)
    }

    @Test
    fun guardOffOnlyRequiresPostCheckout() {
        val status = buildRepoStatus(
            binding(guardMode = GuardMode.OFF),
            listOf(work),
            snapshot(),
            installed.copy(prePushInstalled = false),
        )
        assertEquals(RepoHealth.OK, status.health)
    }
}
