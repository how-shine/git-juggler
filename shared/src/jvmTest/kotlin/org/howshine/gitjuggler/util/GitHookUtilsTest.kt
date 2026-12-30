package org.howshine.gitjuggler.util

import kotlinx.coroutines.runBlocking
import org.howshine.gitjuggler.model.BranchRule
import org.howshine.gitjuggler.model.ConfigScope
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.Identity
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.PushCredential
import org.howshine.gitjuggler.model.Settings
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 针对真实 `git` 命令的集成测试：钩子写入、用户钩子备份/恢复、身份生效、pre-push 守卫。
 */
class GitHookUtilsTest {
    private val managedHookNames = listOf("post-checkout", "pre-push")

    private val testJugglerHome = Files.createTempDirectory("gj-test-home").toFile()

    @BeforeTest
    fun setUpJugglerHome() {
        System.setProperty("git-juggler.home", testJugglerHome.absolutePath)
    }

    @AfterTest
    fun tearDownJugglerHome() {
        System.clearProperty("git-juggler.home")
        testJugglerHome.deleteRecursively()
    }

    private fun git(
        repo: File,
        vararg args: String,
    ): String {
        val (exitCode, output) = gitResult(repo, *args)
        check(exitCode == 0) { "git ${args.joinToString(" ")} 执行失败: $output" }
        return output
    }

    private fun gitResult(
        repo: File,
        vararg args: String,
    ): Pair<Int, String> {
        val process =
            ProcessBuilder(listOf("git", "-C", repo.absolutePath, *args))
                .redirectErrorStream(true)
                .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        return process.waitFor() to output
    }

    private fun createRepo(): File {
        val repo = Files.createTempDirectory("gj-hook-it").toFile()
        git(repo, "init", "-q", "-b", "master")
        git(repo, "config", "user.name", "Repo User")
        git(repo, "config", "user.email", "repo@test")
        return repo
    }

    private fun settingsFor(
        repo: File,
        branchName: String = "master",
    ): Settings {
        val identity = Identity(id = "work", name = "工作", userName = "Work User", userEmail = "work@test")
        return Settings(
            identities = listOf(identity),
            projectBindings =
                listOf(
                    ProjectBinding(
                        repoPath = repo.absolutePath,
                        branches = listOf(BranchRule(id = "r1", branchName = branchName, identityId = identity.id)),
                    ),
                ),
        )
    }

    private fun guardSettings(
        repo: File,
        mode: GuardMode = GuardMode.BLOCK,
    ): Settings {
        val work = Identity(id = "work", name = "工作", userName = "Work User", userEmail = "work@test")
        val personal = Identity(id = "personal", name = "个人", userName = "Personal User", userEmail = "personal@test")
        return Settings(
            identities = listOf(work, personal),
            projectBindings =
                listOf(
                    ProjectBinding(
                        repoPath = repo.absolutePath,
                        branches =
                            listOf(
                                BranchRule(id = "r1", branchName = "master", identityId = work.id),
                                BranchRule(id = "r2", branchName = "feature", identityId = work.id),
                            ),
                        guardMode = mode,
                    ),
                ),
        )
    }

    private fun setupRepoWithRemote(): Pair<File, File> {
        val repo = createRepo()
        val remote = Files.createTempDirectory("gj-remote").toFile()
        git(remote, "init", "--bare", "-q")
        File(repo, "base.txt").writeText("base")
        git(repo, "add", "base.txt")
        git(repo, "commit", "-q", "-m", "base")
        git(repo, "remote", "add", "origin", remote.absolutePath)
        git(repo, "push", "-q", "-u", "origin", "master")
        return repo to remote
    }

    private fun commitAs(
        repo: File,
        name: String,
        email: String,
        message: String,
    ) {
        val fileName = "file-${System.nanoTime()}.txt"
        File(repo, fileName).writeText(fileName)
        git(repo, "add", fileName)
        val (code, output) =
            gitResult(
                repo,
                "-c",
                "user.name=$name",
                "-c",
                "user.email=$email",
                "commit",
                "-q",
                "-m",
                message,
            )
        check(code == 0) { "commit 失败: $output" }
    }

    @Test
    fun installAppliesIdentityAndUninstallRestoresOriginal() =
        runBlocking {
            val repo = createRepo()
            try {
                assertTrue(GitHookUtils.installHook(repo.absolutePath, settingsFor(repo)).success)
                assertTrue(GitHookUtils.isHookInstalled(repo.absolutePath))

                assertEquals("Work User", git(repo, "config", "--local", "--get", "user.name").trim())
                assertEquals(
                    "Repo User",
                    git(repo, "config", "--local", "--get", "git-juggler.original.userName").trim(),
                )

                val hooksDir = File(repo, ".git/hooks")
                managedHookNames.forEach { name ->
                    val hook = File(hooksDir, name)
                    assertTrue(hook.isFile, "$name 应该存在")
                    assertTrue(hook.readText().contains(HookScripts.MARKER), "$name 应该带托管标记")
                }
                assertFalse(File(hooksDir, "pre-commit").exists(), "不应安装 pre-commit")

                assertTrue(GitHookUtils.uninstallHook(repo.absolutePath).success)
                assertFalse(GitHookUtils.isHookInstalled(repo.absolutePath))
                managedHookNames.forEach { name ->
                    assertFalse(File(hooksDir, name).exists(), "$name 应该被删除")
                }
                assertEquals("Repo User", git(repo, "config", "--local", "--get", "user.name").trim())
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun existingUserHookIsBackedUpAndRestored() =
        runBlocking {
            val repo = createRepo()
            try {
                val userHook = File(repo, ".git/hooks/post-checkout")
                val userContent = "#!/bin/sh\necho user-hook\n"
                userHook.writeText(userContent)

                assertTrue(GitHookUtils.installHook(repo.absolutePath, settingsFor(repo)).success)
                val backup = File(repo, ".git/hooks/post-checkout${HookScripts.BACKUP_SUFFIX}")
                assertTrue(backup.isFile, "用户钩子应被备份")
                assertEquals(userContent, backup.readText())
                assertTrue(userHook.readText().contains(HookScripts.MARKER))

                assertTrue(GitHookUtils.uninstallHook(repo.absolutePath).success)
                assertTrue(userHook.isFile, "卸载后应恢复用户钩子")
                assertEquals(userContent, userHook.readText())
                assertFalse(backup.exists())
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun uninstallKeepsForeignHook() =
        runBlocking {
            val repo = createRepo()
            try {
                val foreignContent = "#!/bin/sh\necho foreign\n"
                val foreignHook = File(repo, ".git/hooks/post-checkout")
                foreignHook.writeText(foreignContent)

                // 卸载是幂等的：没有托管钩子也算成功，但不能动用户自己的钩子
                assertTrue(GitHookUtils.uninstallHook(repo.absolutePath).success)
                assertEquals(foreignContent, foreignHook.readText())
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun reinstallDoesNotBackUpItsOwnHook() =
        runBlocking {
            val repo = createRepo()
            try {
                val settings = settingsFor(repo)
                assertTrue(GitHookUtils.installHook(repo.absolutePath, settings).success)
                assertTrue(GitHookUtils.installHook(repo.absolutePath, settings).success)

                assertFalse(File(repo, ".git/hooks/post-checkout${HookScripts.BACKUP_SUFFIX}").exists())
                assertEquals(
                    "Repo User",
                    git(repo, "config", "--local", "--get", "git-juggler.original.userName").trim(),
                )
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun installWithoutMatchingRuleRestoresOriginalIdentity() =
        runBlocking {
            val repo = createRepo()
            try {
                val settings = settingsFor(repo, branchName = "master")
                assertTrue(GitHookUtils.installHook(repo.absolutePath, settings).success)
                assertEquals("Work User", git(repo, "config", "--local", "--get", "user.name").trim())

                val movedRule = settingsFor(repo, branchName = "develop")
                assertTrue(GitHookUtils.installHook(repo.absolutePath, movedRule).success)
                assertEquals("Repo User", git(repo, "config", "--local", "--get", "user.name").trim())
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun installRejectsUnboundOrEmptyProject() =
        runBlocking {
            val repo = createRepo()
            try {
                assertFalse(GitHookUtils.installHook(repo.absolutePath, Settings()).success)
                assertFalse(GitHookUtils.installHook(repo.absolutePath, settingsFor(repo).copy(projectBindings = emptyList())).success)
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun hooksSwitchIdentityOnCheckoutAndCommit() =
        runBlocking {
            val repo = createRepo()
            try {
                val work = Identity(id = "work", name = "工作", userName = "Work User", userEmail = "work@test")
                val develop = Identity(id = "develop", name = "开发", userName = "Dev User", userEmail = "dev@test")
                val settings =
                    Settings(
                        identities = listOf(work, develop),
                        projectBindings =
                            listOf(
                                ProjectBinding(
                                    repoPath = repo.absolutePath,
                                    branches =
                                        listOf(
                                            BranchRule(id = "r1", branchName = "master", identityId = work.id),
                                            BranchRule(id = "r2", branchName = "develop", identityId = develop.id),
                                        ),
                                ),
                            ),
                    )

                // 安装时立即对当前分支（master）生效
                assertTrue(GitHookUtils.installHook(repo.absolutePath, settings).success)
                assertEquals("Work User", git(repo, "config", "--local", "--get", "user.name").trim())

                File(repo, "a.txt").writeText("a")
                git(repo, "add", "a.txt")
                git(repo, "commit", "-q", "-m", "commit on master")

                assertEquals("Work User", git(repo, "log", "-1", "--pretty=%an").trim())
                // 当前方案下 author 与 committer 始终相同
                assertEquals("Work User", git(repo, "log", "-1", "--pretty=%cn").trim())

                // 切换分支时由 post-checkout 立即切换身份
                git(repo, "checkout", "-q", "-b", "develop")
                assertEquals("Dev User", git(repo, "config", "--local", "--get", "user.name").trim())

                File(repo, "b.txt").writeText("b")
                git(repo, "add", "b.txt")
                git(repo, "commit", "-q", "-m", "commit on develop")
                assertEquals("Dev User", git(repo, "log", "-1", "--pretty=%an").trim())
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun multiWorktreeUsesSeparateIdentityConfig() =
        runBlocking {
            val repo = createRepo()
            val worktree = Files.createTempDirectory("gj-hook-wt").toFile()
            try {
                File(repo, "a.txt").writeText("a")
                git(repo, "add", "a.txt")
                git(repo, "commit", "-q", "-m", "init")

                worktree.deleteRecursively()
                git(repo, "worktree", "add", "-q", "-b", "worktree-branch", worktree.absolutePath)

                // 安装时检测到多个 worktree，应启用 worktree 级配置
                assertTrue(GitHookUtils.installHook(repo.absolutePath, settingsFor(repo)).success)
                assertEquals("true", git(repo, "config", "--local", "--get", "extensions.worktreeConfig").trim())
                assertEquals("Work User", git(repo, "config", "--get", "user.name").trim())

                // worktree 里切到没有规则的分支：只改该 worktree 的配置，不影响主工作区
                git(worktree, "checkout", "-q", "-b", "other")
                assertEquals("Repo User", git(worktree, "config", "--get", "user.name").trim())
                assertEquals("Work User", git(repo, "config", "--get", "user.name").trim())
            } finally {
                repo.deleteRecursively()
                worktree.deleteRecursively()
            }
        }

    @Test
    fun uninstallClearsWorktreeOverrides() =
        runBlocking {
            val repo = createRepo()
            val worktree = Files.createTempDirectory("gj-hook-wt-uninstall").toFile()
            try {
                File(repo, "a.txt").writeText("a")
                git(repo, "add", "a.txt")
                git(repo, "commit", "-q", "-m", "init")

                worktree.deleteRecursively()
                git(repo, "worktree", "add", "-q", "-b", "worktree-branch", worktree.absolutePath)

                assertTrue(GitHookUtils.installHook(repo.absolutePath, settingsFor(repo)).success)
                assertEquals("true", git(repo, "config", "--local", "--get", "extensions.worktreeConfig").trim())
                assertEquals("Work User", git(repo, "config", "--worktree", "--get", "user.name").trim())

                assertTrue(GitHookUtils.uninstallHook(repo.absolutePath).success)

                // worktree 级覆盖应被清理，回落到安装前的仓库身份
                assertTrue(
                    gitResult(repo, "config", "--worktree", "--get", "user.name").first != 0,
                    "worktree 级 user.name 应被清除",
                )
                assertEquals("Repo User", git(repo, "config", "--get", "user.name").trim())
            } finally {
                repo.deleteRecursively()
                worktree.deleteRecursively()
            }
        }

    @Test
    fun chainedUserHookStillRuns() =
        runBlocking {
            val repo = createRepo()
            try {
                // 空仓库执行 checkout -b 不会更新工作区，也就不会触发 post-checkout，先做一个提交
                File(repo, "init.txt").writeText("init")
                git(repo, "add", "init.txt")
                git(repo, "commit", "-q", "-m", "init")

                val marker = File(repo, "user-hook-ran.txt")
                File(repo, ".git/hooks/post-checkout").writeText(
                    "#!/bin/sh\necho ran > '${marker.absolutePath.replace("\\", "/")}'\n",
                )

                assertTrue(GitHookUtils.installHook(repo.absolutePath, settingsFor(repo)).success)
                val output = git(repo, "checkout", "-b", "feature")
                val backup = File(repo, ".git/hooks/post-checkout${HookScripts.BACKUP_SUFFIX}")

                assertTrue(
                    marker.isFile,
                    "用户原有 post-checkout 应该被链式执行。backup=${backup.isFile}, checkout 输出: $output",
                )
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun guardBlocksPushWithWrongIdentity() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                assertTrue(GitHookUtils.installHook(repo.absolutePath, guardSettings(repo)).success)
                commitAs(repo, "Personal User", "personal@test", "wrong identity")

                val (exitCode, output) = gitResult(repo, "push", "origin", "master")
                assertTrue(exitCode != 0, "推送应该被拦截: $output")
                assertContains(output, "Git Juggler")
                assertContains(output, "personal@test")
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun guardAllowsPushWithCorrectIdentity() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                assertTrue(GitHookUtils.installHook(repo.absolutePath, guardSettings(repo)).success)
                commitAs(repo, "Work User", "work@test", "correct identity")

                val (exitCode, output) = gitResult(repo, "push", "origin", "master")
                assertEquals(0, exitCode, output)
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun guardChecksNewBranchPush() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                assertTrue(GitHookUtils.installHook(repo.absolutePath, guardSettings(repo)).success)
                git(repo, "checkout", "-q", "-b", "feature")
                commitAs(repo, "Personal User", "personal@test", "wrong on new branch")

                val (exitCode, output) = gitResult(repo, "push", "-u", "origin", "feature")
                assertTrue(exitCode != 0, "新分支首次推送也应该被拦截: $output")
                assertContains(output, "Git Juggler")
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun guardWarnModeOnlyWarns() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                assertTrue(GitHookUtils.installHook(repo.absolutePath, guardSettings(repo, GuardMode.WARN)).success)
                commitAs(repo, "Personal User", "personal@test", "wrong identity in warn mode")

                val (exitCode, output) = gitResult(repo, "push", "origin", "master")
                assertEquals(0, exitCode, output)
                assertContains(output, "WARN")
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun guardSkipsThirdPartyCommits() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                assertTrue(GitHookUtils.installHook(repo.absolutePath, guardSettings(repo)).success)
                commitAs(repo, "Colleague", "colleague@test", "third party commit")

                val (exitCode, output) = gitResult(repo, "push", "origin", "master")
                assertEquals(0, exitCode, output)
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun guardCanBeDisabledAndNoVerifyBypasses() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                // OFF：不安装 pre-push
                assertTrue(GitHookUtils.installHook(repo.absolutePath, guardSettings(repo, GuardMode.OFF)).success)
                assertFalse(GitHookUtils.inspectHooks(repo.absolutePath).prePushInstalled)

                commitAs(repo, "Personal User", "personal@test", "off mode")
                assertEquals(0, gitResult(repo, "push", "origin", "master").first)

                // BLOCK 下 --no-verify 可以绕过
                assertTrue(GitHookUtils.installHook(repo.absolutePath, guardSettings(repo, GuardMode.BLOCK)).success)
                commitAs(repo, "Personal User", "personal@test", "bypass")
                val (exitCode, output) = gitResult(repo, "push", "--no-verify", "origin", "master")
                assertEquals(0, exitCode, output)
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun refusesHooksPathSharedOutsideRepo() =
        runBlocking {
            val repo = createRepo()
            val shared = Files.createTempDirectory("gj-shared-hooks").toFile()
            try {
                git(repo, "config", "core.hooksPath", shared.absolutePath)

                val result = GitHookUtils.installHook(repo.absolutePath, settingsFor(repo))
                assertFalse(result.success)
                assertTrue(result.error is HookError.HooksPathOutside)
                assertFalse(File(shared, "post-checkout").exists(), "共享目录里不应写入钩子")
            } finally {
                repo.deleteRecursively()
                shared.deleteRecursively()
            }
        }

    @Test
    fun allowsHooksPathInsideRepo() =
        runBlocking {
            val repo = createRepo()
            try {
                git(repo, "config", "core.hooksPath", ".githooks")

                assertTrue(GitHookUtils.installHook(repo.absolutePath, settingsFor(repo)).success)

                val hook = File(repo, ".githooks/post-checkout")
                assertTrue(hook.isFile, "钩子应写入仓库内的 .githooks")
                assertTrue(hook.readText().contains(HookScripts.MARKER))
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun previewPushListsCommitsAfterRemoteRef() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                commitAs(repo, "Work User", "work@test", "new commit")
                assertTrue(GitRepositoryUtils.readSnapshot(repo.absolutePath).remoteUrls.isNotEmpty())

                val preview = GitRepositoryUtils.previewPush(repo.absolutePath, "master")

                assertTrue(preview.usedRemoteRef)
                assertEquals("origin/master", preview.baseRef)
                assertEquals(1, preview.commits.size)
                assertEquals("Work User", preview.commits.single().authorName)
                assertEquals("work@test", preview.commits.single().authorEmail)
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun previewPushFallsBackForUnknownRemoteBranch() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                commitAs(repo, "Personal User", "personal@test", "local only")

                val preview = GitRepositoryUtils.previewPush(repo.absolutePath, "release")

                assertFalse(preview.usedRemoteRef)
                assertNull(preview.baseRef)
                assertEquals(1, preview.commits.size)
                assertEquals("personal@test", preview.commits.single().authorEmail)
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun snapshotReportsIdentityScopeAndManagedFlag() =
        runBlocking {
            val repo = createRepo()
            try {
                val before = GitRepositoryUtils.readSnapshot(repo.absolutePath)
                val localBefore = before.identityLayers.lastOrNull { it.email != null }
                assertEquals(ConfigScope.LOCAL, localBefore?.scope)
                assertEquals("Repo User", localBefore?.name)
                assertEquals("repo@test", localBefore?.email)
                assertFalse(before.managedByJuggler)

                assertTrue(GitHookUtils.installHook(repo.absolutePath, settingsFor(repo)).success)

                val after = GitRepositoryUtils.readSnapshot(repo.absolutePath)
                val localAfter = after.identityLayers.lastOrNull { it.email != null }
                assertEquals(ConfigScope.LOCAL, localAfter?.scope)
                assertEquals("Work User", localAfter?.name)
                assertTrue(after.managedByJuggler)
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun fallbackIdentityAppliesAndGuardsUnmatchedBranches() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                val work = Identity(id = "work", name = "工作", userName = "Work User", userEmail = "work@test")
                val personal = Identity(id = "personal", name = "个人", userName = "Personal", userEmail = "personal@test")
                val settings =
                    Settings(
                        identities = listOf(work, personal),
                        projectBindings =
                            listOf(
                                ProjectBinding(
                                    repoPath = repo.absolutePath,
                                    branches = emptyList(),
                                    fallbackIdentityId = work.id,
                                ),
                            ),
                    )

                assertTrue(GitHookUtils.installHook(repo.absolutePath, settings).success)
                assertEquals("Work User", git(repo, "config", "--local", "--get", "user.name").trim())

                git(repo, "checkout", "-q", "-b", "feature/x")
                assertEquals("Work User", git(repo, "config", "--local", "--get", "user.name").trim())

                commitAs(repo, "Personal User", "personal@test", "wrong identity on fallback branch")
                val (exitCode, output) = gitResult(repo, "push", "-u", "origin", "feature/x")
                assertTrue(exitCode != 0, "未匹配分支也应按仓库默认身份被拦截: $output")
                assertContains(output, "Git Juggler")
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun pushUsernameIsManagedLocallyPerHostAndRestored() =
        runBlocking {
            val repo = createRepo()
            try {
                assertTrue(
                    GitHookUtils
                        .syncPushCredential(repo.absolutePath, PushCredential("gitlab.com", "gitlab-user"))
                        .success,
                )
                assertEquals(
                    "gitlab-user",
                    git(repo, "config", "--local", "--get", "credential.https://gitlab.com.username").trim(),
                )
                assertEquals("gitlab-user", GitHookUtils.readPushUsername(repo.absolutePath, "https", "gitlab.com"))

                assertTrue(
                    GitHookUtils
                        .syncPushCredential(
                            repo.absolutePath,
                            PushCredential(host = "10.10.0.85", username = "http-user", scheme = "http"),
                        ).success,
                )
                assertEquals(
                    "http-user",
                    git(repo, "config", "--local", "--get", "credential.http://10.10.0.85.username").trim(),
                )
                assertEquals("http-user", GitHookUtils.readPushUsername(repo.absolutePath, "http", "10.10.0.85"))
                assertTrue(
                    gitResult(repo, "config", "--local", "--get", "credential.https://10.10.0.85.username").first != 0,
                )
                assertTrue(GitHookUtils.syncPushCredential(repo.absolutePath, null).success)
                assertTrue(
                    gitResult(repo, "config", "--local", "--get", "credential.http://10.10.0.85.username").first != 0,
                )

                assertTrue(
                    GitHookUtils
                        .syncPushCredential(repo.absolutePath, PushCredential("gitlab.com", "gitlab-user"))
                        .success,
                )
                assertTrue(
                    gitResult(repo, "config", "--local", "--get", "git-juggler.original.pushUsername").first != 0,
                )

                assertTrue(
                    GitHookUtils
                        .syncPushCredential(repo.absolutePath, PushCredential("gitlab.com", "gitlab-user-2"))
                        .success,
                )
                assertEquals(
                    "gitlab-user-2",
                    git(repo, "config", "--local", "--get", "credential.https://gitlab.com.username").trim(),
                )

                assertTrue(GitHookUtils.syncPushCredential(repo.absolutePath, null).success)
                assertTrue(
                    gitResult(repo, "config", "--local", "--get", "credential.https://gitlab.com.username").first != 0,
                )

                git(repo, "config", "--local", "credential.https://gitlab.com.username", "original-user")
                assertTrue(
                    GitHookUtils
                        .syncPushCredential(repo.absolutePath, PushCredential("gitlab.com", "gitlab-user"))
                        .success,
                )
                assertEquals(
                    "original-user",
                    git(repo, "config", "--local", "--get", "git-juggler.original.pushUsername").trim(),
                )

                // 切换主机时恢复旧主机配置，再管理新主机
                assertTrue(
                    GitHookUtils
                        .syncPushCredential(repo.absolutePath, PushCredential("github.com", "github-user"))
                        .success,
                )
                assertEquals(
                    "original-user",
                    git(repo, "config", "--local", "--get", "credential.https://gitlab.com.username").trim(),
                )
                assertEquals(
                    "github-user",
                    git(repo, "config", "--local", "--get", "credential.https://github.com.username").trim(),
                )
                assertTrue(GitHookUtils.uninstallHook(repo.absolutePath).success)
                assertEquals(
                    "original-user",
                    git(repo, "config", "--local", "--get", "credential.https://gitlab.com.username").trim(),
                )
                assertTrue(
                    gitResult(repo, "config", "--local", "--get", "credential.https://github.com.username").first != 0,
                )
                assertTrue(
                    gitResult(repo, "config", "--local", "--get", "git-juggler.managed.pushUsernameHost").first != 0,
                )
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun brokenBranchRuleDoesNotApplyFallbackAndBlocksPush() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                val work = Identity(id = "work", name = "工作", userName = "Work User", userEmail = "work@test")
                val personal = Identity(id = "personal", name = "个人", userName = "Personal", userEmail = "personal@test")
                val binding =
                    ProjectBinding(
                        repoPath = repo.absolutePath,
                        branches =
                            listOf(
                                BranchRule(id = "r1", branchName = "master", identityId = work.id),
                                BranchRule(id = "r2", branchName = "feature/broken", identityId = work.id),
                            ),
                        fallbackIdentityId = personal.id,
                    )
                val enabledSettings = Settings(identities = listOf(work, personal), projectBindings = listOf(binding))
                assertTrue(GitHookUtils.installHook(repo.absolutePath, enabledSettings).success)
                git(repo, "checkout", "-q", "-b", "feature/broken")
                assertEquals("Work User", git(repo, "config", "--local", "--get", "user.name").trim())

                val disabledWork = work.copy(enable = false)
                val brokenSettings =
                    Settings(identities = listOf(disabledWork, personal), projectBindings = listOf(binding))
                assertTrue(GitHookUtils.installHook(repo.absolutePath, brokenSettings).success)
                // 失效分支规则不应用默认身份，也不恢复原有/全局身份
                assertEquals("Work User", git(repo, "config", "--local", "--get", "user.name").trim())
                assertEquals("work@test", git(repo, "config", "--local", "--get", "user.email").trim())

                commitAs(repo, "Work User", "work@test", "commit on broken rule branch")
                val (exitCode, output) = gitResult(repo, "push", "-u", "origin", "feature/broken")
                assertTrue(exitCode != 0, "失效分支规则的推送应被阻止: $output")
                assertContains(output, "cannot verify push")
                assertContains(output, "push blocked")
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun brokenDefaultIdentityDoesNotRestoreOriginalAndBlocksPush() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                val work = Identity(id = "work", name = "工作", userName = "Work User", userEmail = "work@test")
                val personal = Identity(id = "personal", name = "个人", userName = "Personal", userEmail = "personal@test")
                val binding =
                    ProjectBinding(
                        repoPath = repo.absolutePath,
                        branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = work.id)),
                        fallbackIdentityId = personal.id,
                    )
                val enabledSettings = Settings(identities = listOf(work, personal), projectBindings = listOf(binding))
                assertTrue(GitHookUtils.installHook(repo.absolutePath, enabledSettings).success)
                git(repo, "checkout", "-q", "-b", "feature/new")
                assertEquals("Personal", git(repo, "config", "--local", "--get", "user.name").trim())

                val disabledPersonal = personal.copy(enable = false)
                val brokenSettings =
                    Settings(identities = listOf(work, disabledPersonal), projectBindings = listOf(binding))
                assertTrue(GitHookUtils.installHook(repo.absolutePath, brokenSettings).success)
                // 默认身份失效时不静默恢复原有身份
                assertEquals("Personal", git(repo, "config", "--local", "--get", "user.name").trim())
                assertEquals("personal@test", git(repo, "config", "--local", "--get", "user.email").trim())

                commitAs(repo, "Personal", "personal@test", "commit on broken default branch")
                val (exitCode, output) = gitResult(repo, "push", "-u", "origin", "feature/new")
                assertTrue(exitCode != 0, "默认身份失效的推送应被阻止: $output")
                assertContains(output, "repository default identity is missing or disabled")
                assertContains(output, "push blocked")
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }
}
