package org.howshine.gitjuggler.util

import org.howshine.gitjuggler.model.PushCredential
import org.howshine.gitjuggler.model.Settings

/** 仓库里两个托管钩子的安装情况。 */
data class HookInspection(
    val postCheckoutInstalled: Boolean,
    val prePushInstalled: Boolean,
    /** 钩子脚本版本；没装或读不到时为 null。 */
    val version: Int?,
)

/**
 * 钩子安装 / 卸载结果。
 *
 * 失败时 [error] 是类型化原因，由 UI 按当前语言展示。
 */
data class HookResult(
    val success: Boolean,
    val error: HookError? = null,
) {
    companion object {
        fun ok(): HookResult = HookResult(true)

        fun fail(error: HookError): HookResult = HookResult(false, error)
    }
}

expect object GitHookUtils {
    suspend fun installHook(
        repoPath: String,
        settings: Settings,
    ): HookResult

    suspend fun isHookInstalled(repoPath: String): Boolean

    suspend fun uninstallHook(repoPath: String): HookResult

    suspend fun inspectHooks(repoPath: String): HookInspection

    /**
     * 同步仓库本地 HTTPS 推送用户名：
     * - [credential] 非 null 时写入 `credential.https://<host>.username`
     * - [credential] 为 null 时恢复原值（或移除托管值）
     */
    suspend fun syncPushCredential(
        repoPath: String,
        credential: PushCredential?,
    ): HookResult

    /** 读取指定协议和主机当前生效的推送用户名（仓库 local 优先，其次 global/system）。 */
    suspend fun readPushUsername(
        repoPath: String,
        scheme: String,
        host: String,
    ): String?
}
