package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.Identity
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
    fun skipsDisabledAndMissingIdentities() {
        val disabled = personal.copy(enable = false)
        val script =
            hook(
                listOf(
                    BranchRule("r1", "master", disabled.id),
                    BranchRule("r2", "dev", "missing"),
                ),
                identities = listOf(disabled, work),
            )

        assertFalse(script.contains("'master')"))
        assertFalse(script.contains("'dev')"))
        // 未命中规则时仍需兜底
        assertContains(script, "git-juggler.original.userName")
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
    fun prePushHookSkipsRulesWithMissingIdentity() {
        val script =
            HookScripts.prePushHook(
                listOf(BranchRule("r1", "master", "missing")),
                listOf(work),
                "2026-10-21T00:00:00",
                GuardMode.BLOCK,
            )

        assertFalse(script.contains("'master')"))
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
        assertContains(script, "identity applied for fallback identity")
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
