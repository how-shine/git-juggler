package org.howshine.gitjuggler.util

sealed interface UpdateCheckResult {
    data class UpToDate(
        val currentVersion: String,
    ) : UpdateCheckResult

    data class UpdateAvailable(
        val latestVersion: String,
        val currentVersion: String,
        val releaseUrl: String,
    ) : UpdateCheckResult

    data object NoRelease : UpdateCheckResult

    data class Failed(
        val detail: String? = null,
    ) : UpdateCheckResult
}

expect object UpdateChecker {
    suspend fun checkForUpdate(currentVersion: String): UpdateCheckResult
}
