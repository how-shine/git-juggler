package com.github.howshine.gitjuggler.util

/**
 * 桌面集成：文件夹/文件选择、打开目录或文件。
 *
 * 放在 expect/actual 里，避免 commonMain 直接依赖 Swing / AWT。
 */
expect object DesktopUtils {
    /** 打开系统文件夹选择器；用户取消时返回 null。 */
    fun pickDirectory(title: String): String?

    /** 打开系统文件选择器；用户取消时返回 null。 */
    fun pickFile(title: String): String?

    /** 打开系统保存文件对话框；用户取消时返回 null。 */
    fun pickSaveFile(
        title: String,
        defaultName: String,
    ): String?

    /** 在文件管理器中打开目录。 */
    fun openDirectory(path: String): Boolean

    /** 用系统默认程序打开文件。 */
    fun openFile(path: String): Boolean
}
