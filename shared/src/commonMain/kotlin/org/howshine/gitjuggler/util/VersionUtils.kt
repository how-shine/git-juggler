package org.howshine.gitjuggler.util

internal fun isNewerVersion(
    latest: String,
    current: String,
): Boolean {
    val latestParts = parseVersion(latest)
    val currentParts = parseVersion(current)
    val size = maxOf(latestParts.size, currentParts.size)
    for (index in 0 until size) {
        val left = latestParts.getOrElse(index) { 0 }
        val right = currentParts.getOrElse(index) { 0 }
        if (left != right) return left > right
    }
    return false
}

private fun parseVersion(version: String): List<Int> =
    version
        .trim()
        .removePrefix("v")
        .substringBefore('-')
        .split('.')
        .map { part -> part.toIntOrNull() ?: 0 }
