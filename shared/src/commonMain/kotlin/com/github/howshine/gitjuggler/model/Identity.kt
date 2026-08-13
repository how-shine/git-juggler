package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 提交身份 (Identity)
 *
 * 核心职责：决定 `git commit` 产生时，写入对象库（Object Database）的元数据。
 * 直接影响：GitHub/GitLab 上显示的“作者（Author）”和“提交者（Committer）”信息。
 *
 * ⚠️ 特别注意：此对象与“远程推送权限（SSH/HTTPS）”完全解耦，
 * 即：你可以用 A 身份提交，用 B 账户的 SSH 密钥推送。
 */
@Serializable
data class Identity(
    // ---------- 基础标识 ----------
    val id: String,                     // 唯一标识（建议使用 UUID，便于跨设备同步）
    val name: String,                   // 用户友好地显示名称（如 "工作"、"个人开源"）

    // ---------- Git 提交核心字段 ----------
    val userName: String,               // 对应 `git config user.name`（如 "Zhang San"）
    val userEmail: String,              // 对应 `git config user.email`（如 "zs@company.com"）

    // ---------- 签名与安全（防篡改） ----------
    /**
     * 签名密钥标识（可选）
     * - 若为 GPG 格式：存储 Key ID（如 "A1B2C3D4E5F6"），工具自动执行 `git config user.signingKey`
     * - 若为 SSH 格式：存储 SSH 公钥路径（如 "~/.ssh/id_rsa_work.pub"），工具自动执行 `git config gpg.format ssh`
     *
     * 💡 设计意图：当切换提交身份时，必须同步切换签名密钥，否则提交会显示 "Unverified"（未验证）。
     */
    val signingKey: String? = null,

    // ---------- 策略与状态 ----------
    val isDefault: Boolean = false,     // 是否为全局兜底身份（当没有规则匹配时使用）
    val enable: Boolean = true          // 软删除开关（禁用后，规则引擎将跳过该身份）
)