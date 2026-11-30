package com.github.howshine.gitjuggler.util

/** 一次仓库读取的原始快照，不包含规则判断。 */
data class RepoSnapshot(
    val valid: Boolean,
    val currentBranch: String?,
    val actualName: String?,
    val actualEmail: String?,
    val remoteHost: String?,
    /** 实际生效的 hooks 目录（会考虑 core.hooksPath）。 */
    val hooksDir: String? = null,
    val gitVersion: String? = null,
    val errorMessage: String? = null,
)

/**
 * 仓库查询工具。
 *
 * UI 层只依赖这里的 expect 声明，不直接使用 JVM 的 `ProcessBuilder` / `File`；
 * 以后新增非 JVM target 时，只需要为对应平台补一个 actual 实现。
 */
expect object GitRepositoryUtils {

    /**
     * 获取仓库的本地分支列表和当前分支名。
     *
     * @return Pair(分支列表, 当前分支名)；路径不是有效仓库或执行失败时返回空列表和 null。
     */
    fun getBranches(projectPath: String): Pair<List<String>, String?>

    /** 读取当前分支、实际生效的 user.name/user.email 和远端 host。 */
    fun readSnapshot(projectPath: String): RepoSnapshot
}
