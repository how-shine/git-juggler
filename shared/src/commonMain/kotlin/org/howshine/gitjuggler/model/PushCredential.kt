package org.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/** 可选的仓库级 HTTPS 推送账号配置。 */
@Serializable
data class PushCredential(
    /** 远端主机，例如 github.com / gitlab.com / git.example.com（不含协议和路径）。 */
    val host: String,
    /** 该主机上的登录用户名，不是邮箱或提交显示名。 */
    val username: String,
    /** 协议：https（默认）或 http。 */
    val scheme: String = "https",
)
