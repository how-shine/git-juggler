package org.howshine.gitjuggler.util

import org.howshine.gitjuggler.model.ConfigScope
import org.howshine.gitjuggler.model.IdentityLayer
import java.net.URI

actual object GitRepositoryUtils {
    /** git --version 在进程内不会变，缓存一次即可。 */
    private val cachedGitVersion: String? by lazy { readGitVersion() }

    actual fun getBranches(projectPath: String): Pair<List<String>, String?> {
        val repoPath = RepoPathUtils.normalize(projectPath)
        if (!RepoPathUtils.isValidGitRepo(repoPath)) return Pair(emptyList(), null)

        // 当前分支：--show-current 在分离 HEAD 时输出空
        val (branchCode, branchOutput) = runGit(repoPath, "branch", "--show-current")
        val currentBranch = branchOutput.takeIf { branchCode == 0 && it.isNotBlank() }

        val (exitCode, output) = runGit(repoPath, "branch", "--format=%(refname:lstrip=2)")
        val branches =
            if (exitCode == 0) {
                output.lines().filter { it.isNotBlank() }.map { it.trim() }
            } else {
                emptyList()
            }

        return Pair(branches, currentBranch)
    }

    actual fun readSnapshot(projectPath: String): RepoSnapshot {
        val repoPath = RepoPathUtils.normalize(projectPath)
        if (!RepoPathUtils.isValidGitRepo(repoPath)) {
            return RepoSnapshot(
                valid = false,
                currentBranch = null,
                actualName = null,
                actualEmail = null,
                remoteHost = null,
                error = RepoError.InvalidRepo,
            )
        }

        val (branchCode, branchOutput) = runGit(repoPath, "symbolic-ref", "--short", "HEAD")
        val currentBranch = branchOutput.takeIf { branchCode == 0 && it.isNotBlank() }
        val remoteName = resolveRemoteName(repoPath, currentBranch)
        val remoteUrl = remoteName?.let { getConfig(repoPath, "remote.$it.url") }

        return RepoSnapshot(
            valid = true,
            currentBranch = currentBranch,
            actualName = getConfig(repoPath, "user.name"),
            actualEmail = getConfig(repoPath, "user.email"),
            remoteHost = remoteUrl?.let(::hostFromUrl),
            remoteName = remoteName,
            remoteProtocol = remoteUrl?.let(::protocolFromUrl),
            hooksDir = readHooksDir(repoPath),
            gitVersion = cachedGitVersion,
            identityLayers = readIdentityLayers(repoPath),
            remoteUrls = readRemoteUrls(repoPath),
            managedByJuggler = getConfig(repoPath, "git-juggler.managed") == "true",
        )
    }

    /** 读取所有 `remote.<name>.url` 的值（hasconfig 只看 remote URL，不看 pushurl）。 */
    private fun readRemoteUrls(repoPath: String): List<String> {
        val (exitCode, output) = runGit(repoPath, "config", "--get-regexp", """^remote\..*\.url$""")
        if (exitCode != 0 || output.isBlank()) return emptyList()
        return output
            .lines()
            .mapNotNull { line ->
                val value = line.substringAfter(' ', "").trim()
                value.takeIf { it.isNotEmpty() }
            }.distinct()
    }

    /**
     * 读取 user.name / user.email 在各层级的取值。
     *
     * Git 2.26+ 支持 `--show-scope`；老版本回退为逐层查询（拿不到 origin）。
     */
    private fun readIdentityLayers(repoPath: String): List<IdentityLayer> {
        val (nameCode, nameOutput) =
            runGit(
                repoPath,
                "config",
                "--show-scope",
                "--show-origin",
                "--get-all",
                "user.name",
            )
        val (emailCode, emailOutput) =
            runGit(
                repoPath,
                "config",
                "--show-scope",
                "--show-origin",
                "--get-all",
                "user.email",
            )

        if (nameCode == 0 || emailCode == 0) {
            val layers =
                parseIdentityLayers(nameOutput, emailOutput).map { layer ->
                    val origin = layer.origin?.let { resolveConfigOrigin(repoPath, it) }
                    if (origin != layer.origin) layer.copy(origin = origin) else layer
                }
            if (layers.isNotEmpty()) return layers
        }
        return readIdentityLayersFallback(repoPath)
    }

    /** Git 对仓库级配置输出的可能是相对路径（如 `.git/config`），统一展开成绝对路径。 */
    internal fun resolveConfigOrigin(
        repoPath: String,
        origin: String,
    ): String =
        try {
            val file = java.io.File(origin)
            if (file.isAbsolute) origin else java.io.File(repoPath, origin).canonicalPath
        } catch (_: Exception) {
            origin
        }

    private fun readIdentityLayersFallback(repoPath: String): List<IdentityLayer> {
        val scopes =
            listOf(
                ConfigScope.SYSTEM to "--system",
                ConfigScope.GLOBAL to "--global",
                ConfigScope.LOCAL to "--local",
                ConfigScope.WORKTREE to "--worktree",
            )

        return scopes.mapNotNull { (scope, flag) ->
            val (nameCode, nameOutput) = runGit(repoPath, "config", flag, "--get", "user.name")
            val (emailCode, emailOutput) = runGit(repoPath, "config", flag, "--get", "user.email")
            val name = nameOutput.takeIf { nameCode == 0 && it.isNotEmpty() }
            val email = emailOutput.takeIf { emailCode == 0 && it.isNotEmpty() }
            if (name == null && email == null) null else IdentityLayer(scope, name, email)
        }
    }

    private fun readHooksDir(repoPath: String): String? {
        val (exitCode, output) = runGit(repoPath, "rev-parse", "--path-format=absolute", "--git-path", "hooks")
        return output.takeIf { exitCode == 0 && it.isNotBlank() }
    }

    actual fun gitVersion(): String? = cachedGitVersion

    private fun readGitVersion(): String? =
        try {
            val process =
                ProcessBuilder("git", "--version")
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start()
            val output =
                process.inputStream
                    .bufferedReader()
                    .use { it.readText() }
                    .trim()
            output.takeIf { process.waitFor() == 0 && it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }

    actual fun previewPush(
        projectPath: String,
        targetBranch: String,
    ): PushPreview {
        val repoPath = RepoPathUtils.normalize(projectPath)
        if (!RepoPathUtils.isValidGitRepo(repoPath)) {
            return PushPreview(emptyList(), false, RepoError.InvalidRepo)
        }

        val (branchCode, branchOutput) = runGit(repoPath, "symbolic-ref", "--short", "HEAD")
        val currentBranch =
            branchOutput.takeIf { branchCode == 0 && it.isNotBlank() }
                ?: return PushPreview(emptyList(), false, RepoError.DetachedHead)

        val remote = resolveRemoteName(repoPath, currentBranch) ?: "origin"

        val upstream =
            if (targetBranch == currentBranch) {
                runGit(repoPath, "rev-parse", "--abbrev-ref", "--symbolic-full-name", "@{u}")
                    .let { (code, output) -> output.takeIf { code == 0 && it.isNotBlank() } }
            } else {
                null
            }

        val remoteRef = "refs/remotes/$remote/$targetBranch"
        val baseRef = upstream ?: remoteRef
        val usedRemoteRef =
            if (upstream != null) {
                true
            } else {
                runGit(repoPath, "rev-parse", "--verify", "--quiet", remoteRef).first == 0
            }

        val range =
            if (usedRemoteRef) {
                arrayOf("HEAD", "--not", baseRef)
            } else {
                arrayOf("HEAD", "--not", "--remotes")
            }
        val (logCode, logOutput) =
            runGit(
                repoPath,
                "log",
                "--format=%H%x09%an%x09%ae%x09%cn%x09%ce",
                *range,
            )
        if (logCode != 0) {
            return PushPreview(emptyList(), usedRemoteRef, RepoError.ReadFailed)
        }

        val commits =
            logOutput
                .lines()
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val parts = line.split('\t')
                    if (parts.size < 5) {
                        null
                    } else {
                        CommitIdentity(
                            hash = parts[0],
                            authorName = parts[1],
                            authorEmail = parts[2],
                            committerName = parts[3],
                            committerEmail = parts[4],
                        )
                    }
                }

        val displayBase =
            when {
                upstream != null -> upstream
                usedRemoteRef -> "$remote/$targetBranch"
                else -> null
            }

        return PushPreview(commits, usedRemoteRef, baseRef = displayBase)
    }

    private fun firstRemote(repoPath: String): String? =
        runGit(repoPath, "remote")
            .second
            .lines()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }

    private fun getConfig(
        repoPath: String,
        key: String,
    ): String? {
        val (exitCode, output) = runGit(repoPath, "config", "--get", key)
        return output.takeIf { exitCode == 0 && it.isNotEmpty() }
    }

    /**
     * 当前分支对应的远端名：
     * 显式跟踪远端 → 与分支同名的远端 → pushRemote → remote.pushDefault → origin → 第一个远端。
     */
    private fun resolveRemoteName(
        repoPath: String,
        currentBranch: String?,
    ): String? {
        val branchRemote =
            currentBranch
                ?.takeIf { it.isNotBlank() }
                ?.let { branch ->
                    getConfig(repoPath, "branch.$branch.remote")
                        ?.takeIf { it.isNotBlank() && it != "." }
                        ?: branch.takeIf { getConfig(repoPath, "remote.$it.url") != null }
                        ?: getConfig(repoPath, "branch.$branch.pushRemote")
                            ?.takeIf { it.isNotBlank() && it != "." }
                }
        return branchRemote
            ?: getConfig(repoPath, "remote.pushDefault")?.takeIf { it.isNotBlank() }
            ?: if (getConfig(repoPath, "remote.origin.url") != null) {
                "origin"
            } else {
                firstRemote(repoPath)
            }
    }

    private fun resolveRemoteUrl(
        repoPath: String,
        currentBranch: String?,
    ): String? {
        val remoteName = resolveRemoteName(repoPath, currentBranch) ?: return null
        return getConfig(repoPath, "remote.$remoteName.url")
    }

    private fun protocolFromUrl(url: String): String? {
        val value = url.trim()
        return when {
            value.startsWith("http://", ignoreCase = true) -> "http"
            value.startsWith("https://", ignoreCase = true) -> "https"
            value.startsWith("ssh://", ignoreCase = true) -> "ssh"
            else -> null
        }
    }

    private fun hostFromUrl(url: String): String? {
        val value = url.trim()
        if (value.isEmpty()) return null

        // 本地路径 / 本地文件远端
        if (value.startsWith("file://") || value.matches(Regex("^[A-Za-z]:[\\\\/].*")) || value.startsWith("\\\\")) {
            return "本地"
        }

        return runCatching {
            when {
                value.startsWith("http://") || value.startsWith("https://") || value.startsWith("ssh://") -> {
                    URI(value).host
                }

                value.contains("@") && value.contains(":") -> {
                    value.substringAfter('@').substringBefore(':')
                }

                !value.contains("://") && !value.contains("@") -> {
                    "本地"
                }

                else -> {
                    null
                }
            }
        }.getOrNull()?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    }

    private fun runGit(
        repoPath: String,
        vararg args: String,
    ): Pair<Int, String> =
        try {
            val process =
                ProcessBuilder(listOf("git", "-C", repoPath, *args))
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start()
            val output =
                process.inputStream
                    .bufferedReader()
                    .use { it.readText() }
                    .trim()
            Pair(process.waitFor(), output)
        } catch (_: Exception) {
            Pair(-1, "")
        }
}
