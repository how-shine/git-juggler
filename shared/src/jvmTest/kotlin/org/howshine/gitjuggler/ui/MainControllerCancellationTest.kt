package org.howshine.gitjuggler.ui

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.Settings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MainControllerCancellationTest {
    @Test
    fun refreshCancellationDoesNotNotifyOrLogFailure() =
        runTest {
            val notices = mutableListOf<Notice>()
            val controller =
                MainController(
                    scope = this,
                    ioDispatcher = UnconfinedTestDispatcher(testScheduler),
                    settings = { Settings() },
                    strings = { ZhStrings },
                    saveSettings = { Result.success(Unit) },
                    onNotice = { notices += it },
                )

            val job =
                launch(start = CoroutineStart.UNDISPATCHED) {
                    cancel()
                    controller.refresh(Settings())
                }
            advanceUntilIdle()

            assertTrue(notices.isEmpty())
            assertFalse(controller.refreshing)
            assertTrue(job.isCancelled)
        }
}
