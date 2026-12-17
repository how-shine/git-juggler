package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RuleResolverTest {
    private val work = Identity(id = "work", name = "Work", userName = "Work", userEmail = "work@test")
    private val personal = Identity(id = "personal", name = "Personal", userName = "Personal", userEmail = "personal@test")

    @Test
    fun exactBranchReturnsBoundIdentity() {
        val binding =
            ProjectBinding(
                repoPath = "/repo",
                branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = work.id)),
            )

        assertEquals(work, RuleResolver.resolve(binding, listOf(work, personal), "master"))
    }

    @Test
    fun otherBranchHasNoRule() {
        val binding =
            ProjectBinding(
                repoPath = "/repo",
                branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = work.id)),
            )

        assertNull(RuleResolver.resolve(binding, listOf(work, personal), "develop"))
    }

    @Test
    fun branchNamesAreNotTreatedAsPatterns() {
        val binding =
            ProjectBinding(
                repoPath = "/repo",
                branches = listOf(BranchRule(id = "r1", branchName = "feature/*", identityId = work.id)),
            )

        assertNull(RuleResolver.resolve(binding, listOf(work), "feature/login"))
    }

    @Test
    fun fallbackIdentityUsedWhenNoBranchRule() {
        val binding =
            ProjectBinding(
                repoPath = "/repo",
                branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = work.id)),
                fallbackIdentityId = personal.id,
            )

        assertEquals(personal, RuleResolver.resolve(binding, listOf(work, personal), "develop"))
        assertEquals(work, RuleResolver.resolve(binding, listOf(work, personal), "master"))
    }

    @Test
    fun brokenBranchRuleDoesNotFallBackToFallback() {
        val disabledWork = work.copy(enable = false)
        val binding =
            ProjectBinding(
                repoPath = "/repo",
                branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = work.id)),
                fallbackIdentityId = personal.id,
            )

        assertNull(RuleResolver.resolve(binding, listOf(disabledWork, personal), "master"))
    }

    @Test
    fun fallbackBrokenWhenMissingOrDisabled() {
        val missing = ProjectBinding(repoPath = "/repo", fallbackIdentityId = "missing")
        val disabled = ProjectBinding(repoPath = "/repo", fallbackIdentityId = work.id)

        assertTrue(RuleResolver.fallbackBroken(missing, listOf(work, personal)))
        assertTrue(RuleResolver.fallbackBroken(disabled, listOf(work.copy(enable = false))))
        assertFalse(RuleResolver.fallbackBroken(ProjectBinding("/repo"), listOf(work)))
    }

    @Test
    fun disabledIdentityIsIgnored() {
        val binding =
            ProjectBinding(
                repoPath = "/repo",
                branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = work.id)),
            )

        assertNull(RuleResolver.resolve(binding, listOf(work.copy(enable = false)), "master"))
    }
}
