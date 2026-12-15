package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/** 分支身份的应用方式。 */
@Serializable
enum class IdentityMode {
    /** 由 post-checkout 钩子写入 local / worktree 配置。 */
    HOOK,

    /** 由 local 配置末尾的 includeIf(onbranch) 原生切换，不安装 post-checkout。 */
    INCLUDE_IF,
}
