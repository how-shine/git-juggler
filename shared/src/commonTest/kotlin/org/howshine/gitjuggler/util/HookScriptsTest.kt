package org.howshine.gitjuggler.util

import org.howshine.gitjuggler.model.BranchRule
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.Identity
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class HookScriptsTest {
    private val work =
        Identity(
            id = "work",
            name = "工作",
            userName = "Zhang San",
            userEmail = "zs@company.com",
        )
    private val personal =
        Identity(
            id = "personal",
            name = "个人",
            userName = "Li Si",
            userEmail = "ls@home.com",
        )

    private fun hook(
        rules: List<BranchRule>,
        identities: List<Identity> = listOf(work, personal),
    ) = HookScripts.identityHook("pre-commit", rules, identities, "2026-10-18T00:00:00")

    @Test
    fun containsManagedMarkerAndBranchRules() {
        val script = hook(listOf(BranchRule("r1", "master", work.id)))

        assertContains(script, HookScripts.MARKER)
        assertContains(script, "# ${HookScripts.MARKER} v${HookScripts.VERSION}")
        assertContains(script, "'master')")
        assertContains(script, "__gj_set 'Zhang San' 'zs@company.com'")
    }

    @Test
    fun brokenRulesEmitWarningWithoutUsingDefaultOrOriginal() {
        val disabled = personal.copy(enable = false)
        val script =
            HookScripts.identityHook(
                "post-checkout",
                listOf(
                    BranchRule("r1", "master", disabled.id),
                    BranchRule("r2", "dev", "missing"),
                ),
                listOf(disabled, work),
                "2026-10-21T00:00:00",
                fallback = work,
            )

        assertContains(script, "'master')")
        assertContains(script, "'dev')")
        assertContains(script, "identity not changed. Open Git Juggler and choose a valid identity.")
        assertFalse(Regex("'master'\\)\\s+if __gj_set").containsMatchIn(script))
        assertFalse(Regex("'dev'\\)\\s+if __gj_set").containsMatchIn(script))
    }

    @Test
    fun brokenDefaultEmitsWarningWithoutRestoringOriginalIdentity() {
        val script =
            HookScripts.identityHook(
                "post-checkout",
                listOf(BranchRule("r1", "master", work.id)),
                listOf(work),
                "2026-10-21T00:00:00",
                fallback = null,
                fallbackBroken = true,
            )

        assertContains(script, "repository default identity is missing or disabled; identity not changed.")
        assertFalse(script.contains("git-juggler.original.userName"))
    }

    @Test
    fun duplicateBranchNamesKeepFirstRule() {
        val script =
            hook(
                listOf(
                    BranchRule("r1", "master", work.id),
                    BranchRule("r2", "master", personal.id),
                ),
            )

        assertEquals(1, script.split("'master')").size - 1)
    }

    @Test
    fun singleQuotesAreEscaped() {
        assertEquals("'O'\\''Brien'", HookScripts.shellSingleQuote("O'Brien"))
        assertEquals("'\$HOME'", HookScripts.shellSingleQuote("\$HOME"))
    }

    @Test
    fun identityValuesCannotEscapeTheQuotes() {
        val tricky =
            Identity(
                id = "tricky",
                name = "tricky",
                userName = "O'Brien \$(rm -rf ~) \"q\" `id`",
                userEmail = "a'b@example.com",
            )
        val script = hook(listOf(BranchRule("r1", "master", tricky.id)), identities = listOf(tricky))

        assertContains(script, "__gj_set 'O'\\''Brien \$(rm -rf ~) \"q\" `id`' 'a'\\''b@example.com'")
    }

    @Test
    fun newlinesInIdentityAreRemoved() {
        val multiline = work.copy(userName = "Line1\nLine2")
        val script = hook(listOf(BranchRule("r1", "master", multiline.id)), identities = listOf(multiline))

        assertContains(script, "'Line1Line2'")
        assertFalse(script.contains("Line1\nLine2"))
    }

    @Test
    fun chainsBackupHookAndSupportsWorktreeScope() {
        val script = hook(listOf(BranchRule("r1", "master", work.id)))

        assertContains(script, HookScripts.BACKUP_SUFFIX)
        assertContains(script, "exit \$GJ_STATUS")
        assertContains(script, "git rev-parse --git-path hooks")
        assertContains(script, "extensions.worktreeConfig")
        assertContains(script, "--worktree")
    }

    @Test
    fun prePushHookContainsRulesAndKnownEmails() {
        val script =
            HookScripts.prePushHook(
                listOf(BranchRule("r1", "master", work.id)),
                listOf(work, personal),
                "2026-10-21T00:00:00",
                GuardMode.BLOCK,
            )

        assertContains(script, "# ${HookScripts.MARKER} v${HookScripts.VERSION}")
        assertContains(script, "GJ_GUARD_MODE='BLOCK'")
        assertContains(script, "'master')")
        assertContains(script, "'zs@company.com'|'ls@home.com'")
        assertContains(script, "refs/tags/*")
        assertContains(script, "git push --no-verify")
    }

    @Test
    fun prePushHookSupportsWarnMode() {
        val script =
            HookScripts.prePushHook(
                listOf(BranchRule("r1", "master", work.id)),
                listOf(work),
                "2026-10-21T00:00:00",
                GuardMode.WARN,
            )

        assertContains(script, "GJ_GUARD_MODE='WARN'")
    }

    @Test
    fun prePushHookReportsBrokenRuleInsteadOfUsingDefault() {
        val script =
            HookScripts.prePushHook(
                listOf(BranchRule("r1", "master", "missing")),
                listOf(work, personal),
                "2026-10-21T00:00:00",
                GuardMode.BLOCK,
                fallback = personal,
            )

        assertContains(script, "'master')")
        assertContains(script, "push guard cannot verify. Fix the rule in Git Juggler.")
        assertContains(script, "return 2")
        assertFalse(Regex("'master'\\)\\s+GJ_EXPECT_EMAIL").containsMatchIn(script))
        assertContains(script, "cannot verify push because the branch rule or repository default identity is missing or disabled.")
        assertContains(script, "push blocked.")
    }

    @Test
    fun prePushHookReportsBrokenDefaultInsteadOfNoRule() {
        val script =
            HookScripts.prePushHook(
                listOf(BranchRule("r1", "master", work.id)),
                listOf(work),
                "2026-10-21T00:00:00",
                GuardMode.WARN,
                fallback = null,
                fallbackBroken = true,
            )

        assertContains(script, "repository default identity is missing or disabled; push guard cannot verify.")
        assertContains(script, "return 2")
    }

    @Test
    fun postCheckoutOnlyRunsOnBranchCheckout() {
        val script =
            HookScripts.identityHook(
                "post-checkout",
                listOf(BranchRule("r1", "master", work.id)),
                listOf(work),
                "2026-10-21T00:00:00",
            )

        assertContains(script, "if [ \"\$3\" != \"1\" ]; then")
    }

    @Test
    fun identityFallbackIsEmittedInDefaultCase() {
        val script =
            HookScripts.identityHook(
                "post-checkout",
                listOf(BranchRule("r1", "master", work.id)),
                listOf(work, personal),
                "2026-10-21T00:00:00",
                fallback = personal,
            )

        assertContains(script, "__gj_set 'Li Si' 'ls@home.com'")
        assertContains(script, "identity applied for repository default identity")
    }

    @Test
    fun prePushFallbackIsEmittedInDefaultCase() {
        val script =
            HookScripts.prePushHook(
                listOf(BranchRule("r1", "master", work.id)),
                listOf(work, personal),
                "2026-10-21T00:00:00",
                GuardMode.BLOCK,
                fallback = personal,
            )

        assertContains(script, "GJ_EXPECT_EMAIL='ls@home.com'")
        assertContains(script, "GJ_EXPECT_NAME='Li Si'")
    }
}
