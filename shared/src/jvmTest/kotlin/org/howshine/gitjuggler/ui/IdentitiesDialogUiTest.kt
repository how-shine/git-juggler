package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.BranchRule
import org.howshine.gitjuggler.model.Identity
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class IdentitiesDialogUiTest {
    private val identity =
        Identity(
            id = "work",
            name = "Work",
            userName = "panxc",
            userEmail = "panxc@test",
        )
    private val binding =
        ProjectBinding(
            repoPath = "/repo",
            branches = listOf(BranchRule(id = "rule", branchName = "main", identityId = "work")),
            fallbackIdentityId = "work",
        )

    @Test
    fun deleteUsedIdentityShowsUsageConfirmAndRemovesIt() =
        runComposeUiTest {
            val updates = mutableListOf<List<Identity>>()
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        IdentitiesDialog(
                            identities = listOf(identity),
                            bindings = listOf(binding),
                            onUpdate = { updated ->
                                updates += updated
                                null
                            },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithContentDescription(ZhStrings.common.delete).performClick()
            onNodeWithText(ZhStrings.identityDeleteConfirm("Work", 1, 1)).assertIsDisplayed()
            onNodeWithText("/repo").assertIsDisplayed()
            onNodeWithText("· ${ZhStrings.identityBranchUsage("main")}").assertIsDisplayed()
            onNodeWithText("· ${ZhStrings.detail.fallbackIdentity}").assertIsDisplayed()
            onNodeWithText(ZhStrings.common.delete).performClick()
            waitUntil(timeoutMillis = 5_000) { updates.isNotEmpty() }
            assertTrue(updates.first().isEmpty())
        }

    @Test
    fun usageDetailsDialogListsProjectsBranchesAndFallback() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        IdentitiesDialog(
                            identities = listOf(identity),
                            bindings = listOf(binding),
                            onUpdate = { null },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.identityDialog.viewDetails).performClick()
            onNodeWithText(ZhStrings.identityUsageTitle("Work")).assertIsDisplayed()
            onNodeWithText("repo").assertIsDisplayed()
            onNodeWithText("/repo").assertIsDisplayed()
            onNodeWithText("· ${ZhStrings.identityBranchUsage("main")}").assertIsDisplayed()
            onNodeWithText("· ${ZhStrings.detail.fallbackIdentity}").assertIsDisplayed()
        }

    @Test
    fun unusedIdentityHasNoUsageDetailsLink() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        IdentitiesDialog(
                            identities = listOf(identity),
                            bindings = emptyList(),
                            onUpdate = { null },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.identityDialog.unused).assertIsDisplayed()
            onNodeWithText(ZhStrings.identityDialog.viewDetails).assertDoesNotExist()
        }

    @Test
    fun disablingUsedIdentityRequiresConfirmation() =
        runComposeUiTest {
            val updates = mutableListOf<List<Identity>>()
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        IdentitiesDialog(
                            identities = listOf(identity),
                            bindings = listOf(binding),
                            onUpdate = { updated ->
                                updates += updated
                                null
                            },
                            onDismiss = {},
                        )
                    }
                }
            }

            onAllNodes(isToggleable())[0].performClick()
            onNodeWithText(ZhStrings.identityDisableConfirm("Work", 1, 1)).assertIsDisplayed()
            onNodeWithText(ZhStrings.common.disable).performClick()
            waitUntil(timeoutMillis = 5_000) { updates.isNotEmpty() }
            assertEquals(false, updates.first().single().enable)
        }
}
