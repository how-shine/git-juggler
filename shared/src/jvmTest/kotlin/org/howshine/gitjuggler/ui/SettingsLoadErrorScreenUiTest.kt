package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SettingsLoadErrorScreenUiTest {
    @Test
    fun rendersLoadErrorAndInvokesActions() =
        runComposeUiTest {
            var retried = 0
            var reset = 0
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        SettingsLoadErrorScreen(
                            loadError = "broken json",
                            strings = ZhStrings,
                            onRetry = { retried++ },
                            onReset = { reset++ },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.app.loadFailedTitle).assertIsDisplayed()
            onNodeWithText(ZhStrings.loadFailedBody("broken json")).assertIsDisplayed()
            onNodeWithText(ZhStrings.app.resetHint).assertIsDisplayed()

            onNodeWithText(ZhStrings.common.retry).performClick()
            onNodeWithText(ZhStrings.app.resetButton).performClick()
            assertEquals(1, retried)
            assertEquals(1, reset)
        }
}
