package com.github.howshine.gitjuggler.util

/** 钩子安装 / 卸载失败的原因。UI 负责按当前语言展示。 */
sealed interface HookError {
    data object InvalidRepo : HookError

    data object NotBound : HookError

    data object NoRules : HookError

    data class CannotCreateHooksDir(
        val path: String,
    ) : HookError

    data class HooksPathOutside(
        val path: String,
    ) : HookError

    data class Unexpected(
        val detail: String,
    ) : HookError
}

/** 读取仓库信息失败的原因。 */
sealed interface RepoError {
    data object InvalidRepo : RepoError

    data object ReadFailed : RepoError

    data object DetachedHead : RepoError
}
