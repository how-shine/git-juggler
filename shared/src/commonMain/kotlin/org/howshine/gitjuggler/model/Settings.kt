package org.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 应用设置
 *
 * 核心职责：
 * - 管理所有提交身份（Identity）
 * - 管理项目与分支规则的关联（ProjectBinding）
 * - 存储用户偏好设置
 */
@Serializable
data class Settings(
    val identities: List<Identity> = emptyList(),
    val projectBindings: List<ProjectBinding> = emptyList(),
    val preferences: Preferences = Preferences(),
    val window: WindowGeometry = WindowGeometry(),
)
