package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.CompletableDeferred
import org.howshine.gitjuggler.AppInfo
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.Preferences
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import org.howshine.gitjuggler.util.UpdateCheckResult
import kotlin.test.Test
import kotlin.test.assertFalse

@OptIn(ExperimentalTestApi::class)
class SettingsDialogUiTest {
    @Test
    fun rendersAboutSectionWithLinks() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        SettingsDialog(
                            preferences = Preferences(),
                            settingsPath = "/tmp/settings.json",
                            onSyncAll = { Notice("ok") },
                            onOpenConfigDir = { null },
                            onOpenLog = { null },
                            onOpenRepo = { null },
                            onOpenLicense = { null },
                            onSave = { null },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText("Git Juggler v${AppInfo.VERSION}").performScrollTo().assertIsDisplayed()
            onNodeWithText(ZhStrings.settings.checkUpdate).performScrollTo().assertIsDisplayed()
            onNodeWithText(ZhStrings.settings.openRepo).performScrollTo().assertIsDisplayed()
            onNodeWithText(ZhStrings.settings.openLicense).performScrollTo().assertIsDisplayed()
        }

    @Test
    fun showsAvailableUpdateResult() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        SettingsDialog(
                            preferences = Preferences(),
                            settingsPath = "/tmp/settings.json",
                            onSyncAll = { Notice("ok") },
                            onOpenConfigDir = { null },
                            onOpenLog = { null },
                            onOpenRepo = { null },
                            onOpenLicense = { null },
                            onCheckUpdate = {
                                UpdateCheckResult.UpdateAvailable(
                                    latestVersion = "1.2.3",
                                    currentVersion = "1.0.0",
                                    releaseUrl = "https://example.com/release",
                                )
                            },
                            onSave = { null },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.settings.checkUpdate).performScrollTo().performClick()
            onNodeWithText(ZhStrings.updateAvailable("1.2.3", "1.0.0"))
                .performScrollTo()
                .assertIsDisplayed()
            onNodeWithText(ZhStrings.settings.openReleasePage).performScrollTo().assertIsDisplayed()
        }

    @Test
    fun showsFailureWhenOpeningReleasePageFails() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        SettingsDialog(
                            preferences = Preferences(),
                            settingsPath = "/tmp/settings.json",
                            onSyncAll = { Notice("ok") },
                            onOpenConfigDir = { null },
                            onOpenLog = { null },
                            onOpenRepo = { null },
                            onOpenLicense = { null },
                            onOpenReleasePage = { Notice("打开失败：$it", NoticeLevel.ERROR) },
                            onCheckUpdate = {
                                UpdateCheckResult.UpdateAvailable(
                                    latestVersion = "1.2.3",
                                    currentVersion = "1.0.0",
                                    releaseUrl = "https://example.com/release",
                                )
                            },
                            onSave = { null },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.settings.checkUpdate).performScrollTo().performClick()
            onNodeWithText(ZhStrings.settings.openReleasePage).performScrollTo().performClick()
            onNodeWithText("打开失败：https://example.com/release")
                .performScrollTo()
                .assertIsDisplayed()
        }

    @Test
    fun showsSaveFailureAndStaysOpen() =
        runComposeUiTest {
            var dismissed = false
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        SettingsDialog(
                            preferences = Preferences(),
                            settingsPath = "/tmp/settings.json",
                            onSyncAll = { Notice("ok") },
                            onOpenConfigDir = { null },
                            onOpenLog = { null },
                            onOpenRepo = { null },
                            onOpenLicense = { null },
                            onSave = { ZhStrings.saveFailed("磁盘已满") },
                            onDismiss = { dismissed = true },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.common.save).performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.saveFailed("磁盘已满"))
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            onNodeWithText(ZhStrings.saveFailed("磁盘已满"))
                .performScrollTo()
                .assertIsDisplayed()
            assertFalse(dismissed)
        }

    @Test
    fun showsMaintenanceActionFailures() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        SettingsDialog(
                            preferences = Preferences(),
                            settingsPath = "/tmp/settings.json",
                            onSyncAll = { Notice("同步失败", NoticeLevel.ERROR) },
                            onOpenConfigDir = { Notice("无法打开配置目录", NoticeLevel.ERROR) },
                            onOpenLog = { Notice("无法打开日志", NoticeLevel.ERROR) },
                            onOpenRepo = { Notice("无法打开仓库", NoticeLevel.ERROR) },
                            onOpenLicense = { Notice("无法打开许可证", NoticeLevel.ERROR) },
                            onSave = { null },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.settings.syncAll).performScrollTo().performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("同步失败").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("同步失败").performScrollTo().assertIsDisplayed()

            onNodeWithText(ZhStrings.settings.openConfigDir).performScrollTo().performClick()
            onNodeWithText("无法打开配置目录").performScrollTo().assertIsDisplayed()

            onNodeWithText(ZhStrings.settings.openLog).performScrollTo().performClick()
            onNodeWithText("无法打开日志").performScrollTo().assertIsDisplayed()

            onNodeWithText(ZhStrings.settings.openRepo).performScrollTo().performClick()
            onNodeWithText("无法打开仓库").performScrollTo().assertIsDisplayed()

            onNodeWithText(ZhStrings.settings.openLicense).performScrollTo().performClick()
            onNodeWithText("无法打开许可证").performScrollTo().assertIsDisplayed()
        }

    @Test
    fun showsUpdateCheckFailureDetail() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        SettingsDialog(
                            preferences = Preferences(),
                            settingsPath = "/tmp/settings.json",
                            onSyncAll = { Notice("ok") },
                            onOpenConfigDir = { null },
                            onOpenLog = { null },
                            onOpenRepo = { null },
                            onOpenLicense = { null },
                            onCheckUpdate = { UpdateCheckResult.Failed("网络不可用") },
                            onSave = { null },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.settings.checkUpdate).performScrollTo().performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.updateCheckFailed("网络不可用"))
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            onNodeWithText(ZhStrings.updateCheckFailed("网络不可用"))
                .performScrollTo()
                .assertIsDisplayed()
        }

    @Test
    fun showsNoReleaseAndUpToDateUpdateResults() =
        runComposeUiTest {
            var nextResult: UpdateCheckResult = UpdateCheckResult.NoRelease
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        SettingsDialog(
                            preferences = Preferences(),
                            settingsPath = "/tmp/settings.json",
                            onSyncAll = { Notice("ok") },
                            onOpenConfigDir = { null },
                            onOpenLog = { null },
                            onOpenRepo = { null },
                            onOpenLicense = { null },
                            onCheckUpdate = { nextResult },
                            onSave = { null },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.settings.checkUpdate).performScrollTo().performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.settings.updateNoRelease)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            onNodeWithText(ZhStrings.settings.updateNoRelease).performScrollTo().assertIsDisplayed()

            nextResult = UpdateCheckResult.UpToDate(currentVersion = AppInfo.VERSION)
            onNodeWithText(ZhStrings.settings.checkUpdate).performScrollTo().performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.updateUpToDate(AppInfo.VERSION))
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            onNodeWithText(ZhStrings.updateUpToDate(AppInfo.VERSION))
                .performScrollTo()
                .assertIsDisplayed()
        }

    @Test
    fun locksDialogWhileSyncingAll() =
        runComposeUiTest {
            val gate = CompletableDeferred<Notice>()
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        SettingsDialog(
                            preferences = Preferences(),
                            settingsPath = "/tmp/settings.json",
                            onSyncAll = { gate.await() },
                            onOpenConfigDir = { null },
                            onOpenLog = { null },
                            onOpenRepo = { null },
                            onOpenLicense = { null },
                            onSave = { null },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.settings.syncAll).performScrollTo().performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.settings.syncing)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            onNodeWithText(ZhStrings.settings.syncing).assertIsDisplayed()
            onNodeWithText(ZhStrings.common.save).assertIsNotEnabled()
            onNodeWithText(ZhStrings.common.cancel).assertIsNotEnabled()

            gate.complete(Notice("同步完成", NoticeLevel.SUCCESS))
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("同步完成").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("同步完成").performScrollTo().assertIsDisplayed()
        }
}
