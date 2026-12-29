package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.BranchRule
import org.howshine.gitjuggler.model.Identity
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test
import kotlin.test.assertTrue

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

    @Test
    fun disabledOnlyIdentitiesShowHintAndDisableSave() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        RuleDialog(
                            repoPath = "/nonexistent/git-juggler-ui-test",
                            existingRule = null,
                            usedBranches = emptyList(),
                            identities = listOf(existingIdentity.copy(enable = false)),
                            onCreateIdentity = { null },
                            onDismiss = {},
                            onSave = { _, _ -> },
                            onDelete = null,
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.ruleDialog.noIdentities).assertIsDisplayed()
            onNodeWithText(ZhStrings.common.save).assertIsNotEnabled()
        }

    @Test
    fun existingRuleShowsDeleteAction() =
        runComposeUiTest {
            var deleted = false
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        RuleDialog(
                            repoPath = "/nonexistent/git-juggler-ui-test",
                            existingRule =
                                BranchRule(
                                    id = "rule",
                                    branchName = "feature/demo",
                                    identityId = existingIdentity.id,
                                ),
                            usedBranches = listOf("feature/demo"),
                            identities = listOf(existingIdentity),
                            onCreateIdentity = { null },
                            onDismiss = {},
                            onSave = { _, _ -> },
                            onDelete = { deleted = true },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.ruleDialog.deleteRule).performClick()
            assertTrue(deleted)
        }
}
