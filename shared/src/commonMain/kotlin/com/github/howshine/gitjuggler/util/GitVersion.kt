package com.github.howshine.gitjuggler.util

/** 解析 `git --version` 输出，判断是否支持 `includeIf onbranch`（Git 2.36+）。 */
fun gitSupportsIncludeIf(version: String?): Boolean {
    val match = Regex("""(\d+)\.(\d+)""").find(version ?: return false) ?: return false
    val major = match.groupValues[1].toIntOrNull() ?: return false
    val minor = match.groupValues[2].toIntOrNull() ?: return false
    return major > 2 || (major == 2 && minor >= 36)
}
