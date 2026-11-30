package com.github.howshine.gitjuggler.util

/**
 * 应用日志。
 *
 * 打包后的桌面应用不显示控制台，所有失败信息都必须落到文件里，
 * 否则用户只能看到「没反应」。日志写入失败时静默忽略，不影响主流程。
 */
expect object AppLog {
    fun write(message: String)
    fun path(): String
}
