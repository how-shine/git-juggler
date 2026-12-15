package com.github.howshine.gitjuggler.ui

import com.github.howshine.gitjuggler.i18n.ZhStrings
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.Settings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MainControllerTest {
    @Test
    fun persistReportsSaveFailureWithoutSuccessMessage() =
        runTest {
            val notices = mutableListOf<Notice>()
            var saved: Settings? = null
            val controller =
                MainController(
                    scope = this,
                    ioDispatcher = UnconfinedTestDispatcher(testScheduler),
                    settings = { Settings() },
                    strings = { ZhStrings },
                    saveSettings = {
                        saved = it
                        Result.failure(IllegalStateException("disk full"))
                    },
                    onNotice = { notices += it },
                )

            val updated = Settings(projectBindings = listOf(ProjectBinding(repoPath = "/tmp/demo")))
            controller.persist(updated, successMessage = "should not appear")
            advanceUntilIdle()

            assertEquals(updated, saved)
            val notice = notices.single()
            assertEquals(NoticeLevel.ERROR, notice.level)
            assertTrue(notice.message.contains("disk full"))
            assertFalse(notice.message.contains("should not appear"))
        }

    @Test
    fun persistShowsSuccessOnlyAfterSaveSucceeds() =
        runTest {
            val notices = mutableListOf<Notice>()
            var savedCount = 0
            val controller =
                MainController(
                    scope = this,
                    ioDispatcher = UnconfinedTestDispatcher(testScheduler),
                    settings = { Settings() },
                    strings = { ZhStrings },
                    saveSettings = {
                        savedCount++
                        Result.success(Unit)
                    },
                    onNotice = { notices += it },
                )

            // 没有项目：syncHooks 直接返回空，不触碰真实仓库
            controller.persist(Settings(), successMessage = ZhStrings.detail.ruleSaved)
            advanceUntilIdle()

            assertEquals(1, savedCount)
            assertEquals(Notice("规则已保存", NoticeLevel.SUCCESS), notices.single())
        }

    @Test
    fun updateProjectReadsLatestSettings() =
        runTest {
            val saved = mutableListOf<Settings>()
            var current = Settings()
            val controller =
                MainController(
                    scope = this,
                    ioDispatcher = UnconfinedTestDispatcher(testScheduler),
                    settings = { current },
                    strings = { ZhStrings },
                    saveSettings = {
                        saved += it
                        current = it
                        Result.success(Unit)
                    },
                    onNotice = { },
                )

            val binding = ProjectBinding(repoPath = "/tmp/demo")
            current = Settings(projectBindings = listOf(binding))
            controller.updateProject(binding, successMessage = "saved") {
                it.copy(guardMode = GuardMode.WARN)
            }
            advanceUntilIdle()

            assertEquals(1, saved.size)
            assertEquals(
                GuardMode.WARN,
                saved
                    .single()
                    .projectBindings
                    .single()
                    .guardMode,
            )
        }
}
