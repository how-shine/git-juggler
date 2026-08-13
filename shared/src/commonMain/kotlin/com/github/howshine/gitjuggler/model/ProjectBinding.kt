package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 项目绑定 (Project Binding)
 *
 * 核心职责：为特定的仓库目录，显式锁定默认的提交身份和远程账户。
 *
 * ⚠️ 优先级链条（由高到低）：
 * 1. 分支规则 (BranchRule) —— 最灵活，针对当前分支。
 * 2. 远程映射 (RemoteMapping) —— 针对 URL 自动切换。
 * 3. 项目绑定 (ProjectBinding) —— 针对整个仓库的固定配置。
 * 4. 全局默认 (Identity.isDefault = true) —— 最终兜底。
 *
 * 💡 适用场景：针对不支持 `includeIf` 的旧版 Git，或用户希望显式锁定配置，
 * 工具在应用此绑定时，会直接修改项目目录下的 `.git/config` 文件。
 */
@Serializable
data class ProjectBinding(
    val repoPath: String,               // 仓库的绝对路径
    val identityId: String? = null,     // 绑定的提交身份（可为空，表示不干预提交人）
    val remoteAccountId: String? = null // 绑定的远程账户（可为空，表示交给 RemoteMapping 或系统默认）
)