package org.howshine.gitjuggler.util

/**
 * 仓库路径工具。
 *
 * 用户输入、`settings.json` 中保存的路径、Git 命令返回的路径可能写法不同
 * （`~`、大小写、`/` 与 `\`、结尾分隔符）。所有路径比较都必须先经过这里归一化，
 * 否则会出现“配置明明存在，却匹配不到规则”的问题。
 */
expect object RepoPathUtils {
    /**
     * 展开 `~`、转换为绝对路径、统一分隔符并去掉多余的 `.` / `..` 与结尾分隔符。
     *
     * @return 归一化后的路径；空输入返回空字符串。
     */
    fun normalize(path: String): String

    /**
     * 判断两个路径是否指向同一个目录。
     *
     * Windows 下忽略大小写与分隔符差异，其他平台按字面比较。
     */
    fun matches(
        first: String,
        second: String,
    ): Boolean

    /**
     * 判断路径是否是一个 Git 工作区。
     *
     * `.git` 既可能是目录（普通仓库），也可能是文件（worktree / submodule）。
     */
    fun isValidGitRepo(path: String): Boolean

    /**
     * 查找目录所在的最近 Git 仓库根目录。
     *
     * - 目录自身是仓库根时返回自身；
     * - 位于仓库子目录中时返回最近的父级仓库根目录；
     * - 不在任何 Git 工作区内时返回 null。
     */
    fun findGitRoot(path: String): String?
}
