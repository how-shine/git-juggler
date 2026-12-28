package org.howshine.gitjuggler.util

enum class DirectoryError {
    NOT_FOUND,
    NOT_DIRECTORY,
    UNREADABLE,
}

/** 目录选择器里的一项（只列子目录）。 */
data class DirectoryEntry(
    val name: String,
    val path: String,
    val isGitRepo: Boolean,
)

/** 读取目录后的快照。 */
data class DirectorySnapshot(
    val path: String,
    val parentPath: String?,
    val entries: List<DirectoryEntry> = emptyList(),
    val isGitRepo: Boolean = false,
    val error: DirectoryError? = null,
)

/** 平台目录读取能力；UI 层通过接口注入，便于测试。 */
internal interface DirectoryBrowserProvider {
    fun homePath(): String?

    fun rootPaths(): List<String>

    /** 解析用户输入（支持 `~` 和相对路径）；无法解析时返回 null。 */
    fun resolvePath(
        input: String,
        basePath: String?,
    ): String?

    fun isDirectory(path: String): Boolean

    fun parentPath(path: String): String?

    fun read(
        path: String,
        includeHidden: Boolean = false,
    ): DirectorySnapshot
}

internal object SystemDirectoryBrowser : DirectoryBrowserProvider {
    override fun homePath(): String? = DirectoryBrowser.homePath()

    override fun rootPaths(): List<String> = DirectoryBrowser.rootPaths()

    override fun resolvePath(
        input: String,
        basePath: String?,
    ): String? = DirectoryBrowser.resolvePath(input, basePath)

    override fun isDirectory(path: String): Boolean = DirectoryBrowser.isDirectory(path)

    override fun parentPath(path: String): String? = DirectoryBrowser.parentPath(path)

    override fun read(
        path: String,
        includeHidden: Boolean,
    ): DirectorySnapshot = DirectoryBrowser.read(path, includeHidden)
}

expect object DirectoryBrowser {
    fun homePath(): String?

    /** 顶层入口：Windows 为各磁盘根目录，Unix 为 `/`。 */
    fun rootPaths(): List<String>

    fun resolvePath(
        input: String,
        basePath: String? = null,
    ): String?

    fun isDirectory(path: String): Boolean

    fun parentPath(path: String): String?

    fun read(
        path: String,
        includeHidden: Boolean = false,
    ): DirectorySnapshot
}
