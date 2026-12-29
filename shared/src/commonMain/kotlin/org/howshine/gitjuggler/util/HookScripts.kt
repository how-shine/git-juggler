package org.howshine.gitjuggler.util

import org.howshine.gitjuggler.model.BranchRule
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.Identity

/**
 * 生成 Git Juggler 托管的 Git 钩子脚本。
 *
 * 脚本只依赖 POSIX sh（Windows 上由 Git for Windows 自带的 sh 执行），职责：
 * 1. 按当前分支把 `user.name` / `user.email` 写入仓库（或 worktree）级配置；
 * 2. 未命中规则时恢复安装前的仓库原有身份；若仓库没有原有身份，则移除仓库级覆盖以使用全局身份；
 * 3. 末尾链式执行用户在安装前已有的同名钩子（`*.git-juggler-backup`）。
 *
 * `git config user.name/user.email` 同时决定 author 与 committer，
 * 因此本方案每个分支只有一个身份，作者与提交人始终相同。
 */
internal object HookScripts {
    /** 托管钩子的内容标记，用于区分用户自己的钩子。 */
    const val MARKER = "git-juggler:managed"

    /** 钩子脚本版本，升级脚本逻辑时递增；应用据此判断是否需要重装。 */
    const val VERSION = 1

    /** 安装时备份用户原有钩子的后缀。 */
    const val BACKUP_SUFFIX = ".git-juggler-backup"

    /**
     * 生成指定钩子的完整脚本。
     *
     * @param hookName 钩子名（pre-commit / post-checkout / pre-merge-commit）
     * @param generatedAt 生成时间，仅写入注释，便于排查
     */
    fun identityHook(
        hookName: String,
        rules: List<BranchRule>,
        identities: List<Identity>,
        generatedAt: String,
        fallback: Identity? = null,
        fallbackBroken: Boolean = false,
    ): String {
        val resolvedRules = resolveRules(rules, identities)
        val effectiveRules = resolvedRules.effective

        return buildString {
            appendLine("#!/bin/sh")
            appendLine("# $MARKER v$VERSION")
            appendLine("# Managed by Git Juggler ($hookName). Do not edit by hand.")
            appendLine("# Switches the Git identity (author and committer) based on the current branch.")
            appendLine("# Generated at: $generatedAt")
            appendLine("# If a $BACKUP_SUFFIX file exists, it is executed after the identity switch.")
            appendLine()
            if (hookName == "post-checkout") {
                // post-checkout 的第三个参数：1 = 切换分支，0 = 只检出文件。
                // 只检出文件不会改变当前分支，没必要重复写身份。
                appendLine("# Third argument: 1=branch checkout, 0=file checkout")
                appendLine("if [ \"\$3\" != \"1\" ]; then")
                appendLine("    exit 0")
                appendLine("fi")
                appendLine()
            }
            appendLine("# Resolve the hooks directory via git to avoid Windows \$0 path differences")
            appendLine("GJ_HOOK_DIR=\$(git rev-parse --git-path hooks 2>/dev/null)")
            appendLine("if [ -z \"\$GJ_HOOK_DIR\" ] || [ ! -d \"\$GJ_HOOK_DIR\" ]; then")
            appendLine("    GJ_HOOK_DIR=\$(dirname -- \"\$0\")")
            appendLine("fi")
            appendLine()
            appendLine("# Prefer worktree-level config so multiple worktrees do not overwrite each other.")
            appendLine("if [ \"\$(git config --bool --get extensions.worktreeConfig 2>/dev/null)\" = \"true\" ]; then")
            appendLine("    GJ_SCOPE=\"--worktree\"")
            appendLine("else")
            appendLine("    GJ_SCOPE=\"--local\"")
            appendLine("fi")
            appendLine()
            appendLine("__gj_set() {")
            appendLine("    git config \$GJ_SCOPE user.name \"\$1\" 2>/dev/null || return 1")
            appendLine("    git config \$GJ_SCOPE user.email \"\$2\" 2>/dev/null || return 1")
            appendLine("}")
            appendLine()
            appendLine("branch=\$(git symbolic-ref --short HEAD 2>/dev/null)")
            appendLine("if [ -z \"\$branch\" ]; then")
            appendLine("    echo \"Git Juggler: detached HEAD or not on a branch; skipping identity switch\"")
            appendLine("else")
            appendLine("    echo \"Git Juggler: current branch: \$branch\"")
            appendLine("    case \"\$branch\" in")

            effectiveRules.forEach { (rule, identity) ->
                appendLine("        ${shellSingleQuote(rule.branchName)})")
                appendLine("            if __gj_set ${shellSingleQuote(identity.userName)} ${shellSingleQuote(identity.userEmail)}; then")
                appendLine("                echo \"Git Juggler: identity applied for branch rule\"")
                appendLine("            else")
                appendLine("                echo \"Git Juggler: warning: failed to write user.name/user.email\" >&2")
                appendLine("            fi")
                appendLine("            ;;")
            }

            resolvedRules.brokenBranches.forEach { branch ->
                appendLine("        ${shellSingleQuote(branch)})")
                appendLine(
                    "            echo \"Git Juggler: rule for branch '\$branch' references a missing or disabled identity; " +
                        "identity not changed. Open Git Juggler and choose a valid identity.\" >&2",
                )
                appendLine("            ;;")
            }

            appendLine("        *)")
            if (fallback != null) {
                appendLine("            if __gj_set ${shellSingleQuote(fallback.userName)} ${shellSingleQuote(fallback.userEmail)}; then")
                appendLine("                echo \"Git Juggler: identity applied for repository default identity\"")
                appendLine("            else")
                appendLine("                echo \"Git Juggler: warning: failed to write user.name/user.email\" >&2")
                appendLine("            fi")
            } else if (fallbackBroken) {
                appendLine(
                    "            echo \"Git Juggler: repository default identity is missing or disabled; " +
                        "identity not changed. Open Git Juggler to fix it.\" >&2",
                )
            } else {
                appendLine("            __gj_orig_name=\$(git config --local --get git-juggler.original.userName 2>/dev/null)")
                appendLine("            __gj_orig_email=\$(git config --local --get git-juggler.original.userEmail 2>/dev/null)")
                appendLine("            if [ -n \"\$__gj_orig_name\" ] || [ -n \"\$__gj_orig_email\" ]; then")
                appendLine("                [ -n \"\$__gj_orig_name\" ] && git config \$GJ_SCOPE user.name \"\$__gj_orig_name\" 2>/dev/null")
                appendLine("                [ -n \"\$__gj_orig_email\" ] && git config \$GJ_SCOPE user.email \"\$__gj_orig_email\" 2>/dev/null")
                appendLine("                echo \"Git Juggler: no rule matched; restored the repository's original identity\"")
                appendLine("            else")
                appendLine("                git config \$GJ_SCOPE --unset user.name 2>/dev/null")
                appendLine("                git config \$GJ_SCOPE --unset user.email 2>/dev/null")
                appendLine("                echo \"Git Juggler: no rule matched; no repository identity to restore, using global identity\"")
                appendLine("            fi")
            }
            appendLine("            ;;")
            appendLine("    esac")
            appendLine("fi")
            appendLine()
            appendLine("GJ_HOOK_NAME=${shellSingleQuote(hookName)}")
            appendLine("GJ_BACKUP=\"\$GJ_HOOK_DIR/\$GJ_HOOK_NAME$BACKUP_SUFFIX\"")
            // 用 -f 而不是 -x：Windows 的 Git Bash 不保证执行位
            appendLine("if [ -f \"\$GJ_BACKUP\" ]; then")
            appendLine("    \"\$GJ_BACKUP\" \"\$@\"")
            appendLine("    GJ_STATUS=\$?")
            appendLine("    # Direct execution may fail without the executable bit (126/127); fall back to sh")
            appendLine("    if [ \$GJ_STATUS -eq 126 ] || [ \$GJ_STATUS -eq 127 ]; then")
            appendLine("        sh \"\$GJ_BACKUP\" \"\$@\"")
            appendLine("        GJ_STATUS=\$?")
            appendLine("    fi")
            appendLine("    exit \$GJ_STATUS")
            appendLine("fi")
            appendLine("exit 0")
        }
    }

    /**
     * 生成 pre-push 守卫脚本。
     *
     * 只读检查：把本次要推的提交逐条比对 author / committer 与目标分支的期望身份。
     * 作者或提交者是"你的某个身份"但和目标分支不一致时，[GuardMode.BLOCK] 会 `exit 1`。
     * 同事/上游提交（邮箱不认识）直接跳过，避免误伤。
     */
    fun prePushHook(
        rules: List<BranchRule>,
        identities: List<Identity>,
        generatedAt: String,
        guardMode: GuardMode,
        fallback: Identity? = null,
        fallbackBroken: Boolean = false,
    ): String {
        val resolvedRules = resolveRules(rules, identities)
        val effectiveRules = resolvedRules.effective
        val knownEmails =
            identities
                .map { it.userEmail.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .distinct()

        return buildString {
            appendLine("#!/bin/sh")
            appendLine("# $MARKER v$VERSION")
            appendLine("# Managed by Git Juggler (pre-push guard). Do not edit by hand.")
            appendLine("# Checks the author/committer of commits being pushed against the branch rule.")
            appendLine("# Generated at: $generatedAt")
            appendLine("# Mode: ${guardMode.name}")
            appendLine()
            appendLine("GJ_GUARD_MODE=${shellSingleQuote(guardMode.name)}")
            appendLine()
            appendLine("gj_lower() {")
            appendLine("    printf '%s' \"\$1\" | tr '[:upper:]' '[:lower:]'")
            appendLine("}")
            appendLine()
            appendLine("# Known identity emails: if one appears as author/committer, the commit is yours")
            appendLine("gj_is_known_email() {")
            if (knownEmails.isEmpty()) {
                appendLine("    return 1")
            } else {
                appendLine("    case \"\$1\" in")
                appendLine("        ${knownEmails.joinToString("|") { shellSingleQuote(it) }}) return 0 ;;")
                appendLine("        *) return 1 ;;")
                appendLine("    esac")
            }
            appendLine("}")
            appendLine()
            appendLine("# Resolve the expected identity for a branch; returns 1 if no rule, 2 if rule/default is broken")
            appendLine("gj_expected_for_branch() {")
            appendLine("    case \"\$1\" in")
            effectiveRules.forEach { (rule, identity) ->
                appendLine("        ${shellSingleQuote(rule.branchName)})")
                appendLine("            GJ_EXPECT_NAME=${shellSingleQuote(identity.userName)}")
                appendLine("            GJ_EXPECT_EMAIL=${shellSingleQuote(identity.userEmail)}")
                appendLine("            return 0")
                appendLine("            ;;")
            }
            resolvedRules.brokenBranches.forEach { branch ->
                appendLine("        ${shellSingleQuote(branch)})")
                appendLine(
                    "            echo \"Git Juggler: rule for branch '\$1' references a missing or disabled identity; " +
                        "push guard cannot verify. Fix the rule in Git Juggler.\" >&2",
                )
                appendLine("            return 2")
                appendLine("            ;;")
            }
            if (fallback != null) {
                appendLine("        *)")
                appendLine("            GJ_EXPECT_NAME=${shellSingleQuote(fallback.userName)}")
                appendLine("            GJ_EXPECT_EMAIL=${shellSingleQuote(fallback.userEmail)}")
                appendLine("            return 0")
                appendLine("            ;;")
            } else if (fallbackBroken) {
                appendLine("        *)")
                appendLine(
                    "            echo \"Git Juggler: repository default identity is missing or disabled; " +
                        "push guard cannot verify. Fix it in Git Juggler.\" >&2",
                )
                appendLine("            return 2")
                appendLine("            ;;")
            } else {
                appendLine("        *) return 1 ;;")
            }
            appendLine("    esac")
            appendLine("}")
            appendLine()
            appendLine("gj_violations=0")
            appendLine("gj_shown=0")
            appendLine()
            appendLine("while IFS=' ' read -r local_ref local_sha remote_ref remote_sha; do")
            appendLine("    [ -z \"\$local_ref\" ] && continue")
            appendLine("    case \"\$local_sha\" in")
            appendLine("        0000000000000000000000000000000000000000) continue ;;")
            appendLine("    esac")
            appendLine("    case \"\$remote_ref\" in")
            appendLine("        refs/tags/*) continue ;;")
            appendLine("    esac")
            appendLine()
            appendLine("    branch=\"\"")
            appendLine("    case \"\$remote_ref\" in")
            appendLine("        refs/heads/*) branch=\${remote_ref#refs/heads/} ;;")
            appendLine("        *)")
            appendLine("            case \"\$local_ref\" in")
            appendLine("                refs/heads/*) branch=\${local_ref#refs/heads/} ;;")
            appendLine("                *) continue ;;")
            appendLine("            esac")
            appendLine("            ;;")
            appendLine("    esac")
            appendLine()
            appendLine("    gj_expected_for_branch \"\$branch\"")
            appendLine("    gj_expect_status=\$?")
            appendLine("    if [ \"\$gj_expect_status\" -eq 1 ]; then")
            appendLine("        continue")
            appendLine("    fi")
            appendLine("    if [ \"\$gj_expect_status\" -eq 2 ]; then")
            appendLine(
                "        echo \"Git Juggler: cannot verify push because the branch rule or repository default identity is missing or disabled.\" >&2",
            )
            appendLine(
                "        echo \"  Fix: open Git Juggler and choose an enabled identity, or delete the invalid rule/default.\" >&2",
            )
            appendLine("        if [ \"\$GJ_GUARD_MODE\" = \"OFF\" ]; then")
            appendLine("            continue")
            appendLine("        fi")
            appendLine("        if [ \"\$GJ_GUARD_MODE\" = \"BLOCK\" ]; then")
            appendLine("            echo \"Git Juggler: push blocked.\" >&2")
            appendLine("            exit 1")
            appendLine("        fi")
            appendLine("        echo \"Git Juggler: WARN mode, continuing push.\" >&2")
            appendLine("        continue")
            appendLine("    fi")
            appendLine()
            appendLine("    if [ \"\$remote_sha\" = \"0000000000000000000000000000000000000000\" ]; then")
            appendLine("        gj_commits=\$(git rev-list \"\$local_sha\" --not --remotes 2>/dev/null) || continue")
            appendLine("    else")
            appendLine("        gj_commits=\$(git rev-list \"\$remote_sha..\$local_sha\" 2>/dev/null) || continue")
            appendLine("    fi")
            appendLine()
            appendLine("    for gj_sha in \$gj_commits; do")
            appendLine("        gj_line=\$(git show -s --format='%H%x09%an%x09%ae%x09%cn%x09%ce' \"\$gj_sha\" 2>/dev/null) || continue")
            appendLine("        IFS='\t' read -r gj_h gj_an gj_ae gj_cn gj_ce <<EOF")
            appendLine("\$gj_line")
            appendLine("EOF")
            appendLine("        gj_ae_l=\$(gj_lower \"\$gj_ae\")")
            appendLine("        gj_ce_l=\$(gj_lower \"\$gj_ce\")")
            appendLine("        gj_exp_l=\$(gj_lower \"\$GJ_EXPECT_EMAIL\")")
            appendLine()
            appendLine("        gj_kind=\"\"")
            appendLine("        if gj_is_known_email \"\$gj_ae_l\" && [ \"\$gj_ae_l\" != \"\$gj_exp_l\" ]; then")
            appendLine("            gj_kind=\"author\"")
            appendLine("        fi")
            appendLine("        if gj_is_known_email \"\$gj_ce_l\" && [ \"\$gj_ce_l\" != \"\$gj_exp_l\" ]; then")
            appendLine("            if [ -n \"\$gj_kind\" ]; then gj_kind=\"\$gj_kind + committer\"; else gj_kind=\"committer\"; fi")
            appendLine("        fi")
            appendLine()
            appendLine("        if [ -n \"\$gj_kind\" ]; then")
            appendLine("            gj_violations=\$((gj_violations + 1))")
            appendLine("            if [ \"\$gj_shown\" -lt 5 ]; then")
            appendLine("                echo \"\" >&2")
            appendLine("                echo \"  \$gj_h  [\$branch] identity mismatch (\$gj_kind)\" >&2")
            appendLine("                echo \"    author     \$gj_an <\$gj_ae>\" >&2")
            appendLine("                echo \"    committer  \$gj_cn <\$gj_ce>\" >&2")
            appendLine("                echo \"    expected   \$GJ_EXPECT_NAME <\$GJ_EXPECT_EMAIL>\" >&2")
            appendLine("                gj_shown=\$((gj_shown + 1))")
            appendLine("            fi")
            appendLine("        else")
            appendLine("            if [ \"\$gj_ae_l\" = \"\$gj_exp_l\" ] && [ \"\$gj_an\" != \"\$GJ_EXPECT_NAME\" ]; then")
            appendLine("                echo \"  \$gj_h  author name is '\$gj_an', expected '\$GJ_EXPECT_NAME' (informational only)\" >&2")
            appendLine("            fi")
            appendLine("        fi")
            appendLine("    done")
            appendLine("done")
            appendLine()
            appendLine("if [ \"\$gj_violations\" -gt 0 ]; then")
            appendLine("    echo \"\" >&2")
            appendLine("    echo \"Git Juggler: \$gj_violations commit(s) do not match the branch rule.\" >&2")
            appendLine("    echo \"  Last commit:   git commit --amend --reset-author\" >&2")
            appendLine("    echo \"  Several:       git rebase -i --exec 'git commit --amend --reset-author --no-edit'\" >&2")
            appendLine("    echo \"  Push anyway:   git push --no-verify\" >&2")
            appendLine("    if [ \"\$GJ_GUARD_MODE\" = \"BLOCK\" ]; then")
            appendLine("        echo \"Git Juggler: push blocked.\" >&2")
            appendLine("        exit 1")
            appendLine("    fi")
            appendLine("    echo \"Git Juggler: WARN mode, continuing push.\" >&2")
            appendLine("fi")
            appendLine()
            appendLine("exit 0")
        }
    }

    private data class ResolvedRules(
        val effective: List<Pair<BranchRule, Identity>>,
        val brokenBranches: List<String>,
    )

    /**
     * 按分支名解析规则，同一分支只采用第一条规则：
     * 身份有效时进入生效列表；身份缺失或已禁用时记录为失效分支，不会落到默认身份。
     */
    private fun resolveRules(
        rules: List<BranchRule>,
        identities: List<Identity>,
    ): ResolvedRules {
        val seenBranches = mutableSetOf<String>()
        val effective = mutableListOf<Pair<BranchRule, Identity>>()
        val broken = mutableListOf<String>()
        rules.forEach { rule ->
            val branch = rule.branchName
            if (branch.isBlank() || !seenBranches.add(branch)) return@forEach
            val identity = identities.find { it.id == rule.identityId && it.enable }
            if (identity == null) {
                broken += branch
            } else {
                effective += rule to identity
            }
        }
        return ResolvedRules(effective, broken)
    }

    /**
     * 过滤出真正生效的规则：分支名非空、身份存在且已启用，同一分支只保留第一条。
     */
    fun resolveEffectiveRules(
        rules: List<BranchRule>,
        identities: List<Identity>,
    ): List<Pair<BranchRule, Identity>> = resolveRules(rules, identities).effective

    /**
     * 把任意文本转成 POSIX sh 的单引号字面量。
     *
     * 单引号内除 `'` 外没有特殊字符，因此可以安全承载 `$`、反引号、双引号、`;` 等。
     * 换行与 NUL 会破坏脚本结构，直接剔除（UI 侧也会校验）。
     */
    internal fun shellSingleQuote(value: String): String {
        val sanitized = value.filterNot { it == '\n' || it == '\r' || it == '\u0000' }
        return "'" + sanitized.replace("'", "'\\''") + "'"
    }
}
