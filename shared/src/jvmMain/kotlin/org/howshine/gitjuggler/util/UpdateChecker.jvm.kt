package org.howshine.gitjuggler.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URI

actual object UpdateChecker {
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/how-shine/git-juggler/releases/latest"
    private const val RELEASES_PAGE = "https://github.com/how-shine/git-juggler/releases/latest"

    actual suspend fun checkForUpdate(currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection =
                    (URI(LATEST_RELEASE_API).toURL().openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 10_000
                        readTimeout = 10_000
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("User-Agent", "GitJuggler/$currentVersion")
                    }
                val code = connection.responseCode
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    return@withContext UpdateCheckResult.NoRelease
                }
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Failed("HTTP $code")
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val root = Json.parseToJsonElement(body).jsonObject
                val tag =
                    root["tag_name"]
                        ?.jsonPrimitive
                        ?.contentOrNull
                        ?.trim()
                        .orEmpty()
                val latest = tag.removePrefix("v").trim()
                if (latest.isBlank()) return@withContext UpdateCheckResult.Failed(null)
                val releaseUrl =
                    root["html_url"]
                        ?.jsonPrimitive
                        ?.contentOrNull
                        ?.trim()
                        .orEmpty()
                        .ifBlank { RELEASES_PAGE }
                if (isNewerVersion(latest, currentVersion)) {
                    UpdateCheckResult.UpdateAvailable(latest, currentVersion, releaseUrl)
                } else {
                    UpdateCheckResult.UpToDate(currentVersion)
                }
            } catch (e: Exception) {
                UpdateCheckResult.Failed(e.message)
            } finally {
                connection?.disconnect()
            }
        }
}
