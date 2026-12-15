package com.github.howshine.gitjuggler.i18n

import com.github.howshine.gitjuggler.model.ConfigScope
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.IdentityMode
import com.github.howshine.gitjuggler.model.RepoHealth
import com.github.howshine.gitjuggler.util.HookError
import com.github.howshine.gitjuggler.util.ImportError
import com.github.howshine.gitjuggler.util.RepoError

object EnStrings : Strings() {
    override val common =
        CommonStrings(
            cancel = "Cancel",
            save = "Save",
            delete = "Delete",
            close = "Close",
            retry = "Retry",
            refresh = "Refresh",
            add = "Add",
            remove = "Remove",
            uninstall = "Uninstall",
            edit = "Edit",
            none = "None",
            notSet = "Not set",
            yes = "Yes",
            no = "No",
            enabled = "Enabled",
            disabled = "Disabled",
            current = "Current",
            effective = "Effective",
            openFolder = "Open folder",
            diagnostics = "Diagnostics",
            repair = "Repair",
            addProject = "Add project",
            settings = "Settings",
            identities = "Identities",
            search = "Search",
            sortAdded = "Sort: Added",
            sortName = "Sort: Name",
            copy = "Copy",
            copied = "Copied",
            managedSuffix = " · managed",
            manualSuffix = " · manual",
        )

    override val app =
        AppStrings(
            loadFailedTitle = "⚠️ Failed to load configuration",
            resetHint = "Reset backs up the broken file as settings.json.bak-<timestamp> and writes an empty configuration.",
            resetButton = "Back up and reset",
            crashTitle = "Git Juggler error",
            startupSyncFailed = "Startup sync failed",
        )

    override val sidebar =
        SidebarStrings(
            title = "Projects",
            addProject = "Add project",
            empty = "No projects yet",
            emptyHint = "Add a Git repository and bind identities to branches.",
            firstIdentityHint = "First: create an identity",
            noMatches = "No matching projects",
            searchPlaceholder = "Search projects",
            notConfigured = "Not configured",
            noRemote = "No remote",
        )

    override val detail =
        DetailStrings(
            currentBranch = "Current branch",
            refresh = "Refresh",
            more = "More",
            editPath = "Edit path",
            openFolder = "Open folder",
            uninstallHooks = "Uninstall hooks",
            uninstallConfirm = "The repository will no longer switch identities automatically, and the push guard will be removed. Continue?",
            removeProject = "Remove project",
            expected = "Expected",
            actual = "Actual",
            expectedUnavailable = "Rule or fallback identity unavailable",
            expectedNoRule = "No matching rule (global identity)",
            identity = "Identity",
            source = "Source",
            nameMismatchHint = "Name differs from the rule (informational only; the push guard checks email).",
            unmanagedLocalWarning = "⚠ The repository-level identity was not written by Git Juggler and may be overwritten when switching branches.",
            showLayers = "Show identity scopes",
            hideLayers = "Hide identity scopes",
            layersUnavailable = "Cannot read identity scopes (Git may be too old).",
            effective = "Effective",
            nameEffective = "Name effective",
            emailEffective = "Email effective",
            detachedHead = "Detached HEAD",
            remote = "Remote",
            noRemote = "None",
            hooks = "Hooks",
            guardOff = "Off",
            ruleBrokenHint = "Pick valid identities under \"Branch rules\" below (branch rule or fallback).",
            previewPush = "Preview push",
            branchRules = "Branch rules",
            addRule = "Add",
            noRulesHint = "No branch rules yet. Unlisted branches use the fallback identity, or the repository/global identity if unset.",
            addRuleForCurrent = "Add a rule for the current branch",
            columnBranch = "Branch",
            columnIdentity = "Identity",
            columnState = "State",
            stateNoIdentity = "No identity",
            stateIdentityMissing = "Identity missing",
            stateIdentityDisabled = "Identity disabled",
            stateCurrent = "Current",
            stateEffective = "Effective",
            guardTitle = "Push guard",
            guardDescription = "Checks the author/committer of commits being pushed and blocks the push on mismatch. Bypass: git push --no-verify",
            guardNeedsRules = "Add a branch rule first; the guard has nothing to check otherwise.",
            guardBlock = "Block",
            guardWarn = "Warn only",
            guardOffLabel = "Off",
            identityMode = "Identity switching",
            modeHook = "Git hooks",
            modeNative = "Native includeIf",
            modeHookHint = "post-checkout writes the identity when switching branches",
            modeNativeHint = "Git reads includeIf config for the current branch; post-checkout is no longer installed, the push guard still uses pre-push",
            modeUnsupported = "This Git version does not support includeIf onbranch (requires 2.36+)",
            notApplicable = "N/A",
            ruleSaved = "Rule saved",
            ruleDeleted = "Rule deleted",
            fallbackIdentity = "Fallback identity",
            fallbackHint = "Branches not listed below use this identity; leave unset to fall back to the repository/global identity.",
            fallbackSaved = "Fallback identity updated",
            remoteRules = "Remote URL rules",
            remoteRulesNativeOnly = "Remote URL rules only apply in native includeIf mode; switch \"Identity switching\" above first.",
            remoteRulesHint = "Matched against remote URLs; if several rules match, later ones win; branch rules take precedence.",
            noRemoteRulesHint = "No remote URL rules yet.",
            remoteRuleSaved = "Remote URL rule saved",
            remoteRuleDeleted = "Remote URL rule deleted",
            remoteRuleTitleAdd = "Add remote URL rule",
            remoteRuleTitleEdit = "Edit remote URL rule",
            remoteRulePattern = "URL pattern",
            remoteRulePatternPlaceholder = "git@github.com:my-company/**",
            remoteRulePatternHint = "Supports Git glob: *, ?, **/, /**; SSH and HTTPS are different URLs.",
            remoteRuleDuplicate = "A rule with this pattern already exists",
            remoteRulePatternRequired = "Pattern is required",
            remoteRuleUseUrl = "Use current remote URL",
            remoteRuleNoUrls = "This repository has no remote URLs",
            remoteRuleDeleteTitle = "Delete remote URL rule",
            projectAdded = "Project added",
            projectPathUpdated = "Project path updated",
            projectRemoved = "Project removed",
            repairSuccess = "Repaired and applied the current branch identity",
        )

    override val status =
        StatusStrings(
            ok = "All good",
            noRule = "No rule for the current branch; using the global identity",
            brokenRule = "The branch rule or fallback identity references a deleted or disabled identity",
            hookMissing = "Out of sync: hooks or includeIf config missing or outdated",
            drift = "Actual identity does not match the rule",
            invalid = "Path does not exist or is not a Git repository",
            scopeSystem = "system",
            scopeGlobal = "Global",
            scopeLocal = "Repo local",
            scopeWorktree = "Worktree",
            scopeCommand = "Command",
            scopeUnknown = "Unknown",
            mixedScopes = "Mixed scopes",
        )

    override val addProject =
        AddProjectStrings(
            addTitle = "Add project",
            editTitle = "Edit project path",
            pathLabel = "Repository path",
            pathPlaceholder = "D:\\projects\\my-repo or ~/projects/my-repo",
            pathRequired = "Path is required",
            invalidRepo = "Not a valid Git repository",
            alreadyExists = "Project already exists",
            pickFolder = "Choose folder…",
            pickerTitle = "Choose Git repository",
            confirmAdd = "Add",
            confirmSave = "Save",
        )

    override val ruleDialog =
        RuleDialogStrings(
            addTitle = "Add branch rule",
            editTitle = "Edit rule",
            branch = "Branch",
            loading = "Loading…",
            selectBranch = "Select branch",
            noBranches = "No local branches available.",
            editHint = "Changing the branch also updates the old branch's rule on save.",
            identity = "Identity",
            selectIdentity = "Select identity",
            noIdentities = "No identities yet. Create one under Identities first.",
            errorSelectBranch = "Select a branch",
            errorSelectIdentity = "Select an identity",
            errorDuplicate = "A rule for this branch already exists",
            deleteRule = "Delete rule",
        )

    override val identityDialog =
        IdentityDialogStrings(
            title = "Identities",
            disabled = "Disabled",
            unused = "Unused",
            add = "Add identity",
            deleteTitle = "Delete identity",
            formAddTitle = "Add identity",
            formEditTitle = "Edit identity",
            displayName = "Display name",
            displayNamePlaceholder = "e.g. Work / Personal",
            userName = "user.name",
            userEmail = "user.email",
            enable = "Enabled",
            validationError = "All three fields are required and cannot contain control characters",
            saved = "Saved",
            deleted = "Deleted",
        )

    override val settings =
        SettingsStrings(
            title = "Settings",
            theme = "Theme",
            themeSystem = "System",
            themeLight = "Light",
            themeDark = "Dark",
            syncOnLaunch = "Sync on launch",
            syncOnLaunchHint = "Reinstall hooks and apply the current branch identity",
            autoRefresh = "Auto refresh",
            autoRefreshHint = "Watch branch and config changes while the window is focused (.git/HEAD, config, hooks)",
            configFile = "Configuration file",
            maintenance = "Maintenance",
            syncAll = "Sync all projects now",
            syncing = "Syncing…",
            exportConfig = "Export configuration…",
            importConfig = "Import configuration…",
            openConfigDir = "Open config folder",
            openLog = "Open log",
            exportTitle = "Export configuration",
            importTitle = "Choose configuration to import",
            importConfirmTitle = "Confirm import",
            importConfirmButton = "Import and replace",
            language = "Language",
            languageSystem = "System",
            languageZh = "简体中文",
            languageEn = "English",
        )

    override val diagnostics =
        DiagnosticsStrings(
            title = "Diagnostics",
            project = "Project",
            statusLoading = "Loading",
            validPath = "Path valid",
            currentBranch = "Current branch",
            detachedHead = "Detached HEAD",
            remote = "Remote",
            none = "None",
            expectedIdentity = "Expected identity",
            noRule = "No rule",
            actualIdentity = "Actual identity",
            nameMatches = "Name matches",
            nameMatchesHint = "informational only; the guard checks email",
            managed = "Managed",
            identityLayers = "Identity scopes",
            emptyLayers = "(none)",
            effective = "effective",
            effectiveName = "name effective",
            effectiveEmail = "email effective",
            postCheckout = "post-checkout",
            prePush = "pre-push",
            installed = "Installed",
            notInstalled = "Not installed",
            hookVersion = "Hook version",
            ruleStatus = "Rule status",
            normal = "Normal",
            broken = "Identity unavailable",
            health = "Health",
            configFile = "Configuration file",
            log = "Log",
            hooksDir = "Hooks directory",
            gitVersion = "Git version",
            identityMode = "Identity mode",
            includeIf = "includeIf config",
            remoteUrls = "Remote URLs",
        )

    override val pushPreview =
        PushPreviewStrings(
            title = "Preview push",
            targetBranch = "Target branch",
            selectBranch = "Select branch",
            hint = "By default checks the same-name remote of the current branch; change it to the branch you will actually push to.",
            loading = "Reading commits…",
            expectedIdentity = "Expected identity",
            noRule = "No rule (the guard will skip)",
            baseRef = "Comparing against",
            scopeNewBranch = "Scope: commits not present on any remote (treated as a new branch)",
            fetchHint = "Based on local remote-tracking refs and may be stale; run git fetch first.",
            noRuleNotice = "No rule for the target branch; the push guard will not check these commits.",
            noViolations = "No identity mismatches found.",
            fixTitle = "Fix",
            bypassHint = "To push anyway:",
            author = "Author",
            committer = "Committer",
            recheck = "Recheck",
        )

    override val errors =
        ErrorStrings(
            hookInvalidRepo = "Path does not exist or is not a Git repository",
            hookNotBound = "Project is not bound to Git Juggler",
            hookNoRules = "Project has no branch rules or fallback identity",
            hookCannotCreateDir = "Cannot create hooks directory",
            hookIncludeIfUnsupported = "This Git version does not support includeIf onbranch (requires 2.36+)",
            hookUnexpected = "Hook install/uninstall failed",
            repoInvalid = "Path does not exist or is not a Git repository",
            repoReadFailed = "Failed to read repository information",
            repoDetachedHead = "Detached HEAD; cannot determine the current branch",
            uninstallSuccess = "Git Juggler hooks removed",
            repairFailed = "Repair failed",
            importUnreadable = "Cannot read the selected file",
            importInvalidJson = "Not a valid JSON configuration",
            importUnsupportedVersion = "This configuration comes from a newer version and cannot be imported",
            importDuplicateProject = "The configuration contains duplicate project paths",
            importDuplicateIdentity = "The configuration contains duplicate identity IDs",
            importInvalidContent = "The configuration is incomplete or malformed",
        )

    override fun identityModeSwitched(mode: IdentityMode) = "Switched to ${identityModeLabel(mode)}"

    override fun guardModeChanged(mode: GuardMode) = "Push guard: ${guardModeLabel(mode)}"

    override fun loadFailedBody(error: String) = "Error: $error"

    override fun logPath(path: String) = "Log: $path"

    override fun crashMessage(
        logPath: String,
        message: String?,
    ) = "Git Juggler encountered an error. See the log:\n$logPath\n\n${message ?: ""}"

    override fun updatedAgo(seconds: Long): String =
        when {
            seconds < 5 -> "just now"
            seconds < 60 -> "$seconds ${if (seconds == 1L) "second" else "seconds"} ago"
            seconds < 3600 -> {
                val minutes = seconds / 60
                "$minutes ${if (minutes == 1L) "minute" else "minutes"} ago"
            }
            else -> {
                val hours = seconds / 3600
                "$hours ${if (hours == 1L) "hour" else "hours"} ago"
            }
        }

    override fun rulesUsage(count: Int) =
        when (count) {
            0 -> identityDialog.unused
            1 -> "Used by 1 rule"
            else -> "Used by $count rules"
        }

    override fun syncedProjects(count: Int) = if (count == 1) "Synced 1 project" else "Synced $count projects"

    override fun hookVersionMismatch(
        actual: Int,
        current: Int,
    ) = "Hook version $actual, current version $current"

    override fun checkedCommits(count: Int) = "Commits to check: $count"

    override fun violationCount(count: Int) = if (count == 1) "Found 1 mismatch:" else "Found $count mismatches:"

    override fun nameWarningCount(count: Int) =
        if (count == 1) {
            "1 commit has a name mismatch (informational only; the guard checks email)."
        } else {
            "$count commits have name mismatches (informational only; the guard checks email)."
        }

    override fun remainingViolations(count: Int) = "$count more not shown."

    override fun projectRemoveConfirm(path: String) = "Remove \"$path\" from Git Juggler and uninstall hooks?\nThe repository itself will not be deleted."

    override fun ruleDeleteConfirm(branch: String) = "Delete the rule for \"$branch\"? The branch will fall back to the repository or global identity."

    override fun remoteRuleDeleteConfirm(pattern: String) = "Delete remote URL rule \"$pattern\"?"

    override fun identityDeleteConfirm(
        name: String,
        usage: Int,
    ): String =
        if (usage == 0) {
            "Delete \"$name\"?"
        } else {
            "Delete \"$name\"? It is used by $usage ${if (usage == 1) "rule" else "rules"}; " +
                "those rules will show \"Identity unavailable\"."
        }

    override fun saveFailed(detail: String) = "Save failed: $detail"

    override fun refreshFailed(detail: String) = "Refresh failed: $detail"

    override fun hookError(error: HookError): String =
        when (error) {
            HookError.InvalidRepo -> errors.hookInvalidRepo
            HookError.NotBound -> errors.hookNotBound
            HookError.NoRules -> errors.hookNoRules
            is HookError.CannotCreateHooksDir -> "${errors.hookCannotCreateDir}: ${error.path}"
            is HookError.HooksPathOutside ->
                "core.hooksPath points outside the repository (${error.path}). Multiple repositories sharing " +
                    "the same hooks directory would overwrite each other; move it inside the repository or unset core.hooksPath."
            HookError.IncludeIfUnsupported -> errors.hookIncludeIfUnsupported
            is HookError.Unexpected -> "${errors.hookUnexpected}: ${error.detail}"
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
            is ImportError.UnsupportedVersion -> "${errors.importUnsupportedVersion} (${error.version})"
            is ImportError.DuplicateProject -> "${errors.importDuplicateProject}: ${error.path}"
            is ImportError.DuplicateIdentity -> "${errors.importDuplicateIdentity}: ${error.id}"
            ImportError.InvalidContent -> errors.importInvalidContent
        }

    override fun exportSuccess(path: String) = "Exported to: $path"

    override fun exportFailed(detail: String) = "Export failed: $detail"

    override fun importConfirmBody(
        identities: Int,
        projects: Int,
        rules: Int,
    ) = "This will import $identities ${if (identities == 1) "identity" else "identities"}, " +
        "$projects ${if (projects == 1) "project" else "projects"} and " +
        "$rules ${if (rules == 1) "rule" else "rules"}.\n" +
        "The current configuration will be backed up as settings.json.bak-<timestamp> and then replaced."

    override fun importSuccess(
        identities: Int,
        projects: Int,
    ) = "Imported $identities ${if (identities == 1) "identity" else "identities"} and " +
        "$projects ${if (projects == 1) "project" else "projects"}"

    override fun importFailed(detail: String) = "Import failed: $detail"

    override fun openFailed(path: String) = "Cannot open: $path"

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
