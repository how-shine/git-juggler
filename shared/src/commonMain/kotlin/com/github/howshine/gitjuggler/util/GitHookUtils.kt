package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings

/** 仓库里两个托管钩子的安装情况。 */
data class HookInspection(
    val postCheckoutInstalled: Boolean,
    val prePushInstalled: Boolean,
    /** 钩子脚本版本；没装或读不到时为 null。 */
    val version: Int?,
)

expect object GitHookUtils {
    suspend fun installHook(repoPath: String, settings: Settings): Boolean
    suspend fun isHookInstalled(repoPath: String): Boolean
    suspend fun uninstallHook(repoPath: String): Boolean
    suspend fun inspectHooks(repoPath: String): HookInspection
}
