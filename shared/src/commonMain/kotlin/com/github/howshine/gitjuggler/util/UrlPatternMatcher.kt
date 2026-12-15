package com.github.howshine.gitjuggler.util

/**
 * 匹配 Git `includeIf "hasconfig:remote.*.url:<pattern>"` 使用的 glob。
 *
 * 语义：
 * - 单星号匹配除 `/` 外的任意字符；
 * - 问号匹配除 `/` 外的单个字符；
 * - 双星号可跨 `/`；双星号紧跟斜杠时可匹配零层或多层目录。
 *
 * 大小写敏感，与 Git 的 wildmatch 保持一致。
 */
object UrlPatternMatcher {
    fun matches(
        pattern: String,
        url: String,
    ): Boolean {
        if (pattern.isEmpty()) return false
        val regex =
            buildString {
                append('^')
                var i = 0
                while (i < pattern.length) {
                    val c = pattern[i]
                    when {
                        c == '*' && i + 1 < pattern.length && pattern[i + 1] == '*' -> {
                            if (i + 2 < pattern.length && pattern[i + 2] == '/') {
                                append("(?:.*/)?")
                                i += 3
                                continue
                            }
                            append(".*")
                            i += 2
                            continue
                        }

                        c == '*' -> append("[^/]*")
                        c == '?' -> append("[^/]")
                        else -> append(Regex.escape(c.toString()))
                    }
                    i++
                }
                append('$')
            }
        return Regex(regex).matches(url)
    }
}
