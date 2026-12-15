package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 远端 URL 规则（仅原生 includeIf 模式生效）。
 *
 * [urlPattern] 使用 Git `hasconfig:remote.*.url:` 的 glob 语义，
 * 例如以 `git@github.com:my-company/` 开头、后接双星号通配。
 */
@Serializable
data class RemoteUrlRule(
    val id: String,
    val urlPattern: String,
    val identityId: String? = null,
)
