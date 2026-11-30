package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RuleResolverTest {

    private val work = Identity(id = "work", name = "工作", userName = "Work", userEmail = "work@test")
    private val personal = Identity(id = "personal", name = "个人", userName = "Personal", userEmail = "personal@test")

    @Test
    fun exactBranchReturnsBoundIdentity() {
        val binding = ProjectBinding(
            repoPath = "/repo",
            branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = work.id))
        )

        assertEquals(work, RuleResolver.resolve(binding, listOf(work, personal), "master"))
    }

    @Test
    fun otherBranchHasNoRule() {
        val binding = ProjectBinding(
            repoPath = "/repo",
            branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = work.id))
        )

        assertNull(RuleResolver.resolve(binding, listOf(work, personal), "develop"))
    }

    @Test
    fun branchNamesAreNotTreatedAsPatterns() {
        val binding = ProjectBinding(
            repoPath = "/repo",
            branches = listOf(BranchRule(id = "r1", branchName = "feature/*", identityId = work.id))
        )

        assertNull(RuleResolver.resolve(binding, listOf(work), "feature/login"))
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
