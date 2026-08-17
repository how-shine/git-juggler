package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings

expect object GitHookUtils {
    suspend fun installHook(repoPath: String, settings: Settings): Boolean
    suspend fun isHookInstalled(repoPath: String): Boolean
    suspend fun uninstallHook(repoPath: String): Boolean
}