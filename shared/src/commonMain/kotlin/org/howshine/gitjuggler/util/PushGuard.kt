package org.howshine.gitjuggler.util

import org.howshine.gitjuggler.model.Identity

/** 身份不符的角色。 */
enum class PushGuardViolationKind {
    AUTHOR,
    COMMITTER,
}

/** 一条身份不符的提交，[kinds] 说明是作者、提交者还是两者。 */
data class PushGuardViolation(
    val commit: CommitIdentity,
    val kinds: List<PushGuardViolationKind>,
)

/** 推送守卫的本地预检结果（不实际 push）。 */
data class PushGuardEvaluation(
    val checkedCount: Int,
    /** 目标分支是否有可用规则；没有规则时守卫会跳过。 */
    val hasRule: Boolean,
    val violations: List<PushGuardViolation>,
    /** 邮箱一致但姓名不同，仅提醒。 */
    val nameWarnings: List<CommitIdentity>,
)

/**
 * 推送守卫的纯判定逻辑。
 *
 * 与 `HookScripts.prePushHook` 保持一致：
 * - 只把“已配置身份的邮箱”视为自己；
 * - 作者或提交者出现自己的邮箱但与期望邮箱不同 → 不符；
 * - 同事/上游提交（邮箱不认识）跳过；
 * - 姓名不一致只提醒，不阻止。
 */
object PushGuard {
    fun evaluate(
        commits: List<CommitIdentity>,
        expected: Identity?,
        identities: List<Identity>,
    ): PushGuardEvaluation {
        if (expected == null) {
            return PushGuardEvaluation(
                checkedCount = commits.size,
                hasRule = false,
                violations = emptyList(),
                nameWarnings = emptyList(),
            )
        }

        val knownEmails =
            identities
                .map { it.userEmail.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .toSet()
        val expectedEmail = expected.userEmail.trim().lowercase()
        val expectedName = expected.userName.trim()

        val violations = mutableListOf<PushGuardViolation>()
        val nameWarnings = mutableListOf<CommitIdentity>()

        commits.forEach { commit ->
            val authorEmail = commit.authorEmail.trim().lowercase()
            val committerEmail = commit.committerEmail.trim().lowercase()
            val kinds =
                buildList {
                    if (authorEmail in knownEmails && authorEmail != expectedEmail) {
                        add(PushGuardViolationKind.AUTHOR)
                    }
                    if (committerEmail in knownEmails && committerEmail != expectedEmail) {
                        add(PushGuardViolationKind.COMMITTER)
                    }
                }

            when {
                kinds.isNotEmpty() -> {
                    violations += PushGuardViolation(commit, kinds)
                }

                authorEmail == expectedEmail && commit.authorName.trim() != expectedName -> {
                    nameWarnings += commit
                }
            }
        }

        return PushGuardEvaluation(
            checkedCount = commits.size,
            hasRule = true,
            violations = violations,
            nameWarnings = nameWarnings,
        )
    }
}
