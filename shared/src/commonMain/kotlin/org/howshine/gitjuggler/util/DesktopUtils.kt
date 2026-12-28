package org.howshine.gitjuggler.util

/**
 * 桌面集成：打开目录或文件、剪贴板与浏览器。
 * 放在 expect/actual 里，避免 commonMain 直接依赖 Swing / AWT。
 */
expect object DesktopUtils {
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
