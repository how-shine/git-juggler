package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.Identity

/**
 * 生成 Git Juggler 托管的 Git 钩子脚本。
 *
 * 脚本只依赖 POSIX sh（Windows 上由 Git for Windows 自带的 sh 执行），职责：
 * 1. 按当前分支把 `user.name` / `user.email` 写入仓库（或 worktree）级配置；
 * 2. 未命中规则时恢复安装前的仓库原有身份，没有则回退全局身份；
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
    ): String {
        val effectiveRules = resolveEffectiveRules(rules, identities)

        return buildString {
            appendLine("#!/bin/sh")
            appendLine("# $MARKER v$VERSION")
            appendLine("# Git Juggler 自动生成的 $hookName 钩子，请勿手工修改。")
            appendLine("# 依据当前分支切换 Git 提交身份（author 与 committer 使用同一身份）。")
            appendLine("# 生成时间: $generatedAt")
            appendLine("# 若存在同名 $BACKUP_SUFFIX 文件，会在切换身份后链式执行。")
            appendLine()
            if (hookName == "post-checkout") {
                // post-checkout 的第三个参数：1 = 切换分支，0 = 只检出文件。
                // 只检出文件不会改变当前分支，没必要重复写身份。
                appendLine("# 第三个参数：1=切换分支，0=仅检出文件")
                appendLine("if [ \"\$3\" != \"1\" ]; then")
                appendLine("    exit 0")
                appendLine("fi")
                appendLine()
            }
            appendLine("# 定位钩子目录：优先用 git 解析，避免 Windows 下 \$0 路径格式差异")
            appendLine("GJ_HOOK_DIR=\$(git rev-parse --git-path hooks 2>/dev/null)")
            appendLine("if [ -z \"\$GJ_HOOK_DIR\" ] || [ ! -d \"\$GJ_HOOK_DIR\" ]; then")
            appendLine("    GJ_HOOK_DIR=\$(dirname -- \"\$0\")")
            appendLine("fi")
            appendLine()
            appendLine("# 优先使用 worktree 级配置，避免同一仓库的多个 worktree 互相覆盖身份。")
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
            appendLine("    echo \"Git Juggler: 处于分离 HEAD 或非分支状态，跳过身份切换\"")
            appendLine("else")
            appendLine("    echo \"Git Juggler: 当前分支: \$branch\"")
            appendLine("    case \"\$branch\" in")

            effectiveRules.forEach { (rule, identity) ->
                appendLine("        ${shellCasePattern(rule.branchName)})")
                appendLine("            if __gj_set ${shellSingleQuote(identity.userName)} ${shellSingleQuote(identity.userEmail)}; then")
                appendLine("                echo \"Git Juggler: 已按分支规则设置提交身份\"")
                appendLine("            else")
                appendLine("                echo \"Git Juggler: 警告：写入 user.name/user.email 失败\" >&2")
                appendLine("            fi")
                appendLine("            ;;")
            }

            appendLine("        *)")
            appendLine("            __gj_orig_name=\$(git config --local --get git-juggler.original.userName 2>/dev/null)")
            appendLine("            __gj_orig_email=\$(git config --local --get git-juggler.original.userEmail 2>/dev/null)")
            appendLine("            if [ -n \"\$__gj_orig_name\" ] || [ -n \"\$__gj_orig_email\" ]; then")
            appendLine("                [ -n \"\$__gj_orig_name\" ] && git config \$GJ_SCOPE user.name \"\$__gj_orig_name\" 2>/dev/null")
            appendLine("                [ -n \"\$__gj_orig_email\" ] && git config \$GJ_SCOPE user.email \"\$__gj_orig_email\" 2>/dev/null")
            appendLine("                echo \"Git Juggler: 未匹配到规则，已恢复仓库原有身份\"")
            appendLine("            else")
            appendLine("                git config \$GJ_SCOPE --unset user.name 2>/dev/null")
            appendLine("                git config \$GJ_SCOPE --unset user.email 2>/dev/null")
            appendLine("                echo \"Git Juggler: 未匹配到规则，使用全局身份\"")
            appendLine("            fi")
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
            appendLine("    # 直接执行可能因缺少可执行位失败（126/127），回退到 sh")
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
    ): String {
        val effectiveRules = resolveEffectiveRules(rules, identities)
        val knownEmails = identities
            .map { it.userEmail.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()

        return buildString {
            appendLine("#!/bin/sh")
            appendLine("# $MARKER v$VERSION")
            appendLine("# Git Juggler 自动生成的 pre-push 守卫，请勿手工修改。")
            appendLine("# 推送前检查本次提交的作者/提交者是否符合分支规则。")
            appendLine("# 生成时间: $generatedAt")
            appendLine("# 模式: ${guardMode.name}")
            appendLine()
            appendLine("GJ_GUARD_MODE=${shellSingleQuote(guardMode.name)}")
            appendLine()
            appendLine("gj_lower() {")
            appendLine("    printf '%s' \"\$1\" | tr '[:upper:]' '[:lower:]'")
            appendLine("}")
            appendLine()
            appendLine("# 已知身份邮箱：只要出现在 author/committer 里，就说明这条提交属于你")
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
            appendLine("# 按分支取期望身份；没有规则返回 1")
            appendLine("gj_expected_for_branch() {")
            appendLine("    case \"\$1\" in")
            effectiveRules.forEach { (rule, identity) ->
                appendLine("        ${shellCasePattern(rule.branchName)})")
                appendLine("            GJ_EXPECT_NAME=${shellSingleQuote(identity.userName)}")
                appendLine("            GJ_EXPECT_EMAIL=${shellSingleQuote(identity.userEmail)}")
                appendLine("            return 0")
                appendLine("            ;;")
            }
            appendLine("        *) return 1 ;;")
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
            appendLine("    gj_expected_for_branch \"\$branch\" || continue")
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
            appendLine("            gj_kind=\"作者\"")
            appendLine("        fi")
            appendLine("        if gj_is_known_email \"\$gj_ce_l\" && [ \"\$gj_ce_l\" != \"\$gj_exp_l\" ]; then")
            appendLine("            if [ -n \"\$gj_kind\" ]; then gj_kind=\"\$gj_kind + 提交者\"; else gj_kind=\"提交者\"; fi")
            appendLine("        fi")
            appendLine()
            appendLine("        if [ -n \"\$gj_kind\" ]; then")
            appendLine("            gj_violations=\$((gj_violations + 1))")
            appendLine("            if [ \"\$gj_shown\" -lt 5 ]; then")
            appendLine("                echo \"\" >&2")
            appendLine("                echo \"  \$gj_h  [\$branch] 身份不符（\$gj_kind）\" >&2")
            appendLine("                echo \"    作者    \$gj_an <\$gj_ae>\" >&2")
            appendLine("                echo \"    提交者  \$gj_cn <\$gj_ce>\" >&2")
            appendLine("                echo \"    期望    \$GJ_EXPECT_NAME <\$GJ_EXPECT_EMAIL>\" >&2")
            appendLine("                gj_shown=\$((gj_shown + 1))")
            appendLine("            fi")
            appendLine("        else")
            appendLine("            if [ \"\$gj_ae_l\" = \"\$gj_exp_l\" ] && [ \"\$gj_an\" != \"\$GJ_EXPECT_NAME\" ]; then")
            appendLine("                echo \"  \$gj_h  作者姓名是 '\$gj_an'，期望 '\$GJ_EXPECT_NAME'（仅提醒）\" >&2")
            appendLine("            fi")
            appendLine("        fi")
            appendLine("    done")
            appendLine("done")
            appendLine()
            appendLine("if [ \"\$gj_violations\" -gt 0 ]; then")
            appendLine("    echo \"\" >&2")
            appendLine("    echo \"Git Juggler: 发现 \$gj_violations 个提交的身份与分支规则不符。\" >&2")
            appendLine("    echo \"  只改最后一个： git commit --amend --reset-author\" >&2")
            appendLine("    echo \"  改多个：       git rebase -i --exec 'git commit --amend --reset-author --no-edit'\" >&2")
            appendLine("    echo \"  确认要推：     git push --no-verify\" >&2")
            appendLine("    if [ \"\$GJ_GUARD_MODE\" = \"BLOCK\" ]; then")
            appendLine("        echo \"Git Juggler: 已阻止推送。\" >&2")
            appendLine("        exit 1")
            appendLine("    fi")
            appendLine("    echo \"Git Juggler: WARN 模式，仅警告，继续推送。\" >&2")
            appendLine("fi")
            appendLine()
            appendLine("exit 0")
        }
    }

    /**
     * 过滤出真正生效的规则：分支名非空、身份存在且已启用，同一分支只保留第一条。
     */
    fun resolveEffectiveRules(
        rules: List<BranchRule>,
        identities: List<Identity>,
    ): List<Pair<BranchRule, Identity>> =
        rules.asSequence()
            .filter { it.branchName.isNotBlank() }
            .mapNotNull { rule ->
                val identity = identities.find { it.id == rule.identityId && it.enable }
                if (identity == null) null else rule to identity
            }
            .distinctBy { (rule, _) -> rule.branchName }
            .toList()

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

    /**
     * 把分支规则转成 sh `case` 模式。
     *
     * `*` / `?` 保留为通配符（Git 分支名本身不允许这两个字符，因此不会歧义）；
     * 其他字符转义，避免 `$`、反引号、引号等在 case 模式里被 shell 展开。
     */
    internal fun shellCasePattern(value: String): String = buildString {
        value.filterNot { it == '\n' || it == '\r' || it == '\u0000' }.forEach { char ->
            when {
                char == '*' || char == '?' -> append(char)
                char.isLetterOrDigit() || char == '_' || char == '-' || char == '.' || char == '/' -> append(char)
                else -> append('\\').append(char)
            }
        }
    }
}
