package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.AppInfo
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.Preferences
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import org.howshine.gitjuggler.util.UpdateCheckResult
import kotlin.test.Test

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
}
