package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RemoteUrlRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RuleResolverTest {
    private val work = Identity(id = "work", name = "工作", userName = "Work", userEmail = "work@test")
    private val personal = Identity(id = "personal", name = "个人", userName = "Personal", userEmail = "personal@test")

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
    fun remoteRuleOverridesFallbackAndLastMatchWins() {
        val binding =
            ProjectBinding(
                repoPath = "/repo",
                fallbackIdentityId = personal.id,
                remoteRules =
                    listOf(
                        RemoteUrlRule(id = "rr1", urlPattern = "git@github.com:org/**", identityId = work.id),
                        RemoteUrlRule(id = "rr2", urlPattern = "git@github.com:org/special/**", identityId = personal.id),
                    ),
            )

        // 两条都匹配：靠后的规则生效
        assertEquals(
            personal,
            RuleResolver.resolve(binding, listOf(work, personal), "feature", listOf("git@github.com:org/special/repo.git")),
        )
        // 只匹配第一条：远端规则覆盖兜底身份
        assertEquals(
            work,
            RuleResolver.resolve(binding, listOf(work, personal), "feature", listOf("git@github.com:org/other.git")),
        )
        // 都不匹配：回退兜底身份
        assertEquals(
            personal,
            RuleResolver.resolve(binding, listOf(work, personal), "feature", listOf("https://gitlab.com/x/y.git")),
        )
    }

    @Test
    fun branchRuleWinsOverRemoteRule() {
        val binding =
            ProjectBinding(
                repoPath = "/repo",
                branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = personal.id)),
                remoteRules = listOf(RemoteUrlRule(id = "rr1", urlPattern = "git@github.com:org/**", identityId = work.id)),
            )
        val urls = listOf("git@github.com:org/repo.git")

        assertEquals(personal, RuleResolver.resolve(binding, listOf(work, personal), "master", urls))
        assertEquals(work, RuleResolver.resolve(binding, listOf(work, personal), "feature", urls))
    }

    @Test
    fun disabledRemoteRuleIsSkippedAndReportedBroken() {
        val disabled = work.copy(enable = false)
        val binding =
            ProjectBinding(
                repoPath = "/repo",
                fallbackIdentityId = personal.id,
                remoteRules = listOf(RemoteUrlRule(id = "rr1", urlPattern = "git@github.com:org/**", identityId = work.id)),
            )
        val urls = listOf("git@github.com:org/repo.git")

        assertEquals(personal, RuleResolver.resolve(binding, listOf(disabled, personal), "feature", urls))
        assertTrue(RuleResolver.remoteRuleBroken(binding, listOf(disabled, personal), urls))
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
