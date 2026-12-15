package com.github.howshine.gitjuggler.i18n

import com.github.howshine.gitjuggler.model.ConfigScope
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.IdentityMode
import com.github.howshine.gitjuggler.model.RepoHealth
import com.github.howshine.gitjuggler.util.HookError
import com.github.howshine.gitjuggler.util.ImportError
import com.github.howshine.gitjuggler.util.RepoError

object ZhStrings : Strings() {
    override val common =
        CommonStrings(
            cancel = "取消",
            save = "保存",
            delete = "删除",
            close = "关闭",
            retry = "重试",
            refresh = "刷新",
            add = "添加",
            remove = "移除",
            uninstall = "卸载",
            edit = "编辑",
            none = "无",
            notSet = "未设置",
            yes = "是",
            no = "否",
            enabled = "已启用",
            disabled = "已禁用",
            current = "当前",
            effective = "生效",
            openFolder = "打开目录",
            diagnostics = "诊断",
            repair = "修复",
            addProject = "添加项目",
            settings = "设置",
            identities = "身份",
            search = "搜索",
            sortAdded = "排序：添加",
            sortName = "排序：名称",
            copy = "复制",
            copied = "已复制",
            managedSuffix = " · 托管",
            manualSuffix = " · 手动",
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
            title = "项目",
            addProject = "添加项目",
            empty = "还没有项目",
            emptyHint = "添加一个 Git 仓库，为不同分支绑定身份",
            firstIdentityHint = "第一步：创建一个身份",
            noMatches = "没有匹配的项目",
            searchPlaceholder = "搜索项目",
            notConfigured = "未配置",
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
            removeProject = "移除项目",
            expected = "期望",
            actual = "实际",
            expectedUnavailable = "规则或兜底身份不可用",
            expectedNoRule = "未匹配规则（使用全局身份）",
            identity = "身份",
            source = "来源",
            nameMismatchHint = "姓名与规则不一致（仅提醒，推送守卫以邮箱为准）",
            unmanagedLocalWarning = "⚠ 仓库级身份不是 Git Juggler 写入的，切换分支时可能被覆盖。",
            showLayers = "查看配置层级",
            hideLayers = "收起配置层级",
            layersUnavailable = "无法读取配置层级（Git 版本可能过旧）。",
            effective = "生效",
            nameEffective = "姓名生效",
            emailEffective = "邮箱生效",
            detachedHead = "分离 HEAD",
            remote = "远端",
            noRemote = "无",
            hooks = "钩子",
            guardOff = "关闭",
            ruleBrokenHint = "请在下方「分支规则」里重新选择有效身份（分支规则或兜底身份）。",
            previewPush = "预检推送",
            branchRules = "分支规则",
            addRule = "添加",
            noRulesHint = "还没有分支规则。未列出的分支使用兜底身份；未设置兜底时回退原有 / 全局身份。",
            addRuleForCurrent = "为当前分支添加规则",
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
            identityMode = "身份切换方式",
            modeHook = "Git 钩子",
            modeNative = "原生 includeIf",
            modeHookHint = "切换分支时由 post-checkout 写入身份",
            modeNativeHint = "Git 按当前分支读取 includeIf 配置；不再安装 post-checkout，推送守卫仍使用 pre-push",
            modeUnsupported = "当前 Git 版本不支持 includeIf onbranch（需要 2.36+）",
            notApplicable = "不适用",
            ruleSaved = "规则已保存",
            ruleDeleted = "规则已删除",
            fallbackIdentity = "兜底身份",
            fallbackHint = "未在下方列出的分支使用这个身份；不设置则回退仓库原有 / 全局身份。",
            fallbackSaved = "兜底身份已更新",
            remoteRules = "远端 URL 规则",
            remoteRulesNativeOnly = "远端 URL 规则仅在原生 includeIf 模式下生效；请先在上方切换「身份切换方式」。",
            remoteRulesHint = "按 remote URL 匹配；多条规则同时匹配时靠后的覆盖靠前；分支规则优先。",
            noRemoteRulesHint = "还没有远端规则。",
            remoteRuleSaved = "远端规则已保存",
            remoteRuleDeleted = "远端规则已删除",
            remoteRuleTitleAdd = "添加远端 URL 规则",
            remoteRuleTitleEdit = "编辑远端 URL 规则",
            remoteRulePattern = "URL 匹配模式",
            remoteRulePatternPlaceholder = "git@github.com:my-company/**",
            remoteRulePatternHint = "支持 Git glob：*、?、**/、/**；SSH 和 HTTPS 是不同 URL。",
            remoteRuleDuplicate = "该模式已有规则",
            remoteRulePatternRequired = "请输入匹配模式",
            remoteRuleUseUrl = "使用当前仓库远端 URL",
            remoteRuleNoUrls = "当前仓库没有远端 URL",
            remoteRuleDeleteTitle = "删除远端规则",
            projectAdded = "项目已添加",
            projectPathUpdated = "项目路径已更新",
            projectRemoved = "项目已移除",
            repairSuccess = "已修复并应用当前分支身份",
        )

    override val status =
        StatusStrings(
            ok = "一切正常",
            noRule = "当前分支没有规则，会使用全局身份",
            brokenRule = "当前分支的规则或兜底身份引用了已删除或已禁用的身份",
            hookMissing = "同步未完成：钩子或 includeIf 配置缺失或过旧",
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
            addTitle = "添加项目",
            editTitle = "修改项目路径",
            pathLabel = "仓库路径",
            pathPlaceholder = "D:\\projects\\my-repo 或 ~/projects/my-repo",
            pathRequired = "路径不能为空",
            invalidRepo = "该目录不是有效的 Git 仓库",
            alreadyExists = "项目已存在",
            pickFolder = "选择文件夹…",
            pickerTitle = "选择 Git 仓库",
            confirmAdd = "添加",
            confirmSave = "保存",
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
            noIdentities = "还没有可用身份，请先在「身份」里创建。",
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
            add = "添加身份",
            deleteTitle = "删除身份",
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
        )

    override val settings =
        SettingsStrings(
            title = "设置",
            theme = "主题",
            themeSystem = "跟随系统",
            themeLight = "亮色",
            themeDark = "暗色",
            syncOnLaunch = "启动时自动同步",
            syncOnLaunchHint = "重新安装钩子并应用当前分支身份",
            autoRefresh = "自动刷新",
            autoRefreshHint = "窗口在前台时监听分支和配置变化（.git/HEAD、config、hooks）",
            configFile = "配置文件",
            maintenance = "维护",
            syncAll = "立即同步所有项目",
            syncing = "同步中…",
            exportConfig = "导出配置…",
            importConfig = "导入配置…",
            openConfigDir = "打开配置目录",
            openLog = "打开日志",
            exportTitle = "导出配置",
            importTitle = "选择要导入的配置",
            importConfirmTitle = "确认导入配置",
            importConfirmButton = "导入并替换",
            language = "语言",
            languageSystem = "跟随系统",
            languageZh = "简体中文",
            languageEn = "English",
        )

    override val diagnostics =
        DiagnosticsStrings(
            title = "诊断",
            project = "项目",
            statusLoading = "读取中",
            validPath = "路径有效",
            currentBranch = "当前分支",
            detachedHead = "分离 HEAD",
            remote = "远端",
            none = "无",
            expectedIdentity = "期望身份",
            noRule = "无规则",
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
            identityMode = "身份模式",
            includeIf = "includeIf 配置",
            remoteUrls = "远端 URL",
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
            hookNotBound = "项目未绑定到 Git Juggler",
            hookNoRules = "项目还没有分支规则或兜底身份",
            hookCannotCreateDir = "无法创建 hooks 目录",
            hookIncludeIfUnsupported = "当前 Git 版本不支持 includeIf onbranch（需要 2.36+）",
            hookUnexpected = "安装/卸载钩子失败",
            repoInvalid = "路径不存在或不是 Git 仓库",
            repoReadFailed = "读取仓库信息失败",
            repoDetachedHead = "处于分离 HEAD，无法确定当前分支",
            uninstallSuccess = "已卸载 Git Juggler 钩子",
            repairFailed = "修复失败",
            importUnreadable = "无法读取所选文件",
            importInvalidJson = "不是有效的 JSON 配置",
            importUnsupportedVersion = "配置来自更新版本，当前版本无法导入",
            importDuplicateProject = "配置中包含重复的项目路径",
            importDuplicateIdentity = "配置中包含重复的身份 ID",
            importInvalidContent = "配置内容不完整或格式不正确",
        )

    override fun identityModeSwitched(mode: IdentityMode) = "已切换到「${identityModeLabel(mode)}」模式"

    override fun guardModeChanged(mode: GuardMode) = "推送守卫已改为「${guardModeLabel(mode)}」"

    override fun loadFailedBody(error: String) = "错误: $error"

    override fun logPath(path: String) = "日志: $path"

    override fun crashMessage(
        logPath: String,
        message: String?,
    ) = "Git Juggler 发生错误，详情见日志：\n$logPath\n\n${message ?: ""}"

    override fun updatedAgo(seconds: Long): String =
        when {
            seconds < 5 -> "刚刚"
            seconds < 60 -> "$seconds 秒前"
            seconds < 3600 -> "${seconds / 60} 分钟前"
            else -> "${seconds / 3600} 小时前"
        }

    override fun rulesUsage(count: Int) = if (count == 0) identityDialog.unused else "被 $count 条规则使用"

    override fun syncedProjects(count: Int) = "已同步 $count 个项目"

    override fun hookVersionMismatch(
        actual: Int,
        current: Int,
    ) = "钩子版本 $actual，当前版本 $current"

    override fun checkedCommits(count: Int) = "待检查提交：$count 条"

    override fun violationCount(count: Int) = "发现 $count 条不符："

    override fun nameWarningCount(count: Int) = "有 $count 条提交姓名不一致（仅提醒，守卫以邮箱为准）。"

    override fun remainingViolations(count: Int) = "还有 $count 条未显示。"

    override fun projectRemoveConfirm(path: String) = "从 Git Juggler 移除「$path」并卸载钩子吗？\n仓库本身不会被删除。"

    override fun ruleDeleteConfirm(branch: String) = "删除「$branch」的规则吗？该分支会回退到仓库原有或全局身份。"

    override fun remoteRuleDeleteConfirm(pattern: String) = "删除远端规则「$pattern」吗？"

    override fun identityDeleteConfirm(
        name: String,
        usage: Int,
    ): String =
        if (usage == 0) {
            "确定删除「$name」吗？"
        } else {
            "确定删除「$name」吗？它正被 $usage 条规则使用，删除后这些规则会显示「身份已失效」。"
        }

    override fun saveFailed(detail: String) = "保存失败：$detail"

    override fun refreshFailed(detail: String) = "刷新失败：$detail"

    override fun hookError(error: HookError): String =
        when (error) {
            HookError.InvalidRepo -> errors.hookInvalidRepo
            HookError.NotBound -> errors.hookNotBound
            HookError.NoRules -> errors.hookNoRules
            is HookError.CannotCreateHooksDir -> "${errors.hookCannotCreateDir}：${error.path}"
            is HookError.HooksPathOutside ->
                "core.hooksPath 指向仓库外（${error.path}）。多个仓库共用同一 hooks 目录时会互相覆盖，" +
                    "请改成仓库内的目录，或先取消 core.hooksPath。"
            HookError.IncludeIfUnsupported -> errors.hookIncludeIfUnsupported
            is HookError.Unexpected -> "${errors.hookUnexpected}：${error.detail}"
        }

    override fun repoError(error: RepoError): String =
        when (error) {
            RepoError.InvalidRepo -> errors.repoInvalid
            RepoError.ReadFailed -> errors.repoReadFailed
            RepoError.DetachedHead -> errors.repoDetachedHead
        }

    override fun importError(error: ImportError): String =
        when (error) {
            ImportError.Unreadable -> errors.importUnreadable
            ImportError.InvalidJson -> errors.importInvalidJson
            is ImportError.UnsupportedVersion -> "${errors.importUnsupportedVersion}（${error.version}）"
            is ImportError.DuplicateProject -> "${errors.importDuplicateProject}：${error.path}"
            is ImportError.DuplicateIdentity -> "${errors.importDuplicateIdentity}：${error.id}"
            ImportError.InvalidContent -> errors.importInvalidContent
        }

    override fun exportSuccess(path: String) = "已导出到：$path"

    override fun exportFailed(detail: String) = "导出失败：$detail"

    override fun importConfirmBody(
        identities: Int,
        projects: Int,
        rules: Int,
    ) = "将导入 $identities 个身份、$projects 个项目、$rules 条规则。\n" +
        "当前配置会先备份为 settings.json.bak-<时间戳>，然后被替换。"

    override fun importSuccess(
        identities: Int,
        projects: Int,
    ) = "已导入 $identities 个身份、$projects 个项目"

    override fun importFailed(detail: String) = "导入失败：$detail"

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
