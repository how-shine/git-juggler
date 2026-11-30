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

    private val work = Identity(id = "work", name = "工作", userName = "Work", userEmail = "work@test")
    private val personal = Identity(id = "personal", name = "个人", userName = "Personal", userEmail = "personal@test")

    @Test
    fun wildcardMatching() {
        assertTrue(RuleResolver.matches("feature/*", "feature/login"))
        assertTrue(RuleResolver.matches("feature/*", "feature/a/b"))
        assertFalse(RuleResolver.matches("feature/*", "feature"))
        assertTrue(RuleResolver.matches("release-?", "release-1"))
        assertFalse(RuleResolver.matches("release-?", "release-10"))
        assertTrue(RuleResolver.matches("master", "master"))
        assertFalse(RuleResolver.matches("master", "main"))
    }

    @Test
    fun exactBranchWinsOverWildcard() {
        val binding = ProjectBinding(
            repoPath = "/repo",
            branches = listOf(
                BranchRule(id = "pattern", branchName = "feature/*", identityId = personal.id),
                BranchRule(id = "exact", branchName = "feature/login", identityId = work.id),
            )
        )

        assertEquals(work, RuleResolver.resolve(binding, listOf(work, personal), "feature/login"))
    }

    @Test
    fun wildcardIsUsedWhenNoExactRule() {
        val binding = ProjectBinding(
            repoPath = "/repo",
            branches = listOf(BranchRule(id = "pattern", branchName = "feature/*", identityId = personal.id))
        )

        assertEquals(personal, RuleResolver.resolve(binding, listOf(work, personal), "feature/login"))
        assertNull(RuleResolver.resolve(binding, listOf(work, personal), "bugfix/login"))
    }

    @Test
    fun disabledIdentityIsIgnored() {
        val binding = ProjectBinding(
            repoPath = "/repo",
            branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = work.id))
        )

        assertNull(RuleResolver.resolve(binding, listOf(work.copy(enable = false)), "master"))
    }
}
