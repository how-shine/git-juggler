package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 推送守卫模式。
 *
 * - [BLOCK]：发现身份不符的提交时中止推送（默认）
 * - [WARN]：只打印警告，继续推送
 * - [OFF]：不安装 pre-push 钩子
 */
@Serializable
enum class GuardMode {
    BLOCK,
    WARN,
    OFF,
}
