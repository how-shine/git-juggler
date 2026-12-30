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
import org.howshine.gitjuggler.model.PushCredential
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class PushAuthSectionUiTest {
    @Test
    fun savesHostAndUsernameFromDialog() =
        runComposeUiTest {
            var saved: PushCredential? = PushCredential("unchanged", "unchanged")
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        PushAuthSection(
                            binding = ProjectBinding(repoPath = "/repo"),
                            suggestedHost = "gitlab.com",
                            onPushCredentialChange = { saved = it },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.detail.pushUsernameTitle).assertIsDisplayed()
            onNodeWithText(ZhStrings.detail.pushUsernameSetAction).performClick()
            onAllNodes(hasSetTextAction())[1].performTextInput("gitlab-user")
            onNodeWithText(ZhStrings.common.save).performClick()
            assertEquals(PushCredential(host = "gitlab.com", username = "gitlab-user"), saved)
        }

    @Test
    fun offersCurrentCommitUsernameAsSuggestion() =
        runComposeUiTest {
            var saved: PushCredential? = PushCredential("unchanged", "unchanged")
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        PushAuthSection(
                            binding = ProjectBinding(repoPath = "/repo"),
                            suggestedHost = "github.com",
                            commitUserName = "local-user",
                            onPushCredentialChange = { saved = it },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.detail.pushUsernameSetAction).performClick()
            onNodeWithText(ZhStrings.pushUsernameUseCommitUser("local-user")).performClick()
            onNodeWithText(ZhStrings.common.save).performClick()
            assertEquals(PushCredential(host = "github.com", username = "local-user"), saved)
        }

    @Test
    fun doesNotSuggestCommitUsernameContainingSpaces() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        PushAuthSection(
                            binding = ProjectBinding(repoPath = "/repo"),
                            suggestedHost = "github.com",
                            commitUserName = "Real Name",
                            onPushCredentialChange = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.detail.pushUsernameSetAction).performClick()
            onNodeWithText(ZhStrings.pushUsernameUseCommitUser("Real Name")).assertDoesNotExist()
        }

    @Test
    fun validatesInvalidHostAndUsername() =
        runComposeUiTest {
            var saved: PushCredential? = PushCredential("unchanged", "unchanged")
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        PushAuthSection(
                            binding = ProjectBinding(repoPath = "/repo"),
                            onPushCredentialChange = { saved = it },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.detail.pushUsernameSetAction).performClick()
            val fields = onAllNodes(hasSetTextAction())
            fields[0].performTextInput("https://gitlab.com/group")
            fields[1].performTextInput("bad name")
            onNodeWithText(ZhStrings.common.save).performClick()
            onNodeWithText(ZhStrings.detail.pushHostValidationError).assertIsDisplayed()
            onNodeWithText(ZhStrings.detail.pushUsernameValidationError).assertIsDisplayed()
            assertEquals(PushCredential("unchanged", "unchanged"), saved)
        }

    @Test
    fun clearsExistingPushCredential() =
        runComposeUiTest {
            var saved: PushCredential? = PushCredential("unchanged", "unchanged")
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        PushAuthSection(
                            binding =
                                ProjectBinding(
                                    repoPath = "/repo",
                                    pushCredential = PushCredential(host = "gitlab.com", username = "gitlab-user"),
                                ),
                            onPushCredentialChange = { saved = it },
                        )
                    }
                }
            }

            onNodeWithText("gitlab-user · gitlab.com").assertIsDisplayed()
            onNodeWithText(ZhStrings.detail.pushUsernameEditAction).performClick()
            onNodeWithText(ZhStrings.common.clear).performClick()
            assertNull(saved)
        }
}
