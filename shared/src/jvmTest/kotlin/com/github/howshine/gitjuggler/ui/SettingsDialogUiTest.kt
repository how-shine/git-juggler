package com.github.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.howshine.gitjuggler.AppInfo
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.i18n.ZhStrings
import com.github.howshine.gitjuggler.model.Preferences
import com.github.howshine.gitjuggler.ui.theme.GitJugglerTheme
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
            onNodeWithText(ZhStrings.settings.openRepo).performScrollTo().assertIsDisplayed()
            onNodeWithText(ZhStrings.settings.openLicense).performScrollTo().assertIsDisplayed()
        }
}
