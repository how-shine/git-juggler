package org.howshine.gitjuggler.i18n

import org.howshine.gitjuggler.model.ConfigScope
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.RepoHealth
import org.howshine.gitjuggler.util.HookError
import org.howshine.gitjuggler.util.RepoError

object EnStrings : Strings() {
    override val common =
        CommonStrings(
            cancel = "Cancel",
            save = "Save",
            delete = "Delete",
            close = "Close",
            details = "Details",
            retry = "Retry",
            add = "Add",
            remove = "Remove",
            uninstall = "Uninstall",
            edit = "Edit",
            notSet = "Not set",
            yes = "Yes",
            no = "No",
            disabled = "Disabled",
            disable = "Disable",
            copyDiagnostics = "Diagnostics",
            repair = "Repair",
            addProject = "Add repository",
            settings = "Settings",
            identities = "Identities",
            copy = "Copy",
            copied = "Copied",
            copyFailed = "Copy failed",
            clear = "Clear",
            managedSuffix = " · managed by Git Juggler",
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
            title = "Repositories",
            addProject = "Add repository",
            empty = "No repositories yet",
            emptyHint = "Add a Git repository and bind identities to branches.",
            firstIdentityHint = "First: create an identity",
            noMatches = "No matching repositories",
            searchPlaceholder = "Search repositories, branches, identities",
            notConfigured = "No rule",
            actualIdentity = "Actual identity",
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
            removeProject = "Remove repository",
            expected = "Expected",
            actual = "Actual",
            expectedUnavailable = "Rule or repository default identity unavailable",
            expectedNoRule = "No matching rule (uses existing local or global identity)",
            expectedDetachedHead = "Detached HEAD (identity not switched automatically)",
            source = "Effective config",
            managedHint = "Updated automatically by Git Juggler on branch switch",
            identityMatches = "Matches",
            emailMismatch = "Email mismatch",
            nameMismatchBadge = "Name mismatch",
            nameMismatchHint = "Name differs from the rule (informational only; the push guard checks email).",
            unmanagedLocalWarning = "⚠ The repository-level identity was not written by Git Juggler and may be overwritten when switching branches.",
            detachedHead = "Detached HEAD",
            remote = "Remote",
            noRemote = "None",
            hooks = "Hooks",
            hooksNotEnabled = "Not enabled (installed after a rule is added)",
            guardOff = "Off",
            ruleBrokenHint = "Pick valid identities under \"Branch rules\" below (branch rule or repository default identity).",
            previewPush = "Preview push",
            branchRules = "Branch rules",
            addRule = "Add",
            noRulesHint = "No branch rules yet. Click \"Add\" above to create one.",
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
            ruleSaved = "Rule saved",
            ruleDeleted = "Rule deleted",
            fallbackIdentity = "Repository default identity",
            fallbackHint = "Branches in this repository not listed below use this identity; when unset, the repository's existing local or global identity is used.",
            fallbackSaved = "Repository default identity updated",
            projectAdded = "Repository added",
            projectPathUpdated = "Repository path updated",
            projectRemoved = "Repository removed",
            repairSuccess = "Repaired and applied the current branch identity",
            pushUsernameTitle = "Git push username",
            pushUsernameDescription =
                "Used by credential helpers to choose the account for HTTP(S) pushes. Writes the repository-local credential.<scheme>://<host>.username only; global config is unchanged, and the original value is restored when the repository is removed.",
            pushUsernameHint = "The host usually matches the repository remote, e.g. github.com or gitlab.com; the username is the login name for that host, not an email or commit display name.",
            pushSchemeLabel = "Scheme",
            pushHostLabel = "Push host",
            pushHostPlaceholder = "e.g. gitlab.com",
            pushHostValidationError = "Host is required and cannot contain whitespace, paths, or @",
            pushUsernameLabel = "Username",
            pushUsernamePlaceholder = "Enter the login name for this host",
            pushUsernameSetAction = "Set",
            pushUsernameEditAction = "Edit",
            pushUsernameSaved = "Git push username updated",
            pushUsernameValidationError = "Username is required and cannot contain whitespace or control characters",
            pushUsernameLoading = "Reading existing configuration…",
            pushUsernameManaged = "Managed by Git Juggler",
            pushUsernameExisting = "Current Git config (unmanaged)",
        )

    override val status =
        StatusStrings(
            ok = "All good",
            noRule = "No rule for the current branch; using the existing local or global identity",
            detachedHead = "Detached HEAD; identity is not switched automatically",
            brokenRule = "The branch rule or repository default identity references a deleted or disabled identity",
            hookMissing = "Out of sync: hooks missing or outdated",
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
            addTitle = "Add repository",
            editTitle = "Edit repository path",
            pathLabel = "Repository path",
            pathPlaceholder = "D:\\projects\\my-repo or ~/projects/my-repo",
            pathRequired = "Path is required",
            invalidRepo = "Not a valid Git repository",
            alreadyExists = "Repository already exists",
            pickFolder = "Choose folder…",
            pickerTitle = "Choose Git repository",
            confirmAdd = "Add",
            confirmSave = "Save",
        )

    override val directoryPicker =
        DirectoryPickerStrings(
            up = "Up",
            pathLabel = "Path",
            go = "Go",
            home = "Home",
            hint = "Click to select a folder, double-click to open; Git repositories are marked.",
            emptyFolder = "No subfolders here",
            gitRepo = "Git repo",
            chooseCurrent = "Choose this folder",
            notFound = "Directory not found",
            notDirectory = "Not a directory",
            unreadable = "Cannot read this directory",
            emptyPath = "Enter a path",
            invalidPath = "Cannot resolve this path",
            showHidden = "Show hidden folders",
            isRepoHint = "This folder is a Git repository and can be selected.",
            notRepoHint = "Not a Git repository; double-click a folder to look inside.",
            selectedRepo = "Git repository selected.",
            selectedNotRepo = "The selected folder is not a Git repository.",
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
            noIdentities = "No identities yet. Create one first.",
            createIdentity = "Create identity",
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
            emptyHint = "No identities yet. Click \"Add identity\" below to create one.",
            add = "Add identity",
            deleteTitle = "Delete identity",
            disableTitle = "Disable identity",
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
            viewDetails = "Details",
        )

    override val settings =
        SettingsStrings(
            title = "Settings",
            theme = "Theme",
            themeSystem = "System",
            themeLight = "Light",
            themeDark = "Dark",
            configFile = "Configuration file",
            maintenance = "Maintenance",
            syncAll = "Sync all repositories now",
            syncing = "Syncing…",
            openConfigDir = "Open config folder",
            openLog = "Open log",
            language = "Language",
            languageSystem = "System",
            languageZh = "简体中文",
            languageEn = "English",
            about = "About",
            license = "License: MIT",
            openRepo = "GitHub repository",
            openLicense = "View license",
            checkUpdate = "Check for updates",
            checkingUpdate = "Checking…",
            openReleasePage = "Open download page",
            updateNoRelease = "No published release yet.",
        )

    override val diagnostics =
        DiagnosticsStrings(
            project = "Repository",
            validPath = "Path valid",
            currentBranch = "Current branch",
            detachedHead = "Detached HEAD",
            remote = "Remote",
            none = "None",
            expectedIdentity = "Expected identity",
            noRule = "No matching rule",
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
            remoteUrls = "Remote URLs",
            appVersion = "App version",
            environment = "Environment",
            copied = "Diagnostics copied",
            title = "Diagnostics",
            copyAll = "Copy all",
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
            hookNotBound = "Repository is not bound to Git Juggler",
            hookNoRules = "Repository has no branch rules or default identity",
            hookCannotCreateDir = "Cannot create hooks directory",
            hookUnexpected = "Hook install/uninstall failed",
            repoInvalid = "Path does not exist or is not a Git repository",
            repoReadFailed = "Failed to read repository information",
            repoDetachedHead = "Detached HEAD; cannot determine the current branch",
            uninstallSuccess = "Git Juggler hooks removed",
            repairFailed = "Repair failed",
        )

    override fun guardModeChanged(mode: GuardMode) = "Push guard: ${guardModeLabel(mode)}"

    override fun loadFailedBody(error: String) = "Error: $error"

    override fun logPath(path: String) = "Log: $path"

    override fun expectedFromBranchRule(
        branch: String,
        identity: String,
    ) = "From branch rule $branch · $identity"

    override fun expectedFromFallback(identity: String) = "From repository default identity · $identity"

    override fun pushUsernameUseCommitUser(name: String) = "Use current commit username ($name)"

    override fun crashMessage(
        logPath: String,
        message: String?,
    ) = "Git Juggler encountered an error. See the log:\n$logPath\n\n${message ?: ""}"

    override fun identityUsage(
        branchRules: Int,
        fallbacks: Int,
    ): String =
        when {
            branchRules == 0 && fallbacks == 0 -> {
                identityDialog.unused
            }

            fallbacks == 0 -> {
                "Used by $branchRules ${if (branchRules == 1) "rule" else "rules"}"
            }

            branchRules == 0 -> {
                "Default identity for $fallbacks ${if (fallbacks == 1) "repository" else "repositories"}"
            }

            else -> {
                "Used by $branchRules ${if (branchRules == 1) "rule" else "rules"} · " +
                    "default identity for $fallbacks ${if (fallbacks == 1) "repository" else "repositories"}"
            }
        }

    override fun identityUsageTitle(name: String) = "\"$name\" usage"

    override fun identityBranchUsage(branch: String) = "Branch rule $branch"

    override fun syncedProjects(count: Int) = if (count == 1) "Synced 1 repository" else "Synced $count repositories"

    override fun startupSyncFailedCount(count: Int) = "Startup sync failed for $count ${if (count == 1) "repository" else "repositories"}; see the log for details."

    override fun updateUpToDate(current: String) = "You're up to date (v$current)."

    override fun updateAvailable(
        latest: String,
        current: String,
    ) = "New version v$latest is available (current: v$current)."

    override fun updateCheckFailed(detail: String?) = if (detail.isNullOrBlank()) "Update check failed." else "Update check failed: $detail"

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

    override fun ruleDeleteConfirm(branch: String) = "Delete the rule for \"$branch\"? The branch will then use the repository default identity or the repository's existing local / global identity."

    override fun locatedRepoRoot(path: String) = "Located Git repository root: $path"

    private fun usagePhrase(
        branchRules: Int,
        fallbacks: Int,
    ): String =
        buildList {
            if (branchRules > 0) add("$branchRules ${if (branchRules == 1) "rule" else "rules"}")
            if (fallbacks > 0) add("$fallbacks ${if (fallbacks == 1) "repository default identity" else "repository default identities"}")
        }.joinToString(" and ")

    override fun identityDeleteConfirm(
        name: String,
        branchRules: Int,
        fallbacks: Int,
    ): String =
        if (branchRules == 0 && fallbacks == 0) {
            "Delete \"$name\"?"
        } else {
            "Delete \"$name\"? It is used by ${usagePhrase(branchRules, fallbacks)}; " +
                "those rules will show \"Identity unavailable\"."
        }

    override fun identityDisableConfirm(
        name: String,
        branchRules: Int,
        fallbacks: Int,
    ): String =
        if (branchRules == 0 && fallbacks == 0) {
            "Disable \"$name\"?"
        } else {
            "Disable \"$name\"? It is used by ${usagePhrase(branchRules, fallbacks)}; " +
                "those rules will show \"Identity disabled\"."
        }

    override fun saveFailed(detail: String) = "Save failed: $detail"

    override fun refreshFailed(detail: String) = "Refresh failed: $detail"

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
                "${errors.hookCannotCreateDir}: ${error.path}"
            }

            is HookError.HooksPathOutside -> {
                "core.hooksPath points outside the repository (${error.path}). Multiple repositories sharing " +
                    "the same hooks directory would overwrite each other; move it inside the repository or unset core.hooksPath."
            }

            is HookError.Unexpected -> {
                "${errors.hookUnexpected}: ${error.detail}"
            }
        }

    override fun repoError(error: RepoError): String =
        when (error) {
            RepoError.InvalidRepo -> errors.repoInvalid
            RepoError.ReadFailed -> errors.repoReadFailed
            RepoError.DetachedHead -> errors.repoDetachedHead
        }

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
