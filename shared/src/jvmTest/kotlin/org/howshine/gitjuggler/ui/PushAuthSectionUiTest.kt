package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class PushAuthSectionUiTest {
    @Test
    fun savesGithubUsernameFromDialog() =
        runComposeUiTest {
            var saved: String? = "unchanged"
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        PushAuthSection(
                            binding = ProjectBinding(repoPath = "/repo"),
                            onGithubUsernameChange = { saved = it },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.detail.githubUsernameTitle).assertIsDisplayed()
            onNodeWithText(ZhStrings.detail.githubUsernameSetAction).performClick()
            onNode(hasSetTextAction()).performTextInput("how-shine")
            onNodeWithText(ZhStrings.common.save).performClick()
            assertEquals("how-shine", saved)
        }

    @Test
    fun validatesInvalidGithubUsername() =
        runComposeUiTest {
            var saved: String? = "unchanged"
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        PushAuthSection(
                            binding = ProjectBinding(repoPath = "/repo"),
                            onGithubUsernameChange = { saved = it },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.detail.githubUsernameSetAction).performClick()
            onNode(hasSetTextAction()).performTextInput("bad name")
            onNodeWithText(ZhStrings.common.save).performClick()
            onNodeWithText(ZhStrings.detail.githubUsernameValidationError).assertIsDisplayed()
            assertEquals("unchanged", saved)
        }

    @Test
    fun clearsExistingGithubUsername() =
        runComposeUiTest {
            var saved: String? = "unchanged"
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        PushAuthSection(
                            binding = ProjectBinding(repoPath = "/repo", githubUsername = "how-shine"),
                            onGithubUsernameChange = { saved = it },
                        )
                    }
                }
            }

            onNodeWithText("how-shine").assertIsDisplayed()
            onNodeWithText(ZhStrings.detail.githubUsernameEditAction).performClick()
            onNodeWithText(ZhStrings.common.clear).performClick()
            assertNull(saved)
        }
}
