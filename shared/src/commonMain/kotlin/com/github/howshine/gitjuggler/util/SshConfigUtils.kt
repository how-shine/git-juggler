package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings

expect object SshConfigUtils {
    suspend fun applyMappings(settings: Settings)
    suspend fun clearAllGitRewrites()
    suspend fun isSshConfigApplied(): Boolean
}