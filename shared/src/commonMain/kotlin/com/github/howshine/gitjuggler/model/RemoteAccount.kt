package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 远程账户 (Remote Account)
 *
 * 核心职责：决定 `git push` / `git fetch` 时，如何通过 Git 服务器的网络认证。
 *
 * 💡 设计理念：
 * - SSH 模式：不存私钥内容，只存路径。实际认证由 SSH Agent 或 `~/.ssh/config` 完成。
 * - HTTPS 模式：不存明文密码。`httpPassword` 仅存储一个引用 ID（指向系统凭据管理器，如 Windows Credential Manager / macOS Keychain）。
 */
@Serializable
data class RemoteAccount(
    // ---------- 基础标识 ----------
    val id: String,
    val name: String,                   // 显示名称（如 "GitHub 工作号"）

    // ---------- 认证类型 ----------
    val type: AuthType,                 // 枚举：SSH 或 HTTPS

    // ---------- SSH 专用字段 ----------
    /**
     * SSH 私钥路径（type = SSH 时必填）
     * 支持 `~` 表示用户主目录，工具在应用时会自动展开为绝对路径。
     *
     * 底层生效机制：
     * 工具会根据此路径，自动在 `~/.ssh/config` 中生成对应的 Host 配置，并配合
     * `git config --global url."git@host-work:".insteadOf "https://github.com/"`
     * 实现 URL 到密钥的自动路由。
     */
    val sshKeyPath: String? = null,

    // ---------- HTTPS 专用字段 ----------
    val httpUsername: String? = null,   // HTTPS 用户名（type = HTTPS 时可选，通常用于 Basic Auth）
    /**
     * HTTPS 密码或 Token（type = HTTPS 时可选）
     * ⚠️ 绝对禁止明文存储！此字段仅作为 "引用键（Reference Key）" 存储，
     * 实际密码/Token 存放在系统原生凭据管理器中（JVM 通过 `java.security.KeyStore` 或调用 `git credential` 读写）。
     */
    val httpPassword: String? = null,

    // ---------- 策略 ----------
    val enable: Boolean = true
)

enum class AuthType {
    SSH, HTTPS
}