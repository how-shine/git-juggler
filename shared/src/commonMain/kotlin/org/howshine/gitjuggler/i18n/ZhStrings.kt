package org.howshine.gitjuggler.i18n

import org.howshine.gitjuggler.model.ConfigScope
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.RepoHealth
import org.howshine.gitjuggler.util.HookError
import org.howshine.gitjuggler.util.RepoError

object ZhStrings : Strings() {
    override val common =
        CommonStrings(
            cancel = "取消",
            save = "保存",
            delete = "删除",
            close = "关闭",
            details = "查看详情",
            retry = "重试",
            add = "添加",
            remove = "移除",
            uninstall = "卸载",
            edit = "编辑",
            notSet = "未设置",
            yes = "是",
            no = "否",
            disabled = "已禁用",
            disable = "禁用",
            copyDiagnostics = "诊断信息",
            repair = "修复",
            addProject = "添加仓库",
            settings = "设置",
            identities = "身份",
            copy = "复制",
            copied = "已复制",
            copyFailed = "复制失败",
            clear = "清空",
            managedSuffix = " · Git Juggler 托管",
            manualSuffix = " · 手动设置",
        )

    override val app =
        AppStrings(
            loadFailedTitle = "⚠️ 配置文件加载失败",
            resetHint = "重置会把损坏的文件备份为 settings.json.bak-<时间戳>，再写入一份空配置。",
            resetButton = "备份并重置",
            crashTitle = "Git Juggler 错误",
            startupSyncFailed = "启动同步失败",
        )

    override val sidebar =
        SidebarStrings(
            title = "仓库",
            addProject = "添加仓库",
            empty = "还没有仓库",
            emptyHint = "添加一个 Git 仓库，为不同分支绑定身份",
            firstIdentityHint = "第一步：创建一个身份",
            noMatches = "没有匹配的仓库",
            searchPlaceholder = "搜索仓库 / 分支 / 身份",
            notConfigured = "未匹配规则",
            actualIdentity = "实际身份",
            noRemote = "无远端",
        )

    override val detail =
        DetailStrings(
            currentBranch = "当前分支",
            refresh = "刷新",
            more = "更多",
            editPath = "修改路径",
            openFolder = "打开目录",
            uninstallHooks = "卸载钩子",
            uninstallConfirm = "卸载后该仓库不再自动切换身份，推送守卫也会移除。确定吗？",
            removeProject = "移除仓库",
            expected = "期望",
            actual = "实际",
            expectedUnavailable = "规则或仓库默认身份不可用",
            expectedNoRule = "未匹配规则（使用仓库原有或全局身份）",
            expectedDetachedHead = "分离 HEAD（不自动切换身份）",
            source = "生效配置",
            managedHint = "切换分支时由 Git Juggler 自动更新",
            identityMatches = "一致",
            emailMismatch = "邮箱不一致",
            nameMismatchBadge = "姓名不一致",
            nameMismatchHint = "姓名与规则不一致（仅提醒，推送守卫以邮箱为准）",
            unmanagedLocalWarning = "⚠ 仓库级身份不是 Git Juggler 写入的，切换分支时可能被覆盖。",
            detachedHead = "分离 HEAD",
            remote = "远端",
            noRemote = "无",
            hooks = "钩子",
            hooksNotEnabled = "未启用（添加规则后自动安装）",
            guardOff = "关闭",
            ruleBrokenHint = "请在下方「分支规则」里重新选择有效身份（分支规则或仓库默认身份）。",
            previewPush = "预检推送",
            branchRules = "分支规则",
            addRule = "添加",
            noRulesHint = "还没有分支规则，点击右上角「添加」创建。",
            columnBranch = "分支",
            columnIdentity = "身份",
            columnState = "状态",
            stateNoIdentity = "未设置身份",
            stateIdentityMissing = "身份已失效",
            stateIdentityDisabled = "身份已禁用",
            stateCurrent = "当前",
            stateEffective = "生效",
            guardTitle = "推送守卫",
            guardDescription = "推送前检查本次提交的作者/提交者，不符则中止推送。绕过：git push --no-verify",
            guardNeedsRules = "先给分支配规则，守卫才有意义。",
            guardBlock = "阻止",
            guardWarn = "仅警告",
            guardOffLabel = "关闭",
            ruleSaved = "规则已保存",
            ruleDeleted = "规则已删除",
            fallbackIdentity = "仓库默认身份",
            fallbackHint = "当前仓库未列出的分支使用这个身份；未设置时使用仓库原有 local 或全局身份。",
            fallbackSaved = "仓库默认身份已更新",
            projectAdded = "仓库已添加",
            projectPathUpdated = "仓库路径已更新",
            projectRemoved = "仓库已移除",
            repairSuccess = "已修复并应用当前分支身份",
            pushUsernameTitle = "Git 推送用户名",
            pushUsernameDescription =
                "仅用于 HTTP(S) 推送时凭据管理器选择账号。按协议和主机写入仓库本地 credential.<协议>://<主机>.username，不修改全局配置；卸载仓库时恢复原值。",
            pushUsernameHint = "主机通常与仓库远端一致，例如 github.com、gitlab.com；用户名是该主机的登录名，不是邮箱或提交显示名。",
            pushSchemeLabel = "协议",
            pushHostLabel = "推送主机",
            pushHostPlaceholder = "例如 gitlab.com",
            pushHostValidationError = "主机不能为空，且不能包含空白、路径或 @",
            pushUsernameLabel = "用户名",
            pushUsernamePlaceholder = "输入该主机的登录名",
            pushUsernameSetAction = "设置",
            pushUsernameEditAction = "修改",
            pushUsernameSaved = "Git 推送用户名已更新",
            pushUsernameValidationError = "用户名不能为空，且不能包含空白或控制字符",
            pushUsernameLoading = "正在读取已有配置…",
            pushUsernameManaged = "Git Juggler 托管",
            pushUsernameExisting = "当前 Git 配置（未托管）",
        )

    override val status =
        StatusStrings(
            ok = "一切正常",
            noRule = "当前分支没有规则，将使用仓库原有或全局身份",
            detachedHead = "当前处于分离 HEAD，不自动切换身份",
            brokenRule = "当前分支的规则或仓库默认身份引用了已删除或已禁用的身份",
            hookMissing = "同步未完成：钩子缺失或过旧",
            drift = "实际身份和规则不一致",
            invalid = "路径不存在或不是 Git 仓库",
            scopeSystem = "system",
            scopeGlobal = "全局 global",
            scopeLocal = "仓库 local",
            scopeWorktree = "worktree",
            scopeCommand = "command",
            scopeUnknown = "未知",
            mixedScopes = "混合层级",
        )

    override val addProject =
        AddProjectStrings(
            addTitle = "添加仓库",
            editTitle = "修改仓库路径",
            pathLabel = "仓库路径",
            pathPlaceholder = "D:\\projects\\my-repo 或 ~/projects/my-repo",
            pathRequired = "路径不能为空",
            invalidRepo = "该目录不是有效的 Git 仓库",
            alreadyExists = "仓库已存在",
            pickFolder = "选择文件夹…",
            pickerTitle = "选择 Git 仓库",
            confirmAdd = "添加",
            confirmSave = "保存",
        )

    override val directoryPicker =
        DirectoryPickerStrings(
            up = "上一级",
            pathLabel = "路径",
            go = "前往",
            home = "主目录",
            hint = "单击选中文件夹，双击进入；Git 仓库会显示标记。",
            emptyFolder = "此目录下没有子文件夹",
            gitRepo = "Git 仓库",
            chooseCurrent = "选择此文件夹",
            notFound = "目录不存在",
            notDirectory = "这不是一个目录",
            unreadable = "无法读取该目录",
            emptyPath = "请输入路径",
            invalidPath = "无法解析该路径",
            showHidden = "显示隐藏文件夹",
            isRepoHint = "当前目录是 Git 仓库，可直接选择。",
            notRepoHint = "当前目录不是 Git 仓库，可双击进入子文件夹继续查找。",
            selectedRepo = "已选中 Git 仓库，可直接选择。",
            selectedNotRepo = "所选文件夹不是 Git 仓库。",
        )

    override val ruleDialog =
        RuleDialogStrings(
            addTitle = "添加分支规则",
            editTitle = "编辑规则",
            branch = "分支",
            loading = "加载中…",
            selectBranch = "选择分支",
            noBranches = "没有可配置的本地分支。",
            editHint = "修改分支后，旧分支的规则会在保存时一并更新。",
            identity = "身份",
            selectIdentity = "选择身份",
            noIdentities = "还没有可用身份，请先创建一个。",
            createIdentity = "新建身份",
            errorSelectBranch = "请选择分支",
            errorSelectIdentity = "请选择一个身份",
            errorDuplicate = "该分支已有规则",
            deleteRule = "删除规则",
        )

    override val identityDialog =
        IdentityDialogStrings(
            title = "身份",
            disabled = "已禁用",
            unused = "未使用",
            emptyHint = "还没有身份，点击下方「添加身份」创建。",
            add = "添加身份",
            deleteTitle = "删除身份",
            disableTitle = "禁用身份",
            formAddTitle = "添加身份",
            formEditTitle = "编辑身份",
            displayName = "显示名称",
            displayNamePlaceholder = "如：工作 / 个人",
            userName = "user.name",
            userEmail = "user.email",
            enable = "启用",
            validationError = "三项都必填，且不能包含换行等控制字符",
            saved = "已保存",
            deleted = "已删除",
            viewDetails = "查看详情",
        )

    override val settings =
        SettingsStrings(
            title = "设置",
            theme = "主题",
            themeSystem = "跟随系统",
            themeLight = "亮色",
            themeDark = "暗色",
            configFile = "配置文件",
            maintenance = "维护",
            syncAll = "立即同步所有仓库",
            syncing = "同步中…",
            openConfigDir = "打开配置目录",
            openLog = "打开日志",
            language = "语言",
            languageSystem = "跟随系统",
            languageZh = "简体中文",
            languageEn = "English",
            about = "关于",
            license = "许可证：MIT",
            openRepo = "GitHub 仓库",
            openLicense = "查看许可证",
            checkUpdate = "检查更新",
            checkingUpdate = "检查中…",
            openReleasePage = "打开下载页面",
            updateNoRelease = "还没有已发布的版本。",
        )

    override val diagnostics =
        DiagnosticsStrings(
            project = "仓库",
            validPath = "路径有效",
            currentBranch = "当前分支",
            detachedHead = "分离 HEAD",
            remote = "远端",
            none = "无",
            expectedIdentity = "期望身份",
            noRule = "无匹配规则",
            actualIdentity = "实际身份",
            nameMatches = "姓名一致",
            nameMatchesHint = "仅提醒，守卫以邮箱为准",
            managed = "托管",
            identityLayers = "身份层级",
            emptyLayers = "(无)",
            effective = "生效",
            effectiveName = "姓名生效",
            effectiveEmail = "邮箱生效",
            postCheckout = "post-checkout",
            prePush = "pre-push",
            installed = "已安装",
            notInstalled = "未安装",
            hookVersion = "钩子版本",
            ruleStatus = "规则状态",
            normal = "正常",
            broken = "身份不可用",
            health = "健康状态",
            configFile = "配置文件",
            log = "日志",
            hooksDir = "钩子目录",
            gitVersion = "Git 版本",
            remoteUrls = "远端 URL",
            appVersion = "应用版本",
            environment = "运行环境",
            copied = "诊断信息已复制",
            title = "诊断信息",
            copyAll = "复制全部",
        )

    override val pushPreview =
        PushPreviewStrings(
            title = "预检推送",
            targetBranch = "目标分支",
            selectBranch = "选择分支",
            hint = "默认检查当前分支的同名远端；也可以改成实际要推送的目标分支。",
            loading = "读取提交…",
            expectedIdentity = "期望身份",
            noRule = "无规则（守卫会跳过）",
            baseRef = "对比基线",
            scopeNewBranch = "检查范围：所有远端都没有的提交（按新分支处理）",
            fetchHint = "基于本地远端跟踪引用，结果可能过期；预检前建议先 git fetch。",
            noRuleNotice = "目标分支没有可用规则，推送守卫不会检查这些提交。",
            noViolations = "没有发现身份不符的提交。",
            fixTitle = "修复",
            bypassHint = "确认要推：",
            author = "作者",
            committer = "提交者",
            recheck = "重新检查",
        )

    override val errors =
        ErrorStrings(
            hookInvalidRepo = "路径不存在或不是 Git 仓库",
            hookNotBound = "仓库未绑定到 Git Juggler",
            hookNoRules = "仓库还没有分支规则或默认身份",
            hookCannotCreateDir = "无法创建 hooks 目录",
            hookUnexpected = "安装/卸载钩子失败",
            repoInvalid = "路径不存在或不是 Git 仓库",
            repoReadFailed = "读取仓库信息失败",
            repoDetachedHead = "处于分离 HEAD，无法确定当前分支",
            uninstallSuccess = "已卸载 Git Juggler 钩子",
            repairFailed = "修复失败",
        )

    override fun guardModeChanged(mode: GuardMode) = "推送守卫已改为「${guardModeLabel(mode)}」"

    override fun loadFailedBody(error: String) = "错误: $error"

    override fun logPath(path: String) = "日志: $path"

    override fun expectedFromBranchRule(
        branch: String,
        identity: String,
    ) = "来自分支规则 $branch · $identity"

    override fun expectedFromFallback(identity: String) = "来自仓库默认身份 · $identity"

    override fun pushUsernameUseCommitUser(name: String) = "填入当前提交用户名（$name）"

    override fun crashMessage(
        logPath: String,
        message: String?,
    ) = "Git Juggler 发生错误，详情见日志：\n$logPath\n\n${message ?: ""}"

    override fun identityUsage(
        branchRules: Int,
        fallbacks: Int,
    ): String =
        when {
            branchRules == 0 && fallbacks == 0 -> identityDialog.unused
            fallbacks == 0 -> "被 $branchRules 条分支规则使用"
            branchRules == 0 -> "作为 $fallbacks 个仓库的默认身份"
            else -> "被 $branchRules 条分支规则使用 · $fallbacks 个仓库默认身份"
        }

    override fun identityUsageTitle(name: String) = "「$name」的使用情况"

    override fun identityBranchUsage(branch: String) = "分支规则 $branch"

    override fun syncedProjects(count: Int) = "已同步 $count 个仓库"

    override fun startupSyncFailedCount(count: Int) = "$count 个仓库启动同步失败，详情见日志。"

    override fun updateUpToDate(current: String) = "当前已是最新版本（v$current）。"

    override fun updateAvailable(
        latest: String,
        current: String,
    ) = "发现新版本 v$latest（当前 v$current）。"

    override fun updateCheckFailed(detail: String?) = if (detail.isNullOrBlank()) "检查更新失败。" else "检查更新失败：$detail"

    override fun hookVersionMismatch(
        actual: Int,
        current: Int,
    ) = "钩子版本 $actual，当前版本 $current"

    override fun checkedCommits(count: Int) = "待检查提交：$count 条"

    override fun violationCount(count: Int) = "发现 $count 条不符："

    override fun nameWarningCount(count: Int) = "有 $count 条提交姓名不一致（仅提醒，守卫以邮箱为准）。"

    override fun remainingViolations(count: Int) = "还有 $count 条未显示。"

    override fun projectRemoveConfirm(path: String) = "从 Git Juggler 移除「$path」并卸载钩子吗？\n仓库本身不会被删除。"

    override fun ruleDeleteConfirm(branch: String) = "删除「$branch」的规则吗？该分支将改为使用仓库默认身份或仓库原有 local / 全局身份。"

    override fun locatedRepoRoot(path: String) = "已定位到 Git 仓库根目录：$path"

    private fun usagePhrase(
        branchRules: Int,
        fallbacks: Int,
    ): String =
        buildList {
            if (branchRules > 0) add("$branchRules 条分支规则")
            if (fallbacks > 0) add("$fallbacks 个仓库默认身份")
        }.joinToString("、")

    override fun identityDeleteConfirm(
        name: String,
        branchRules: Int,
        fallbacks: Int,
    ): String =
        if (branchRules == 0 && fallbacks == 0) {
            "确定删除「$name」吗？"
        } else {
            "确定删除「$name」吗？它正用于${usagePhrase(branchRules, fallbacks)}，删除后相关规则会显示「身份已失效」。"
        }

    override fun identityDisableConfirm(
        name: String,
        branchRules: Int,
        fallbacks: Int,
    ): String =
        if (branchRules == 0 && fallbacks == 0) {
            "确定禁用「$name」吗？"
        } else {
            "确定禁用「$name」吗？它正用于${usagePhrase(branchRules, fallbacks)}，禁用后相关规则会显示「身份已禁用」。"
        }

    override fun saveFailed(detail: String) = "保存失败：$detail"

    override fun refreshFailed(detail: String) = "刷新失败：$detail"

    override fun hookError(error: HookError): String =
        when (error) {
            HookError.InvalidRepo -> {
                errors.hookInvalidRepo
            }

            HookError.NotBound -> {
                errors.hookNotBound
            }

            HookError.NoRules -> {
                errors.hookNoRules
            }

            is HookError.CannotCreateHooksDir -> {
                "${errors.hookCannotCreateDir}：${error.path}"
            }

            is HookError.HooksPathOutside -> {
                "core.hooksPath 指向仓库外（${error.path}）。多个仓库共用同一 hooks 目录时会互相覆盖，" +
                    "请改成仓库内的目录，或先取消 core.hooksPath。"
            }

            is HookError.Unexpected -> {
                "${errors.hookUnexpected}：${error.detail}"
            }
        }

    override fun repoError(error: RepoError): String =
        when (error) {
            RepoError.InvalidRepo -> errors.repoInvalid
            RepoError.ReadFailed -> errors.repoReadFailed
            RepoError.DetachedHead -> errors.repoDetachedHead
        }

    override fun openFailed(path: String) = "无法打开：$path"

    override fun scopeLabel(scope: ConfigScope): String =
        when (scope) {
            ConfigScope.SYSTEM -> status.scopeSystem
            ConfigScope.GLOBAL -> status.scopeGlobal
            ConfigScope.LOCAL -> status.scopeLocal
            ConfigScope.WORKTREE -> status.scopeWorktree
            ConfigScope.COMMAND -> status.scopeCommand
            ConfigScope.UNKNOWN -> status.scopeUnknown
        }

    override fun healthTitle(health: RepoHealth): String =
        when (health) {
            RepoHealth.OK -> status.ok
            RepoHealth.NO_RULE -> status.noRule
            RepoHealth.BROKEN_RULE -> status.brokenRule
            RepoHealth.HOOK_MISSING -> status.hookMissing
            RepoHealth.DRIFT -> status.drift
            RepoHealth.INVALID -> status.invalid
        }
}
