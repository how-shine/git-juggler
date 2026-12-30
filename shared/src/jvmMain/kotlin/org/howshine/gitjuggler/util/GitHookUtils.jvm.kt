package org.howshine.gitjuggler.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.Identity
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.PushCredential
import org.howshine.gitjuggler.model.Settings
import org.howshine.gitjuggler.model.hasIdentityConfig
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermission
import java.time.LocalDateTime

/**
 * Git Juggler 的集成安装器：负责托管钩子。
 *
 * 身份切换由 `post-checkout` 钩子写入 local / worktree 配置；推送守卫使用 `pre-push` 钩子。
 *
 * 为什么没有 pre-commit：git 在进程启动时就会读取 `user.name` / `user.email`，
 * 在 `pre-commit` / `pre-merge-commit` 里再改配置只能影响**下一次**提交，无法修正当次提交
 *（用 Git 2.51 实测确认）。
 *
 * 安全约定：
 * - 只修改带 [HookScripts.MARKER] 标记的钩子文件；
 * - 用户已有的同名钩子会先备份为 `*.git-juggler-backup`，由托管钩子链式调用；
 * - 卸载时恢复备份，并还原安装前的仓库级身份。
 *
 * 所有文件/配置异常都会转成 [HookResult]，由 UI 展示并写入日志，不再冒泡成未捕获异常。
 */
actual object GitHookUtils {
    private const val MANAGED_KEY = "git-juggler.managed"
    private const val ORIGINAL_NAME_KEY = "git-juggler.original.userName"
    private const val ORIGINAL_EMAIL_KEY = "git-juggler.original.userEmail"
    private const val ORIGINAL_PUSH_USERNAME_KEY = "git-juggler.original.pushUsername"
    private const val MANAGED_PUSH_HOST_KEY = "git-juggler.managed.pushUsernameHost"

    private const val CONFIG_SCOPE_LOCAL = "--local"
    private const val CONFIG_SCOPE_WORKTREE = "--worktree"
    private const val CONFIG_SCOPE_GLOBAL = "--global"
    private const val CONFIG_SCOPE_SYSTEM = "--system"

    private const val POST_CHECKOUT = "post-checkout"
    private const val PRE_PUSH = "pre-push"

    private val HOOK_VERSION_REGEX = Regex("""git-juggler:managed v(\d+)""")

    private val IS_WINDOWS = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)

    actual suspend fun installHook(
        repoPath: String,
        settings: Settings,
    ): HookResult =
        withContext(Dispatchers.IO) {
            try {
                installHookInternal(repoPath, settings)
            } catch (exception: Exception) {
                val detail = exception.message ?: exception::class.simpleName ?: "unknown"
                AppLog.write("Hook install failed: $detail [$repoPath]")
                HookResult.fail(HookError.Unexpected(detail))
            }
        }

    private fun installHookInternal(
        repoPath: String,
        settings: Settings,
    ): HookResult {
        val resolvedPath = RepoPathUtils.normalize(repoPath)
        if (!RepoPathUtils.isValidGitRepo(resolvedPath)) {
            return HookResult.fail(HookError.InvalidRepo)
        }

        val binding =
            settings.projectBindings.find { RepoPathUtils.matches(it.repoPath, resolvedPath) }
                ?: return HookResult.fail(HookError.NotBound)
        if (!binding.hasIdentityConfig()) {
            return HookResult.fail(HookError.NoRules)
        }

        val fallback = RuleResolver.resolveFallback(binding, settings.identities)
        val fallbackBroken = binding.fallbackIdentityId != null && fallback == null
        val guardEnabled = binding.guardMode != GuardMode.OFF
        val desiredHooks =
            buildList {
                add(POST_CHECKOUT)
                if (guardEnabled) add(PRE_PUSH)
            }

        hooksPathProblem(resolvedPath)?.let { return HookResult.fail(it) }

        val hooksDir = resolveHooksDir(resolvedPath)
        if (!hooksDir.exists() && !hooksDir.mkdirs()) {
            return HookResult.fail(HookError.CannotCreateHooksDir(hooksDir.absolutePath))
        }

        // 判断当前是否已经由 Git Juggler 托管：避免把上一次写入的身份误记成“用户原有身份”
        val alreadyManaged = getConfig(resolvedPath, CONFIG_SCOPE_LOCAL, MANAGED_KEY) == "true"
        val hasManagedHook = listOf(POST_CHECKOUT, PRE_PUSH).any { isManagedHook(File(hooksDir, it)) }

        // 按目标状态安装或撤掉钩子；不用的那个若之前由我们托管，则删除并恢复用户备份
        listOf(POST_CHECKOUT, PRE_PUSH).forEach { name ->
            if (name in desiredHooks) {
                backupExistingHook(hooksDir, name)
            } else {
                removeManagedHook(hooksDir, name)
            }
        }

        val generatedAt = LocalDateTime.now().toString()
        desiredHooks.forEach { name ->
            val script =
                if (name == PRE_PUSH) {
                    HookScripts.prePushHook(
                        binding.branches,
                        settings.identities,
                        generatedAt,
                        binding.guardMode,
                        fallback,
                        fallbackBroken,
                    )
                } else {
                    HookScripts.identityHook(
                        name,
                        binding.branches,
                        settings.identities,
                        generatedAt,
                        fallback,
                        fallbackBroken,
                    )
                }
            writeHook(File(hooksDir, name), script)
        }

        if (!alreadyManaged && !hasManagedHook) {
            recordOriginalIdentity(resolvedPath)
        }

        setConfig(resolvedPath, CONFIG_SCOPE_LOCAL, MANAGED_KEY, "true")
        enableWorktreeConfigIfNeeded(resolvedPath)
        // 规则刚改完时立即生效，不必等到下一次 checkout / commit
        applyCurrentIdentity(resolvedPath, binding, settings.identities)

        println("[GitHook] Synced hooks for [$resolvedPath], hooks=$desiredHooks.")
        return HookResult.ok()
    }

    actual suspend fun isHookInstalled(repoPath: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolvedPath = RepoPathUtils.normalize(repoPath)
                if (!RepoPathUtils.isValidGitRepo(resolvedPath)) return@runCatching false
                isManagedHook(File(resolveHooksDir(resolvedPath), POST_CHECKOUT))
            }.getOrDefault(false)
        }

    actual suspend fun inspectHooks(repoPath: String): HookInspection =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolvedPath = RepoPathUtils.normalize(repoPath)
                if (!RepoPathUtils.isValidGitRepo(resolvedPath)) {
                    return@runCatching HookInspection(false, false, null)
                }

                val hooksDir = resolveHooksDir(resolvedPath)
                val postCheckout = File(hooksDir, POST_CHECKOUT)
                val prePush = File(hooksDir, PRE_PUSH)
                HookInspection(
                    postCheckoutInstalled = isManagedHook(postCheckout),
                    prePushInstalled = isManagedHook(prePush),
                    version = readHookVersion(postCheckout) ?: readHookVersion(prePush),
                )
            }.getOrElse {
                AppLog.write("Failed to inspect hooks: ${it.message} [$repoPath]")
                HookInspection(false, false, null)
            }
        }

    actual suspend fun uninstallHook(repoPath: String): HookResult =
        withContext(Dispatchers.IO) {
            try {
                uninstallHookInternal(repoPath)
            } catch (exception: Exception) {
                val detail = exception.message ?: exception::class.simpleName ?: "unknown"
                AppLog.write("Hook uninstall failed: $detail [$repoPath]")
                HookResult.fail(HookError.Unexpected(detail))
            }
        }

    private fun uninstallHookInternal(repoPath: String): HookResult {
        val resolvedPath = RepoPathUtils.normalize(repoPath)
        if (!RepoPathUtils.isValidGitRepo(resolvedPath)) {
            return HookResult.fail(HookError.InvalidRepo)
        }

        val hooksDir = resolveHooksDir(resolvedPath)

        listOf(POST_CHECKOUT, PRE_PUSH).forEach { name ->
            removeManagedHook(hooksDir, name)
        }

        val managed = getConfig(resolvedPath, CONFIG_SCOPE_LOCAL, MANAGED_KEY) == "true"
        val recordedOriginal =
            getConfig(resolvedPath, CONFIG_SCOPE_LOCAL, ORIGINAL_NAME_KEY) != null ||
                getConfig(resolvedPath, CONFIG_SCOPE_LOCAL, ORIGINAL_EMAIL_KEY) != null

        if (managed || recordedOriginal) {
            clearWorktreeOverrides(resolvedPath)
            restoreOriginalIdentity(resolvedPath, CONFIG_SCOPE_LOCAL)
            listOf(MANAGED_KEY, ORIGINAL_NAME_KEY, ORIGINAL_EMAIL_KEY).forEach { key ->
                unsetConfig(resolvedPath, CONFIG_SCOPE_LOCAL, key)
            }
        }
        cleanupPushCredential(resolvedPath)

        println("[GitHook] Removed Git Juggler integration from [${hooksDir.absolutePath}].")
        return HookResult.ok()
    }

    actual suspend fun syncPushCredential(
        repoPath: String,
        credential: PushCredential?,
    ): HookResult =
        withContext(Dispatchers.IO) {
            try {
                val resolvedPath = RepoPathUtils.normalize(repoPath)
                val host = credential?.host?.trim()?.takeIf { it.isNotEmpty() }
                val username = credential?.username?.trim()?.takeIf { it.isNotEmpty() }
                val scheme = normalizePushScheme(credential?.scheme)
                if (host == null || username == null) {
                    if (!RepoPathUtils.isValidGitRepo(resolvedPath)) return@withContext HookResult.ok()
                    cleanupPushCredential(resolvedPath)
                    return@withContext HookResult.ok()
                }
                if (!RepoPathUtils.isValidGitRepo(resolvedPath)) {
                    return@withContext HookResult.fail(HookError.InvalidRepo)
                }
                applyPushCredential(resolvedPath, scheme, host, username)
                HookResult.ok()
            } catch (exception: Exception) {
                val detail = exception.message ?: exception::class.simpleName ?: "unknown"
                AppLog.write("Push username sync failed: $detail [$repoPath]")
                HookResult.fail(HookError.Unexpected(detail))
            }
        }

    actual suspend fun readPushUsername(
        repoPath: String,
        scheme: String,
        host: String,
    ): String? =
        withContext(Dispatchers.IO) {
            try {
                val resolvedPath = RepoPathUtils.normalize(repoPath)
                val normalizedHost = host.trim()
                if (normalizedHost.isEmpty() || !RepoPathUtils.isValidGitRepo(resolvedPath)) return@withContext null
                val key = credentialKey(normalizePushScheme(scheme), normalizedHost)
                getConfig(resolvedPath, CONFIG_SCOPE_LOCAL, key)
                    ?: getConfig(resolvedPath, CONFIG_SCOPE_GLOBAL, key)
                    ?: getConfig(resolvedPath, CONFIG_SCOPE_SYSTEM, key)
            } catch (_: Exception) {
                null
            }
        }

    private fun normalizePushScheme(scheme: String?): String = scheme?.trim()?.lowercase()?.takeIf { it == "http" || it == "https" } ?: "https"

    private fun credentialKey(
        scheme: String,
        host: String,
    ): String = "credential.$scheme://$host.username"

    private fun normalizeManagedOrigin(raw: String): String = if (raw.contains("://")) raw else "https://$raw"

    private fun applyPushCredential(
        repoPath: String,
        scheme: String,
        host: String,
        username: String,
    ) {
        val origin = "$scheme://$host"
        val managedOrigin = getConfig(repoPath, CONFIG_SCOPE_LOCAL, MANAGED_PUSH_HOST_KEY)
        if (managedOrigin != null && normalizeManagedOrigin(managedOrigin) != origin) {
            cleanupPushCredential(repoPath)
        }
        val key = credentialKey(scheme, host)
        if (getConfig(repoPath, CONFIG_SCOPE_LOCAL, MANAGED_PUSH_HOST_KEY) == null) {
            getConfig(repoPath, CONFIG_SCOPE_LOCAL, key)?.let { original ->
                setConfig(repoPath, CONFIG_SCOPE_LOCAL, ORIGINAL_PUSH_USERNAME_KEY, original)
            }
            setConfig(repoPath, CONFIG_SCOPE_LOCAL, MANAGED_PUSH_HOST_KEY, origin)
        }
        setConfig(repoPath, CONFIG_SCOPE_LOCAL, key, username)
    }

    private fun cleanupPushCredential(repoPath: String) {
        val managedOrigin = getConfig(repoPath, CONFIG_SCOPE_LOCAL, MANAGED_PUSH_HOST_KEY)
        val original = getConfig(repoPath, CONFIG_SCOPE_LOCAL, ORIGINAL_PUSH_USERNAME_KEY)
        if (managedOrigin != null) {
            val normalizedOrigin = normalizeManagedOrigin(managedOrigin)
            val key = "credential.$normalizedOrigin.username"
            if (original != null) {
                setConfig(repoPath, CONFIG_SCOPE_LOCAL, key, original)
            } else {
                unsetConfig(repoPath, CONFIG_SCOPE_LOCAL, key)
            }
            listOf(MANAGED_PUSH_HOST_KEY, ORIGINAL_PUSH_USERNAME_KEY).forEach { configKey ->
                unsetConfig(repoPath, CONFIG_SCOPE_LOCAL, configKey)
            }
        } else if (original != null) {
            unsetConfig(repoPath, CONFIG_SCOPE_LOCAL, ORIGINAL_PUSH_USERNAME_KEY)
        }
    }

    /**
     * 清理所有 worktree 的身份覆盖。
     *
     * 钩子文件是共享的，但 `config.worktree` 是每个 worktree 独立的；
     * 只清当前 worktree 会留下其他 worktree 的旧身份。
     */
    private fun clearWorktreeOverrides(repoPath: String) {
        if (getConfig(repoPath, CONFIG_SCOPE_LOCAL, "extensions.worktreeConfig") != "true") return

        val list = runGit(repoPath, "worktree", "list", "--porcelain")
        if (list.exitCode != 0) return

        list.output
            .lineSequence()
            .filter { it.startsWith("worktree ") }
            .map { it.removePrefix("worktree ").trim() }
            .filter { it.isNotEmpty() }
            .forEach { path ->
                unsetConfig(path, CONFIG_SCOPE_WORKTREE, "user.name")
                unsetConfig(path, CONFIG_SCOPE_WORKTREE, "user.email")
            }
    }

    // ------------------------------------------------------------------
    // 身份解析与应用
    // ------------------------------------------------------------------

    private fun applyCurrentIdentity(
        repoPath: String,
        binding: ProjectBinding,
        identities: List<Identity>,
    ) {
        val branch =
            runGit(repoPath, "symbolic-ref", "--short", "HEAD")
                .takeIf { it.exitCode == 0 }
                ?.output
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: return

        val identity = RuleResolver.resolve(binding, identities, branch)

        val scope = configScope(repoPath)
        val hasBranchRule = binding.branches.any { it.branchName == branch }
        val ruleBroken = hasBranchRule && identity == null
        val fallbackBroken = !hasBranchRule && binding.fallbackIdentityId != null && identity == null
        when {
            identity != null -> {
                setConfig(repoPath, scope, "user.name", identity.userName)
                setConfig(repoPath, scope, "user.email", identity.userEmail)
            }

            ruleBroken || fallbackBroken -> {
                AppLog.write(
                    "Current branch rule or repository default identity is missing or disabled; " +
                        "identity not changed [$repoPath] ($branch)",
                )
            }

            else -> {
                restoreOriginalIdentity(repoPath, scope)
            }
        }
    }

    private fun recordOriginalIdentity(repoPath: String) {
        getConfig(repoPath, CONFIG_SCOPE_LOCAL, "user.name")?.let {
            setConfig(repoPath, CONFIG_SCOPE_LOCAL, ORIGINAL_NAME_KEY, it)
        }
        getConfig(repoPath, CONFIG_SCOPE_LOCAL, "user.email")?.let {
            setConfig(repoPath, CONFIG_SCOPE_LOCAL, ORIGINAL_EMAIL_KEY, it)
        }
    }

    private fun restoreOriginalIdentity(
        repoPath: String,
        scope: String,
    ) {
        val originalName = getConfig(repoPath, CONFIG_SCOPE_LOCAL, ORIGINAL_NAME_KEY)
        val originalEmail = getConfig(repoPath, CONFIG_SCOPE_LOCAL, ORIGINAL_EMAIL_KEY)

        if (originalName != null) {
            setConfig(repoPath, scope, "user.name", originalName)
        } else {
            unsetConfig(repoPath, scope, "user.name")
        }
        if (originalEmail != null) {
            setConfig(repoPath, scope, "user.email", originalEmail)
        } else {
            unsetConfig(repoPath, scope, "user.email")
        }
    }

    /**
     * 同一仓库存在多个 worktree 时，local 配置会被共享，必须启用 worktree 级配置，
     * 钩子才会写入 `config.worktree` 而不是共享的 `config`。
     */
    private fun enableWorktreeConfigIfNeeded(repoPath: String) {
        val list = runGit(repoPath, "worktree", "list", "--porcelain")
        if (list.exitCode != 0) return

        val worktreeCount = list.output.lineSequence().count { it.startsWith("worktree ") }
        if (worktreeCount > 1 && getConfig(repoPath, CONFIG_SCOPE_LOCAL, "extensions.worktreeConfig") != "true") {
            setConfig(repoPath, CONFIG_SCOPE_LOCAL, "extensions.worktreeConfig", "true")
            println("[GitHook] Enabled extensions.worktreeConfig for multi-worktree repository.")
        }
    }

    // ------------------------------------------------------------------
    // 钩子文件
    // ------------------------------------------------------------------

    /**
     * `core.hooksPath` 如果指向仓库外，很可能被多个仓库共用。
     * 此时每个仓库安装都会覆盖同名钩子，规则会串仓，因此直接拒绝安装并提示。
     */
    private fun hooksPathProblem(repoPath: String): HookError? {
        val configured = runGit(repoPath, "config", "--get", "core.hooksPath")
        if (configured.exitCode != 0 || configured.output.isBlank()) return null

        val raw = configured.output.trim()
        // Git 会展开 core.hooksPath 里的 ~/，这里也要展开，否则会把家目录误判成仓库内相对路径
        val home = System.getProperty("user.home")
        val expanded =
            when {
                raw == "~" -> home
                raw.startsWith("~/") || raw.startsWith("~\\") -> home + raw.substring(1)
                else -> raw
            }
        val hooksPath =
            runCatching {
                (if (File(expanded).isAbsolute) File(expanded) else File(repoPath, expanded)).canonicalFile
            }.getOrNull() ?: return null
        val repoRoot = runCatching { File(repoPath).canonicalFile }.getOrNull() ?: return null

        val prefix = repoRoot.path + File.separator
        val insideRepo =
            if (IS_WINDOWS) {
                hooksPath.path.lowercase().startsWith(prefix.lowercase())
            } else {
                hooksPath.path.startsWith(prefix)
            }
        if (insideRepo) return null

        return HookError.HooksPathOutside(hooksPath.path)
    }

    private fun resolveHooksDir(repoPath: String): File {
        val absolute = runGit(repoPath, "rev-parse", "--path-format=absolute", "--git-path", "hooks")
        if (absolute.exitCode == 0 && absolute.output.isNotBlank()) {
            val dir = File(absolute.output)
            if (dir.isAbsolute) return dir
        }

        val relative = runGit(repoPath, "rev-parse", "--git-path", "hooks")
        if (relative.exitCode == 0 && relative.output.isNotBlank()) {
            val dir = File(relative.output)
            return if (dir.isAbsolute) dir else File(repoPath, relative.output)
        }

        return File(repoPath, ".git").let { dotGit ->
            if (dotGit.isDirectory) File(dotGit, "hooks") else File(repoPath, "hooks")
        }
    }

    private fun backupExistingHook(
        hooksDir: File,
        name: String,
    ) {
        val target = File(hooksDir, name)
        if (!target.isFile || isManagedHook(target)) return

        val backup = File(hooksDir, name + HookScripts.BACKUP_SUFFIX)
        runCatching {
            if (backup.exists()) backup.delete()
            if (!target.renameTo(backup)) {
                target.copyTo(backup, overwrite = true)
                target.delete()
            }
            makeExecutable(backup)
            println("[GitHook] Backed up existing hook [$name] to [${backup.name}].")
        }.onFailure {
            AppLog.write("Failed to back up existing hook [$name]: ${it.message}")
        }
    }

    private fun writeHook(
        file: File,
        script: String,
    ) {
        // 先写临时文件再原子替换，避免进程中断留下半截脚本
        val directory = file.parentFile ?: error("钩子目录不存在：${file.absolutePath}")
        val temp = File(directory, "${file.name}.tmp-${System.nanoTime()}")
        try {
            temp.writeText(script.replace("\r\n", "\n"), StandardCharsets.UTF_8)
            makeExecutable(temp)
            try {
                Files.move(
                    temp.toPath(),
                    file.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: Exception) {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            if (temp.exists()) temp.delete()
        }
        makeExecutable(file)
    }

    /**
     * 删除 Git Juggler 托管的钩子，并恢复安装前的用户钩子备份。
     *
     * @return 是否发生了改动
     */
    private fun removeManagedHook(
        hooksDir: File,
        name: String,
    ): Boolean {
        val target = File(hooksDir, name)
        var changed = false

        if (isManagedHook(target) && target.delete()) {
            changed = true
        }

        val backup = File(hooksDir, name + HookScripts.BACKUP_SUFFIX)
        if (backup.isFile && !target.exists() && backup.renameTo(target)) {
            makeExecutable(target)
            changed = true
        }

        return changed
    }

    private fun isManagedHook(file: File): Boolean {
        if (!file.isFile) return false
        val text = runCatching { file.readText(StandardCharsets.UTF_8) }.getOrNull() ?: return false
        return text.contains(HookScripts.MARKER)
    }

    private fun readHookVersion(file: File): Int? {
        if (!file.isFile) return null
        val text = runCatching { file.readText(StandardCharsets.UTF_8) }.getOrNull() ?: return null
        return HOOK_VERSION_REGEX
            .find(text)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
    }

    private fun makeExecutable(file: File) {
        try {
            val path = file.toPath()
            val permissions = Files.getPosixFilePermissions(path)
            permissions.add(PosixFilePermission.OWNER_EXECUTE)
            permissions.add(PosixFilePermission.GROUP_EXECUTE)
            permissions.add(PosixFilePermission.OTHERS_EXECUTE)
            Files.setPosixFilePermissions(path, permissions)
        } catch (_: Exception) {
            // Windows 不支持 POSIX 权限，忽略
        }
    }

    // ------------------------------------------------------------------
    // git 命令与配置
    // ------------------------------------------------------------------

    private fun configScope(repoPath: String): String =
        if (getConfig(repoPath, CONFIG_SCOPE_LOCAL, "extensions.worktreeConfig") == "true") {
            CONFIG_SCOPE_WORKTREE
        } else {
            CONFIG_SCOPE_LOCAL
        }

    private fun getConfig(
        repoPath: String,
        scope: String,
        key: String,
    ): String? {
        val result = runGit(repoPath, "config", scope, "--get", key)
        return result.output.takeIf { result.exitCode == 0 && it.isNotEmpty() }
    }

    private fun setConfig(
        repoPath: String,
        scope: String,
        key: String,
        value: String,
    ) {
        runGit(repoPath, "config", scope, key, value)
    }

    private fun unsetConfig(
        repoPath: String,
        scope: String,
        key: String,
    ) {
        runGit(repoPath, "config", scope, "--unset-all", key)
    }

    private fun runGit(
        repoPath: String,
        vararg args: String,
    ): GitResult =
        try {
            val process =
                ProcessBuilder(listOf("git", "-C", repoPath, *args))
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start()
            // 先读完 stdout 再 waitFor，避免缓冲区写满导致死锁
            val output =
                process.inputStream
                    .bufferedReader(StandardCharsets.UTF_8)
                    .use { it.readText() }
                    .trim()
            GitResult(process.waitFor(), output)
        } catch (exception: Exception) {
            GitResult(-1, "")
        }

    private data class GitResult(
        val exitCode: Int,
        val output: String,
    )
}
