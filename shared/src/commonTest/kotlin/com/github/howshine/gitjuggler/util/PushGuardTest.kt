package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Identity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PushGuardTest {
    private val work = Identity(id = "work", name = "工作", userName = "Work User", userEmail = "work@test")
    private val personal = Identity(id = "personal", name = "个人", userName = "Personal", userEmail = "personal@test")
    private val identities = listOf(work, personal)

    private fun commit(
        hash: String = "abc1234",
        authorName: String = "Work User",
        authorEmail: String = "work@test",
        committerName: String = authorName,
        committerEmail: String = authorEmail,
    ) = CommitIdentity(hash, authorName, authorEmail, committerName, committerEmail)

    @Test
    fun correctIdentityPasses() {
        val result = PushGuard.evaluate(listOf(commit()), work, identities)
        assertTrue(result.hasRule)
        assertEquals(1, result.checkedCount)
        assertTrue(result.violations.isEmpty())
    }

    @Test
    fun wrongKnownEmailIsViolation() {
        val result =
            PushGuard.evaluate(
                listOf(commit(authorEmail = "personal@test")),
                work,
                identities,
            )
        assertEquals(1, result.violations.size)
        assertEquals(
            listOf(PushGuardViolationKind.AUTHOR, PushGuardViolationKind.COMMITTER),
            result.violations.single().kinds,
        )
    }

    @Test
    fun unknownEmailIsSkipped() {
        val result =
            PushGuard.evaluate(
                listOf(commit(authorName = "Colleague", authorEmail = "colleague@test")),
                work,
                identities,
            )
        assertTrue(result.violations.isEmpty())
        assertTrue(result.nameWarnings.isEmpty())
    }

    @Test
    fun nameMismatchIsOnlyAWarning() {
        val result =
            PushGuard.evaluate(
                listOf(commit(authorName = "Someone Else")),
                work,
                identities,
            )
        assertTrue(result.violations.isEmpty())
        assertEquals(1, result.nameWarnings.size)
    }

    @Test
    fun noRuleSkipsChecks() {
        val result = PushGuard.evaluate(listOf(commit(authorEmail = "personal@test")), null, identities)
        assertFalse(result.hasRule)
        assertTrue(result.violations.isEmpty())
    }

    @Test
    fun authorCanMatchWhileCommitterDoesNot() {
        val result =
            PushGuard.evaluate(
                listOf(commit(committerEmail = "personal@test", committerName = "Personal")),
                work,
                identities,
            )
        assertEquals(listOf(PushGuardViolationKind.COMMITTER), result.violations.single().kinds)
    }
}
