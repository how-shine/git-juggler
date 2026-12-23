package com.github.howshine.gitjuggler.util

/**
 * 桌面集成：文件夹选择、打开目录或文件。
 * 放在 expect/actual 里，避免 commonMain 直接依赖 Swing / AWT。
 */
expect object DesktopUtils {
    /** 打开系统文件夹选择器；用户取消时返回 null。 */
    fun pickDirectory(title: String): String?

    /** 在文件管理器中打开目录。 */
    fun openDirectory(path: String): Boolean

    /** 用系统默认程序打开文件。 */
    fun openFile(path: String): Boolean

    /** 把文本复制到系统剪贴板。 */
    fun copyText(text: String): Boolean

    /** 用系统默认浏览器打开链接。 */
    fun openUrl(url: String): Boolean

    /** 用系统默认程序打开内置的许可证文件。 */
    fun openLicense(): Boolean
}
