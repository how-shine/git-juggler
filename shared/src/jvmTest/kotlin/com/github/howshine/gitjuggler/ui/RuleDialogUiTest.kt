package com.github.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.i18n.ZhStrings
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class RuleDialogUiTest {
    private val existingIdentity =
        Identity(
            id = "work",
            name = "Work",
            userName = "Work User",
            userEmail = "work@test",
        )

    @Test
    fun emptyIdentitiesOffersCreateIdentityForm() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        RuleDialog(
                            repoPath = "/nonexistent/git-juggler-ui-test",
                            existingRule = null,
                            usedBranches = emptyList(),
                            identities = emptyList(),
                            onCreateIdentity = { null },
                            onDismiss = {},
                            onSave = { _, _ -> },
                            onDelete = null,
                        )
                    }
                }
            }

            onNodeWithText("新建身份").assertIsDisplayed().performClick()
            onNodeWithText(ZhStrings.identityDialog.displayName).assertIsDisplayed()
        }

    @Test
    fun existingIdentitiesStillOfferCreateIdentity() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        RuleDialog(
                            repoPath = "/nonexistent/git-juggler-ui-test",
                            existingRule = null,
                            usedBranches = emptyList(),
                            identities = listOf(existingIdentity),
                            onCreateIdentity = { null },
                            onDismiss = {},
                            onSave = { _, _ -> },
                            onDelete = null,
                        )
                    }
                }
            }

            onNodeWithText("新建身份").assertIsDisplayed().performClick()
            onNodeWithText(ZhStrings.identityDialog.formAddTitle).assertIsDisplayed()
        }

    @Test
    fun initialBranchIsPreselected() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        RuleDialog(
                            repoPath = "/nonexistent/git-juggler-ui-test",
                            existingRule = null,
                            initialBranch = "feature/demo",
                            usedBranches = emptyList(),
                            identities = listOf(existingIdentity),
                            onCreateIdentity = { null },
                            onDismiss = {},
                            onSave = { _, _ -> },
                            onDelete = null,
                        )
                    }
                }
            }

            onNodeWithText("feature/demo").assertIsDisplayed()
        }
}
