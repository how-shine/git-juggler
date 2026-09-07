package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 提交身份 (Identity)
 *
 * 核心职责：决定 `git commit` 产生时，写入对象库（Object Database）的元数据。
 * 直接影响：GitHub/GitLab 上显示的“作者（Author）”和“提交者（Committer）”信息。
 *
 */
@Serializable
data class Identity(
    // ---------- 基础标识 ----------
    val id: String,                     // 唯一标识（建议使用 UUID，便于跨设备同步）
    val name: String,                   // 用户友好地显示名称（如 "工作"、"个人开源"）

    // ---------- Git 提交核心字段 ----------
    val userName: String,               // 对应 `git config user.name`（如 "Zhang San"）
    val userEmail: String,              // 对应 `git config user.email`（如 "zs@company.com"）

    val enable: Boolean = true          // 软删除开关（禁用后，规则引擎将跳过该身份）
)