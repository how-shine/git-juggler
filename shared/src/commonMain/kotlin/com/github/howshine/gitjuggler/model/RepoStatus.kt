package com.github.howshine.gitjuggler.model

import com.github.howshine.gitjuggler.model.ConfigScope
import com.github.howshine.gitjuggler.model.IdentityLayer
import com.github.howshine.gitjuggler.model.IdentityMode
import com.github.howshine.gitjuggler.model.hasIdentityConfig
import com.github.howshine.gitjuggler.util.RepoError

/** 项目在列表里的健康状态，对应绿 / 灰 / 黄 / 红四种灯。 */
enum class RepoHealth {
    /** 绿：钩子齐全、当前分支有规则、实际身份一致 */
    OK,

    /** 灰：当前分支没有规则，会回退到全局身份 */
    NO_RULE,

    /** 黄：当前分支有规则，但规则引用的身份已删除或已禁用 */
    BROKEN_RULE,

    /** 黄：钩子未安装、版本过旧，或守卫该装却没装 */
    HOOK_MISSING,

    /** 红：实际身份和规则不一致 */
    DRIFT,

    /** 红：路径不存在或不是 Git 仓库 */
    INVALID,
}

/**
 * 一个仓库的运行时状态快照，UI 只渲染这个结构。
 */
data class RepoStatus(
    val repoPath: String,
    val valid: Boolean,
    val currentBranch: String?,
    val remoteHost: String?,
    val expectedIdentity: Identity?,
    val actualName: String?,
    val actualEmail: String?,
    val postCheckoutInstalled: Boolean,
    val prePushInstalled: Boolean,
    val hookVersion: Int?,
    val hooksDir: String? = null,
    val gitVersion: String? = null,
    val identityMode: IdentityMode = IdentityMode.HOOK,
    val includeIfInstalled: Boolean = false,
    /** user.name / user.email 各层级的值，按优先级从低到高。 */
    val identityLayers: List<IdentityLayer> = emptyList(),
    val remoteUrls: List<String> = emptyList(),
    val managedByJuggler: Boolean = false,
    val guardMode: GuardMode,
    val hasRules: Boolean,
    /** 当前分支有规则，但引用的身份不可用（已删除或已禁用）。 */
    val ruleBroken: Boolean = false,
    /** 两个托管钩子是否都按当前版本装好（守卫关闭时只要求 post-checkout）。 */
    val hooksOk: Boolean,
    val error: RepoError? = null,
) {
    val emailMatches: Boolean =
        expectedIdentity != null &&
            actualEmail != null &&
            actualEmail.trim().equals(expectedIdentity.userEmail.trim(), ignoreCase = true)

    val nameMatches: Boolean =
        expectedIdentity != null &&
            actualName?.trim() == expectedIdentity.userName.trim()

    /** 守卫以邮箱为准：姓名不一致只提醒，不算漂移。 */
    val hasDrift: Boolean = expectedIdentity != null && !emailMatches

    /** 邮箱一致但姓名不同，仅用于界面提醒。 */
    val nameMismatch: Boolean = expectedIdentity != null && emailMatches && !nameMatches

    /** 姓名最终生效的层级。 */
    val effectiveNameScope: ConfigScope? = identityLayers.lastOrNull { it.name != null }?.scope

    /** 邮箱最终生效的层级（守卫以邮箱为准）。 */
    val effectiveEmailScope: ConfigScope? = identityLayers.lastOrNull { it.email != null }?.scope

    /** 紧凑展示时使用的层级：优先邮箱。 */
    val effectiveScope: ConfigScope? = effectiveEmailScope ?: effectiveNameScope

    /** 姓名和邮箱来自不同层级。 */
    val mixedIdentityScopes: Boolean =
        effectiveNameScope != null &&
            effectiveEmailScope != null &&
            effectiveNameScope != effectiveEmailScope

    /**
     * 仓库级身份存在，但不是 Git Juggler 写入的。
     *
     * 只有项目已经配置规则时才提示：否则 local 配置本来就是用户自己的选择。
     */
    val unmanagedLocalIdentity: Boolean =
        hasRules &&
            !managedByJuggler &&
            (effectiveScope == ConfigScope.LOCAL || effectiveScope == ConfigScope.WORKTREE)

    val health: RepoHealth =
        when {
            !valid -> RepoHealth.INVALID
            hasDrift -> RepoHealth.DRIFT
            ruleBroken -> RepoHealth.BROKEN_RULE
            hasRules && !hooksOk -> RepoHealth.HOOK_MISSING
            expectedIdentity == null -> RepoHealth.NO_RULE
            else -> RepoHealth.OK
        }
}
