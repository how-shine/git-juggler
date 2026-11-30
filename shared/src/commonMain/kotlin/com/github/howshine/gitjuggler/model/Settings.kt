package com.github.howshine.gitjuggler.model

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
    /** 配置结构版本，未来字段迁移时使用。 */
    val schemaVersion: Int = 1,
    val identities: List<Identity> = emptyList(),
    val projectBindings: List<ProjectBinding> = emptyList(),
    val preferences: Preferences = Preferences(),
)
