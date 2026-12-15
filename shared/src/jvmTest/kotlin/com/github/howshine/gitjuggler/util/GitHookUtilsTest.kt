package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.ConfigScope
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.IdentityMode
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RemoteUrlRule
import com.github.howshine.gitjuggler.model.Settings
import kotlinx.coroutines.runBlocking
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

    private fun nativeSettingsFor(
        repo: File,
        guardMode: GuardMode = GuardMode.BLOCK,
    ): Settings {
        val base = settingsFor(repo)
        return base.copy(
            projectBindings =
                base.projectBindings.map {
                    it.copy(identityMode = IdentityMode.INCLUDE_IF, guardMode = guardMode)
                },
        )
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
    fun nativeModeUsesIncludeIfAndFallsBackToOriginal() =
        runBlocking {
            val repo = createRepo()
            try {
                assertTrue(GitHookUtils.installHook(repo.absolutePath, nativeSettingsFor(repo)).success)

                val hooks = GitHookUtils.inspectHooks(repo.absolutePath)
                assertFalse(hooks.postCheckoutInstalled, "原生模式不应安装 post-checkout")
                assertTrue(hooks.prePushInstalled, "守卫仍应安装 pre-push")
                assertTrue(hooks.includeIfInstalled)
                assertTrue(File(repo, ".git/config").readText().contains("git-juggler:includeIf"))

                // master 命中规则：includeIf onbranch 生效
                assertEquals("Work User", git(repo, "config", "user.name").trim())
                assertEquals("work@test", git(repo, "config", "user.email").trim())

                File(repo, "init.txt").writeText("init")
                git(repo, "add", "init.txt")
                git(repo, "commit", "-q", "-m", "init")

                // 未匹配分支回退到安装前的原有 local 身份
                git(repo, "checkout", "-q", "-b", "develop")
                assertEquals("Repo User", git(repo, "config", "user.name").trim())
                assertEquals("repo@test", git(repo, "config", "user.email").trim())

                File(repo, "d.txt").writeText("d")
                git(repo, "add", "d.txt")
                git(repo, "commit", "-q", "-m", "develop")
                assertEquals("Repo User", git(repo, "log", "-1", "--pretty=%an").trim())

                // 切回 master 又能命中规则
                git(repo, "checkout", "-q", "master")
                assertEquals("Work User", git(repo, "config", "user.name").trim())
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun switchingBetweenNativeAndHookModes() =
        runBlocking {
            val repo = createRepo()
            try {
                assertTrue(GitHookUtils.installHook(repo.absolutePath, nativeSettingsFor(repo)).success)
                assertTrue(GitHookUtils.inspectHooks(repo.absolutePath).includeIfInstalled)

                // 切回钩子模式：移除 includeIf 块，重新安装 post-checkout，并立即应用身份
                assertTrue(GitHookUtils.installHook(repo.absolutePath, settingsFor(repo)).success)

                val hooks = GitHookUtils.inspectHooks(repo.absolutePath)
                assertTrue(hooks.postCheckoutInstalled)
                assertTrue(hooks.prePushInstalled)
                assertFalse(hooks.includeIfInstalled)
                assertFalse(File(repo, ".git/config").readText().contains("git-juggler:includeIf"))
                assertEquals("Work User", git(repo, "config", "user.name").trim())
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun nativeUninstallRestoresLocalIdentityAndRemovesBlock() =
        runBlocking {
            val repo = createRepo()
            try {
                assertTrue(GitHookUtils.installHook(repo.absolutePath, nativeSettingsFor(repo)).success)
                assertEquals("Work User", git(repo, "config", "user.name").trim())

                assertTrue(GitHookUtils.uninstallHook(repo.absolutePath).success)

                val hooks = GitHookUtils.inspectHooks(repo.absolutePath)
                assertFalse(hooks.postCheckoutInstalled)
                assertFalse(hooks.prePushInstalled)
                assertFalse(hooks.includeIfInstalled)
                assertFalse(File(repo, ".git/config").readText().contains("git-juggler:includeIf"))
                assertEquals("Repo User", git(repo, "config", "user.name").trim())
                assertEquals("repo@test", git(repo, "config", "user.email").trim())
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun nativeModeWithGuardOffInstallsNoHooks() =
        runBlocking {
            val repo = createRepo()
            try {
                assertTrue(
                    GitHookUtils
                        .installHook(
                            repo.absolutePath,
                            nativeSettingsFor(repo, GuardMode.OFF),
                        ).success,
                )

                val hooks = GitHookUtils.inspectHooks(repo.absolutePath)
                assertFalse(hooks.postCheckoutInstalled)
                assertFalse(hooks.prePushInstalled)
                assertTrue(hooks.includeIfInstalled)
                assertEquals("Work User", git(repo, "config", "user.name").trim())

                git(repo, "checkout", "-q", "-b", "develop")
                assertEquals("Repo User", git(repo, "config", "user.name").trim())
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun nativeModeWorksInLinkedWorktree() =
        runBlocking {
            val repo = createRepo()
            val worktree = Files.createTempDirectory("gj-native-wt").toFile()
            try {
                File(repo, "a.txt").writeText("a")
                git(repo, "add", "a.txt")
                git(repo, "commit", "-q", "-m", "init")

                worktree.deleteRecursively()
                git(repo, "worktree", "add", "-q", "-b", "wt-branch", worktree.absolutePath)

                val baseSettings = nativeSettingsFor(repo)
                val settings =
                    baseSettings.copy(
                        projectBindings =
                            baseSettings.projectBindings.map { binding ->
                                binding.copy(
                                    branches =
                                        binding.branches +
                                            BranchRule(
                                                id = "r2",
                                                branchName = "wt-branch",
                                                identityId = "work",
                                            ),
                                )
                            },
                    )
                assertTrue(GitHookUtils.installHook(repo.absolutePath, settings).success)

                // 主工作区 master 和 linked worktree 的 wt-branch 各自命中 includeIf
                assertEquals("Work User", git(repo, "config", "user.name").trim())
                assertEquals("Work User", git(worktree, "config", "user.name").trim())

                // worktree 切到未匹配分支，只影响自己；主工作区仍是 master 的身份
                git(worktree, "checkout", "-q", "-b", "other")
                assertEquals("Repo User", git(worktree, "config", "user.name").trim())
                assertEquals("Work User", git(repo, "config", "user.name").trim())
            } finally {
                repo.deleteRecursively()
                worktree.deleteRecursively()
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
                assertTrue(exitCode != 0, "未匹配分支也应按兜底身份被拦截: $output")
                assertContains(output, "Git Juggler")
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }

    @Test
    fun nativeModeUsesFallbackIdentity() =
        runBlocking {
            val repo = createRepo()
            try {
                val base = nativeSettingsFor(repo)
                val settings =
                    base.copy(
                        projectBindings =
                            base.projectBindings.map {
                                it.copy(branches = emptyList(), fallbackIdentityId = "work")
                            },
                    )

                assertTrue(GitHookUtils.installHook(repo.absolutePath, settings).success)
                assertEquals("Work User", git(repo, "config", "user.name").trim())

                git(repo, "checkout", "-q", "-b", "develop")
                assertEquals("Work User", git(repo, "config", "user.name").trim())
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun nativeModeMatchesRemoteUrlRulesAndGuards() =
        runBlocking {
            val (repo, remote) = setupRepoWithRemote()
            try {
                // 用正斜杠路径作为 remote URL，避免 Windows 反斜杠在 glob 里转义
                val originUrl = remote.absolutePath.replace('\\', '/')
                git(repo, "remote", "set-url", "origin", originUrl)

                val work = Identity(id = "work", name = "工作", userName = "Work User", userEmail = "work@test")
                val personal = Identity(id = "personal", name = "个人", userName = "Personal", userEmail = "personal@test")
                val settings =
                    Settings(
                        identities = listOf(work, personal),
                        projectBindings =
                            listOf(
                                ProjectBinding(
                                    repoPath = repo.absolutePath,
                                    guardMode = GuardMode.BLOCK,
                                    identityMode = IdentityMode.INCLUDE_IF,
                                    fallbackIdentityId = personal.id,
                                    remoteRules =
                                        listOf(
                                            RemoteUrlRule(id = "rr1", urlPattern = originUrl, identityId = work.id),
                                        ),
                                ),
                            ),
                    )

                assertTrue(GitHookUtils.installHook(repo.absolutePath, settings).success)

                val configText = File(repo, ".git/config").readText()
                assertTrue(configText.contains("hasconfig:remote.*.url:"), "应写入 hasconfig includeIf")
                assertEquals("Work User", git(repo, "config", "user.name").trim())
                assertEquals("work@test", git(repo, "config", "user.email").trim())

                // 未匹配分支也应用远端规则身份
                git(repo, "checkout", "-q", "-b", "feature/x")
                assertEquals("Work User", git(repo, "config", "user.name").trim())

                // 守卫按远端规则检查：错误身份提交被拦截
                commitAs(repo, "Personal User", "personal@test", "wrong identity on remote-rule branch")
                val (exitCode, output) = gitResult(repo, "push", "-u", "origin", "feature/x")
                assertTrue(exitCode != 0, "远端规则身份应被守卫检查: $output")
                assertContains(output, "Git Juggler")
            } finally {
                repo.deleteRecursively()
                remote.deleteRecursively()
            }
        }
}
