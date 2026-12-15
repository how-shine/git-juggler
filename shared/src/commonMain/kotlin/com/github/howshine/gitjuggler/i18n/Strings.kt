package com.github.howshine.gitjuggler.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.github.howshine.gitjuggler.model.ConfigScope
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.IdentityMode
import com.github.howshine.gitjuggler.model.RepoHealth
import com.github.howshine.gitjuggler.util.HookError
import com.github.howshine.gitjuggler.util.ImportError
import com.github.howshine.gitjuggler.util.RepoError

/** 一整套界面文案。中文和英文各实现一份，漏实现会编译失败。 */
abstract class Strings {
    abstract val common: CommonStrings
    abstract val app: AppStrings
    abstract val sidebar: SidebarStrings
    abstract val detail: DetailStrings
    abstract val status: StatusStrings
    abstract val addProject: AddProjectStrings
    abstract val ruleDialog: RuleDialogStrings
    abstract val identityDialog: IdentityDialogStrings
    abstract val settings: SettingsStrings
    abstract val diagnostics: DiagnosticsStrings
    abstract val pushPreview: PushPreviewStrings
    abstract val errors: ErrorStrings

    abstract fun identityModeSwitched(mode: IdentityMode): String

    abstract fun guardModeChanged(mode: GuardMode): String

    abstract fun loadFailedBody(error: String): String

    abstract fun logPath(path: String): String

    abstract fun crashMessage(
        logPath: String,
        message: String?,
    ): String

    abstract fun updatedAgo(seconds: Long): String

    abstract fun rulesUsage(count: Int): String

    abstract fun syncedProjects(count: Int): String

    abstract fun hookVersionMismatch(
        actual: Int,
        current: Int,
    ): String

    abstract fun checkedCommits(count: Int): String

    abstract fun violationCount(count: Int): String

    abstract fun nameWarningCount(count: Int): String

    abstract fun remainingViolations(count: Int): String

    abstract fun projectRemoveConfirm(path: String): String

    abstract fun ruleDeleteConfirm(branch: String): String

    abstract fun remoteRuleDeleteConfirm(pattern: String): String

    abstract fun identityDeleteConfirm(
        name: String,
        usage: Int,
    ): String

    abstract fun saveFailed(detail: String): String

    abstract fun refreshFailed(detail: String): String

    abstract fun hookError(error: HookError): String

    abstract fun repoError(error: RepoError): String

    abstract fun importError(error: ImportError): String

    abstract fun exportSuccess(path: String): String

    abstract fun exportFailed(detail: String): String

    abstract fun importConfirmBody(
        identities: Int,
        projects: Int,
        rules: Int,
    ): String

    abstract fun importSuccess(
        identities: Int,
        projects: Int,
    ): String

    abstract fun importFailed(detail: String): String

    abstract fun openFailed(path: String): String

    abstract fun scopeLabel(scope: ConfigScope): String

    abstract fun healthTitle(health: RepoHealth): String

    fun identityModeLabel(mode: IdentityMode): String =
        when (mode) {
            IdentityMode.HOOK -> detail.modeHook
            IdentityMode.INCLUDE_IF -> detail.modeNative
        }

    fun hookMessage(error: HookError?): String = error?.let { hookError(it) } ?: common.notSet

    fun guardModeLabel(mode: GuardMode): String =
        when (mode) {
            GuardMode.BLOCK -> detail.guardBlock
            GuardMode.WARN -> detail.guardWarn
            GuardMode.OFF -> detail.guardOffLabel
        }

    /** 状态徽章：例如「仓库 local · 托管」/「Repo local · managed」。 */
    fun scopeBadge(
        scope: ConfigScope?,
        managed: Boolean,
        mixed: Boolean,
    ): String {
        if (mixed) return status.mixedScopes
        if (scope == null) return common.notSet
        val base = scopeLabel(scope)
        val suffix =
            when (scope) {
                ConfigScope.LOCAL, ConfigScope.WORKTREE -> if (managed) common.managedSuffix else common.manualSuffix
                else -> ""
            }
        return base + suffix
    }
}

val LocalStrings = staticCompositionLocalOf<Strings> { ZhStrings }

data class CommonStrings(
    val cancel: String,
    val save: String,
    val delete: String,
    val close: String,
    val retry: String,
    val refresh: String,
    val add: String,
    val remove: String,
    val uninstall: String,
    val edit: String,
    val none: String,
    val notSet: String,
    val yes: String,
    val no: String,
    val enabled: String,
    val disabled: String,
    val current: String,
    val effective: String,
    val openFolder: String,
    val diagnostics: String,
    val repair: String,
    val addProject: String,
    val settings: String,
    val identities: String,
    val search: String,
    val sortAdded: String,
    val sortName: String,
    val copy: String,
    val copied: String,
    val managedSuffix: String,
    val manualSuffix: String,
)

data class AppStrings(
    val loadFailedTitle: String,
    val resetHint: String,
    val resetButton: String,
    val crashTitle: String,
    val startupSyncFailed: String,
)

data class SidebarStrings(
    val title: String,
    val addProject: String,
    val empty: String,
    val emptyHint: String,
    val firstIdentityHint: String,
    val noMatches: String,
    val searchPlaceholder: String,
    val notConfigured: String,
    val noRemote: String,
)

data class DetailStrings(
    val currentBranch: String,
    val refresh: String,
    val more: String,
    val editPath: String,
    val openFolder: String,
    val uninstallHooks: String,
    val uninstallConfirm: String,
    val removeProject: String,
    val expected: String,
    val actual: String,
    val expectedUnavailable: String,
    val expectedNoRule: String,
    val identity: String,
    val source: String,
    val nameMismatchHint: String,
    val unmanagedLocalWarning: String,
    val showLayers: String,
    val hideLayers: String,
    val layersUnavailable: String,
    val effective: String,
    val nameEffective: String,
    val emailEffective: String,
    val detachedHead: String,
    val remote: String,
    val noRemote: String,
    val hooks: String,
    val guardOff: String,
    val ruleBrokenHint: String,
    val previewPush: String,
    val branchRules: String,
    val addRule: String,
    val noRulesHint: String,
    val addRuleForCurrent: String,
    val columnBranch: String,
    val columnIdentity: String,
    val columnState: String,
    val stateNoIdentity: String,
    val stateIdentityMissing: String,
    val stateIdentityDisabled: String,
    val stateCurrent: String,
    val stateEffective: String,
    val guardTitle: String,
    val guardDescription: String,
    val guardNeedsRules: String,
    val guardBlock: String,
    val guardWarn: String,
    val guardOffLabel: String,
    val identityMode: String,
    val modeHook: String,
    val modeNative: String,
    val modeHookHint: String,
    val modeNativeHint: String,
    val modeUnsupported: String,
    val notApplicable: String,
    val ruleSaved: String,
    val ruleDeleted: String,
    val fallbackIdentity: String,
    val fallbackHint: String,
    val fallbackSaved: String,
    val remoteRules: String,
    val remoteRulesNativeOnly: String,
    val remoteRulesHint: String,
    val noRemoteRulesHint: String,
    val remoteRuleSaved: String,
    val remoteRuleDeleted: String,
    val remoteRuleTitleAdd: String,
    val remoteRuleTitleEdit: String,
    val remoteRulePattern: String,
    val remoteRulePatternPlaceholder: String,
    val remoteRulePatternHint: String,
    val remoteRuleDuplicate: String,
    val remoteRulePatternRequired: String,
    val remoteRuleUseUrl: String,
    val remoteRuleNoUrls: String,
    val remoteRuleDeleteTitle: String,
    val projectAdded: String,
    val projectPathUpdated: String,
    val projectRemoved: String,
    val repairSuccess: String,
)

data class StatusStrings(
    val ok: String,
    val noRule: String,
    val brokenRule: String,
    val hookMissing: String,
    val drift: String,
    val invalid: String,
    val scopeSystem: String,
    val scopeGlobal: String,
    val scopeLocal: String,
    val scopeWorktree: String,
    val scopeCommand: String,
    val scopeUnknown: String,
    val mixedScopes: String,
)

data class AddProjectStrings(
    val addTitle: String,
    val editTitle: String,
    val pathLabel: String,
    val pathPlaceholder: String,
    val pathRequired: String,
    val invalidRepo: String,
    val alreadyExists: String,
    val pickFolder: String,
    val pickerTitle: String,
    val confirmAdd: String,
    val confirmSave: String,
)

data class RuleDialogStrings(
    val addTitle: String,
    val editTitle: String,
    val branch: String,
    val loading: String,
    val selectBranch: String,
    val noBranches: String,
    val editHint: String,
    val identity: String,
    val selectIdentity: String,
    val noIdentities: String,
    val errorSelectBranch: String,
    val errorSelectIdentity: String,
    val errorDuplicate: String,
    val deleteRule: String,
)

data class IdentityDialogStrings(
    val title: String,
    val disabled: String,
    val unused: String,
    val add: String,
    val deleteTitle: String,
    val formAddTitle: String,
    val formEditTitle: String,
    val displayName: String,
    val displayNamePlaceholder: String,
    val userName: String,
    val userEmail: String,
    val enable: String,
    val validationError: String,
    val saved: String,
    val deleted: String,
)

data class SettingsStrings(
    val title: String,
    val theme: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val syncOnLaunch: String,
    val syncOnLaunchHint: String,
    val autoRefresh: String,
    val autoRefreshHint: String,
    val configFile: String,
    val maintenance: String,
    val syncAll: String,
    val syncing: String,
    val exportConfig: String,
    val importConfig: String,
    val openConfigDir: String,
    val openLog: String,
    val exportTitle: String,
    val importTitle: String,
    val importConfirmTitle: String,
    val importConfirmButton: String,
    val language: String,
    val languageSystem: String,
    val languageZh: String,
    val languageEn: String,
)

data class DiagnosticsStrings(
    val title: String,
    val project: String,
    val statusLoading: String,
    val validPath: String,
    val currentBranch: String,
    val detachedHead: String,
    val remote: String,
    val none: String,
    val expectedIdentity: String,
    val noRule: String,
    val actualIdentity: String,
    val nameMatches: String,
    val nameMatchesHint: String,
    val managed: String,
    val identityLayers: String,
    val emptyLayers: String,
    val effective: String,
    val effectiveName: String,
    val effectiveEmail: String,
    val postCheckout: String,
    val prePush: String,
    val installed: String,
    val notInstalled: String,
    val hookVersion: String,
    val ruleStatus: String,
    val normal: String,
    val broken: String,
    val health: String,
    val configFile: String,
    val log: String,
    val hooksDir: String,
    val gitVersion: String,
    val identityMode: String,
    val includeIf: String,
    val remoteUrls: String,
)

data class PushPreviewStrings(
    val title: String,
    val targetBranch: String,
    val selectBranch: String,
    val hint: String,
    val loading: String,
    val expectedIdentity: String,
    val noRule: String,
    val baseRef: String,
    val scopeNewBranch: String,
    val fetchHint: String,
    val noRuleNotice: String,
    val noViolations: String,
    val fixTitle: String,
    val bypassHint: String,
    val author: String,
    val committer: String,
    val recheck: String,
)

data class ErrorStrings(
    val hookInvalidRepo: String,
    val hookNotBound: String,
    val hookNoRules: String,
    val hookCannotCreateDir: String,
    val hookIncludeIfUnsupported: String,
    val hookUnexpected: String,
    val repoInvalid: String,
    val repoReadFailed: String,
    val repoDetachedHead: String,
    val uninstallSuccess: String,
    val repairFailed: String,
    val importUnreadable: String,
    val importInvalidJson: String,
    val importUnsupportedVersion: String,
    val importDuplicateProject: String,
    val importDuplicateIdentity: String,
    val importInvalidContent: String,
)
