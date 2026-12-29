package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test
import kotlin.test.assertFalse

@OptIn(ExperimentalTestApi::class)
class IdentityFormUiTest {
    @Test
    fun emptyFieldsShowValidationError() =
        runComposeUiTest {
            var saved = false
            var dismissed = false
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        IdentityForm(
                            identity = null,
                            onDismiss = { dismissed = true },
                            onSave = {
                                saved = true
                                null
                            },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.common.save).performClick()
            onNodeWithText(ZhStrings.identityDialog.validationError).assertIsDisplayed()
            assertFalse(saved)
            assertFalse(dismissed)
        }

    @Test
    fun saveFailureKeepsFormOpenAndPreservesInput() =
        runComposeUiTest {
            var dismissed = false
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        IdentityForm(
                            identity = null,
                            onDismiss = { dismissed = true },
                            onSave = { "保存失败" },
                        )
                    }
                }
            }

            val fields = onAllNodes(hasSetTextAction())
            fields[0].performTextInput("Work")
            fields[1].performTextInput("panxc")
            fields[2].performTextInput("panxc@test")
            onNodeWithText(ZhStrings.common.save).performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("保存失败").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("保存失败").assertIsDisplayed()
            onNodeWithText(ZhStrings.identityDialog.formAddTitle).assertIsDisplayed()
            onAllNodes(hasSetTextAction())[1].assertTextContains("panxc")
            assertFalse(dismissed)
        }
}
