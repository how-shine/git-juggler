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

/** 一条提交的作者/提交者信息，用于推送守卫预检。 */
data class CommitIdentity(
    val hash: String,
    val authorName: String,
    val authorEmail: String,
    val committerName: String,
    val committerEmail: String,
)

/** 预检结果：按目标分支估算本次会推送的提交。 */
data class PushPreview(
    val commits: List<CommitIdentity>,
    /** 是否找到了目标分支的远端跟踪引用；false 表示按“所有远端都没有的提交”估算。 */
    val usedRemoteRef: Boolean,
    val errorMessage: String? = null,
)

expect object GitRepositoryUtils {

    /**
     * 获取仓库的本地分支列表和当前分支名。
     *
     * @return Pair(分支列表, 当前分支名)；路径不是有效仓库或执行失败时返回空列表和 null。
     */
    fun getBranches(projectPath: String): Pair<List<String>, String?>

    /** 读取当前分支、实际生效的 user.name/user.email 和远端 host。 */
    fun readSnapshot(projectPath: String): RepoSnapshot

    /**
     * 预检：估算把当前 HEAD 推到 [targetBranch] 时会包含哪些提交。
     *
     * 优先使用目标分支的远端跟踪引用（`refs/remotes/<remote>/<target>`）；
     * 没有远端引用时退化为“所有远端都没有的提交”，与守卫对新分支的判定一致。
     */
    fun previewPush(projectPath: String, targetBranch: String): PushPreview
}
