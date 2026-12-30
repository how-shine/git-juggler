package org.howshine.gitjuggler.util

import org.howshine.gitjuggler.model.ConfigScope
import org.howshine.gitjuggler.model.IdentityLayer

/** 一次仓库读取的原始快照，不包含规则判断。 */
data class RepoSnapshot(
    val valid: Boolean,
    val currentBranch: String?,
    val actualName: String?,
    val actualEmail: String?,
    val remoteHost: String?,
    /** 当前分支对应的远端名（如 origin / stzx）；无法判断时为 null。 */
    val remoteName: String? = null,
    /** 当前分支跟踪远端的协议（http / https / ssh）；无法判断时为 null。 */
    val remoteProtocol: String? = null,
    /** 实际生效的 hooks 目录（会考虑 core.hooksPath）。 */
    val hooksDir: String? = null,
    val gitVersion: String? = null,
    /** user.name / user.email 在各配置层级的值，按优先级从低到高。 */
    val identityLayers: List<IdentityLayer> = emptyList(),
    /** 仓库所有 remote 的 URL，用于匹配 hasconfig 远端规则。 */
    val remoteUrls: List<String> = emptyList(),
    /** 仓库是否由 Git Juggler 托管（git-juggler.managed=true）。 */
    val managedByJuggler: Boolean = false,
    val error: RepoError? = null,
)

private class MutableIdentityLayer(
    var name: String? = null,
    var email: String? = null,
    var origin: String? = null,
)

private fun ConfigScope.priority(): Int =
    when (this) {
        ConfigScope.SYSTEM -> 0
        ConfigScope.GLOBAL -> 1
        ConfigScope.LOCAL -> 2
        ConfigScope.WORKTREE -> 3
        ConfigScope.COMMAND -> 4
        ConfigScope.UNKNOWN -> 5
    }

private fun scopeOf(raw: String): ConfigScope =
    when (raw.trim().lowercase()) {
        "system" -> ConfigScope.SYSTEM
        "global" -> ConfigScope.GLOBAL
        "local" -> ConfigScope.LOCAL
        "worktree" -> ConfigScope.WORKTREE
        "command" -> ConfigScope.COMMAND
        else -> ConfigScope.UNKNOWN
    }

/**
 * 解析 `git config --show-scope --show-origin --get-all <key>` 的输出。
 *
 * 每行格式为 `scope<TAB>origin<TAB>value`，两个键分别解析后按层级合并。
 */
internal fun parseIdentityLayers(
    nameOutput: String,
    emailOutput: String,
): List<IdentityLayer> {
    val layers = linkedMapOf<ConfigScope, MutableIdentityLayer>()

    fun feed(
        output: String,
        isName: Boolean,
    ) {
        output.lineSequence().filter { it.isNotBlank() }.forEach { line ->
            val parts = line.split('\t', limit = 3)
            if (parts.size < 3) return@forEach

            val scope = scopeOf(parts[0])
            val origin = parts[1].removePrefix("file:").trim().takeIf { it.isNotEmpty() }
            val value = parts[2].trim().takeIf { it.isNotEmpty() }

            val layer = layers.getOrPut(scope) { MutableIdentityLayer() }
            if (layer.origin == null && origin != null) layer.origin = origin
            if (value != null) {
                if (isName) layer.name = value else layer.email = value
            }
        }
    }

    feed(nameOutput, isName = true)
    feed(emailOutput, isName = false)

    return layers.entries
        .sortedBy { it.key.priority() }
        .map { (scope, layer) -> IdentityLayer(scope, layer.name, layer.email, layer.origin) }
}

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
    val error: RepoError? = null,
    /** 实际比较的基线（如 `origin/main` 或 `origin/master`）；新分支没有远端引用时为 null。 */
    val baseRef: String? = null,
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

    /** 当前 git 版本输出（例如 `git version 2.51.0.windows.1`），进程内缓存。 */
    fun gitVersion(): String?

    /**
     * 预检：估算把当前 HEAD 推到 [targetBranch] 时会包含哪些提交。
     *
     * 优先使用目标分支的远端跟踪引用（`refs/remotes/<remote>/<target>`）；
     * 没有远端引用时退化为“所有远端都没有的提交”，与守卫对新分支的判定一致。
     */
    fun previewPush(
        projectPath: String,
        targetBranch: String,
    ): PushPreview
}
