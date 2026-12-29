package org.howshine.gitjuggler.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.howshine.gitjuggler.i18n.Strings
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.RepoStatus
import org.howshine.gitjuggler.model.Settings
import org.howshine.gitjuggler.model.hasIdentityConfig
import org.howshine.gitjuggler.util.AppLog
import org.howshine.gitjuggler.util.GitHookUtils
import org.howshine.gitjuggler.util.GitRepositoryUtils
import org.howshine.gitjuggler.util.RepoPathUtils

/**
 * MainScreen 的状态与仓库操作编排。
 *
 * 不依赖 Compose 组合环境：UI 只负责布局和把事件转发过来，
 * 保存配置、同步钩子、刷新状态等逻辑可以单独做单元测试。
 */
class MainController(
    private val scope: CoroutineScope,
    private val settings: () -> Settings,
    private val strings: () -> Strings,
    private val saveSettings: suspend (Settings) -> Result<Unit>,
    private val onNotice: (Notice) -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    var statuses by mutableStateOf<Map<String, RepoStatus>>(emptyMap())
        private set
    var refreshing by mutableStateOf(false)
        private set

    fun notify(notice: Notice) = onNotice(notice)

    fun notify(
        message: String,
        level: NoticeLevel = NoticeLevel.ERROR,
    ) {
        notify(Notice(message, level))
    }

    /** 读取所有项目状态；showSpinner=false 用于静默刷新（例如窗口重新获得焦点）。 */
    suspend fun refresh(
        useSettings: Settings,
        showSpinner: Boolean = true,
    ) {
        if (showSpinner) refreshing = true
        try {
            statuses =
                withContext(ioDispatcher) {
                    // 项目多时并行读取，同时限制并发，避免一次开太多 git 进程
                    val semaphore = Semaphore(4)
                    useSettings.projectBindings
                        .map { binding ->
                            async {
                                semaphore.withPermit {
                                    val snapshot = GitRepositoryUtils.readSnapshot(binding.repoPath)
                                    val hooks = GitHookUtils.inspectHooks(binding.repoPath)
                                    binding.repoPath to buildRepoStatus(binding, useSettings.identities, snapshot, hooks)
                                }
                            }
                        }.awaitAll()
                        .toMap()
                }
        } catch (e: CancellationException) {
            // 界面切换/离开组合时刷新会被取消，这是正常流程，不应提示失败。
            throw e
        } catch (e: Exception) {
            AppLog.write("Refresh repository status failed: ${e.message}")
            notify(strings().refreshFailed(e.message ?: strings().common.notSet))
        } finally {
            refreshing = false
        }
    }

    /** 按最新配置同步钩子；返回需要提示给用户的错误。 */
    suspend fun syncHooks(
        updated: Settings,
        repoPath: String?,
    ): List<String> =
        withContext(ioDispatcher) {
            val s = strings()
            if (repoPath != null) {
                val binding = updated.projectBindings.find { RepoPathUtils.matches(it.repoPath, repoPath) }
                if (binding == null) {
                    // 仓库已被移除：尽力卸载，失败只记日志，避免“移除一个已删除的目录”还弹错误
                    val result = GitHookUtils.uninstallHook(repoPath)
                    if (!result.success) {
                        AppLog.write("Failed to uninstall hooks of removed repository: ${result.error} [$repoPath]")
                    }
                    return@withContext emptyList()
                }
                val errors = mutableListOf<String>()
                val hookResult =
                    if (!binding.hasIdentityConfig()) {
                        GitHookUtils.uninstallHook(repoPath)
                    } else {
                        GitHookUtils.installHook(repoPath, updated)
                    }
                if (!hookResult.success) {
                    errors += s.hookMessage(hookResult.error)
                }
                val credentialResult = GitHookUtils.syncGithubUsername(repoPath, binding.githubUsername)
                if (!credentialResult.success) {
                    errors += s.hookMessage(credentialResult.error)
                }
                errors
            } else {
                coroutineScope {
                    val semaphore = Semaphore(4)
                    updated.projectBindings
                        .map { binding ->
                            async {
                                semaphore.withPermit {
                                    val messages = mutableListOf<String>()
                                    if (binding.hasIdentityConfig()) {
                                        val result = GitHookUtils.installHook(binding.repoPath, updated)
                                        if (!result.success) {
                                            messages += "${binding.repoPath}: ${s.hookMessage(result.error)}"
                                        }
                                    }
                                    val credentialResult =
                                        GitHookUtils.syncGithubUsername(binding.repoPath, binding.githubUsername)
                                    if (!credentialResult.success) {
                                        messages += "${binding.repoPath}: ${s.hookMessage(credentialResult.error)}"
                                    }
                                    messages.forEach { AppLog.write(it) }
                                    messages
                                }
                            }
                        }.awaitAll()
                        .flatten()
                }
            }
        }

    /** 保存配置并同步钩子、刷新状态；成功消息只在保存和同步都成功时提示。 */
    fun persist(
        updated: Settings,
        syncRepo: String? = null,
        successMessage: String? = null,
    ) {
        scope.launch {
            val saved = saveSettings(updated)
            if (saved.isFailure) {
                val s = strings()
                notify(s.saveFailed(saved.exceptionOrNull()?.message ?: s.common.notSet))
                return@launch
            }
            val hookError = syncHooks(updated, syncRepo).firstOrNull()
            if (hookError != null) {
                notify(hookError)
            } else if (successMessage != null) {
                notify(successMessage, NoticeLevel.SUCCESS)
            }
            refresh(updated, showSpinner = false)
        }
    }

    /** 修改指定项目并持久化；使用当前最新配置，避免闭包拿到过期 settings。 */
    fun updateProject(
        binding: ProjectBinding,
        successMessage: String? = null,
        transform: (ProjectBinding) -> ProjectBinding,
    ) {
        val current = settings()
        val updated =
            current.copy(
                projectBindings =
                    current.projectBindings.map {
                        if (it.repoPath == binding.repoPath) transform(it) else it
                    },
            )
        persist(updated, binding.repoPath, successMessage)
    }

    /** 设置里的“立即同步所有项目”。 */
    suspend fun syncAll(): Notice {
        val current = settings()
        val s = strings()
        val errors = syncHooks(current, null)
        refresh(current, showSpinner = false)
        return if (errors.isEmpty()) {
            Notice(
                s.syncedProjects(
                    current.projectBindings.count { it.hasIdentityConfig() || it.githubUsername != null },
                ),
                NoticeLevel.SUCCESS,
            )
        } else {
            Notice(errors.first(), NoticeLevel.ERROR)
        }
    }
}
