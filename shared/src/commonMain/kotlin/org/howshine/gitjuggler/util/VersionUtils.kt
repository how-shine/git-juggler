package org.howshine.gitjuggler.util

internal fun isNewerVersion(
    latest: String,
    current: String,
): Boolean {
    val latestVersion = parseVersion(latest)
    val currentVersion = parseVersion(current)
    val size = maxOf(latestVersion.core.size, currentVersion.core.size)
    for (index in 0 until size) {
        val left = latestVersion.core.getOrElse(index) { 0 }
        val right = currentVersion.core.getOrElse(index) { 0 }
        if (left != right) return left > right
    }
    return comparePrerelease(latestVersion.preRelease, currentVersion.preRelease) > 0
}

private data class ParsedVersion(
    val core: List<Int>,
    val preRelease: List<String>?,
)

private fun parseVersion(version: String): ParsedVersion {
    val withoutPrefix =
        version.trim().let { value ->
            if (value.startsWith("v") || value.startsWith("V")) value.substring(1) else value
        }
    val withoutBuild = withoutPrefix.substringBefore('+')
    val dashIndex = withoutBuild.indexOf('-')
    val corePart = if (dashIndex >= 0) withoutBuild.substring(0, dashIndex) else withoutBuild
    val preReleasePart = if (dashIndex >= 0) withoutBuild.substring(dashIndex + 1) else null
    return ParsedVersion(
        core = corePart.split('.').map { part -> part.toIntOrNull() ?: 0 },
        preRelease = preReleasePart?.takeIf { it.isNotEmpty() }?.split('.'),
    )
}

private fun comparePrerelease(
    latest: List<String>?,
    current: List<String>?,
): Int {
    if (latest == null && current == null) return 0
    // 正式版优先级高于同核心版本的预发布版。
    if (latest == null) return 1
    if (current == null) return -1
    val size = maxOf(latest.size, current.size)
    for (index in 0 until size) {
        val left = latest.getOrNull(index) ?: return -1
        val right = current.getOrNull(index) ?: return 1
        val leftNumber = left.toLongOrNull()
        val rightNumber = right.toLongOrNull()
        when {
            leftNumber != null && rightNumber != null -> {
                if (leftNumber != rightNumber) return leftNumber.compareTo(rightNumber)
            }

            leftNumber != null -> {
                return -1
            }

            rightNumber != null -> {
                return 1
            }

            left != right -> {
                return left.compareTo(right)
            }
        }
    }
    return 0
}
