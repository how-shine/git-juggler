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

    /** Git 版本不支持 includeIf onbranch（需要 2.36+）。 */
    data object IncludeIfUnsupported : HookError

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

/** 导入配置文件失败的原因。 */
sealed interface ImportError {
    data object Unreadable : ImportError

    data object InvalidJson : ImportError

    data class UnsupportedVersion(
        val version: Int,
    ) : ImportError

    data class DuplicateProject(
        val path: String,
    ) : ImportError

    data class DuplicateIdentity(
        val id: String,
    ) : ImportError

    data object InvalidContent : ImportError
}
