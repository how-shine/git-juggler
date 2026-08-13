package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 远程映射规则 (Remote Mapping)
 *
 * 核心职责：当用户执行 `git push` 时，根据远程仓库的 URL，自动决定使用哪个 `RemoteAccount`。
 *
 * 🔧 底层生效机制：
 * 1. 工具根据 `RemoteAccount` 中的 `sshKeyPath`，自动维护 `~/.ssh/config` 文件，生成不同的 Host（如 `github.com-work`）。
 * 2. 工具执行 `git config --global url."git@github.com-work:".insteadOf "https://github.com/company/"`，
 *    将特定 URL 前缀重写为对应的 Host。
 * 3. 此后，原生 `git push` 遇到匹配的 URL 时，会自动加载对应的 SSH 密钥，完全无需工具干预。
 */
@Serializable
data class RemoteMapping(
    val id: String,
    /**
     * URL 匹配模式（支持通配符）
     * - 域名匹配："git@github.com:company/ *"
     * - 完整匹配："https://gitee.com/personal/repo.git"
     *
     * ⚠️ 优先级：规则按列表顺序从上到下匹配，命中第一个即停止。
     * 若都未命中，则使用系统默认的 SSH 密钥或全局 Git 凭据。
     */
    val urlPattern: String,

    /**
     * 匹配后使用的远程账户 ID（引用 `RemoteAccount.id`）
     */
    val remoteAccountId: String
)