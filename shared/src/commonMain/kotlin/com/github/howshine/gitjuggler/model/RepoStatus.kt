package com.github.howshine.gitjuggler.model

/** 项目在列表里的健康状态，对应绿 / 灰 / 黄 / 红四种灯。 */
enum class RepoHealth {
    /** 绿：钩子齐全、当前分支有规则、实际身份一致 */
    OK,

    /** 灰：当前分支没有规则，会回退到全局身份 */
    NO_RULE,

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
    val guardMode: GuardMode,
    val hasRules: Boolean,
    /** 两个托管钩子是否都按当前版本装好（守卫关闭时只要求 post-checkout）。 */
    val hooksOk: Boolean,
    val errorMessage: String? = null,
) {
    val emailMatches: Boolean = expectedIdentity != null &&
        actualEmail != null &&
        actualEmail.trim().equals(expectedIdentity.userEmail.trim(), ignoreCase = true)

    val nameMatches: Boolean = expectedIdentity != null &&
        actualName?.trim() == expectedIdentity.userName.trim()

    val hasDrift: Boolean = expectedIdentity != null && (!emailMatches || !nameMatches)

    val health: RepoHealth = when {
        !valid -> RepoHealth.INVALID
        hasDrift -> RepoHealth.DRIFT
        hasRules && !hooksOk -> RepoHealth.HOOK_MISSING
        expectedIdentity == null -> RepoHealth.NO_RULE
        else -> RepoHealth.OK
    }
}
