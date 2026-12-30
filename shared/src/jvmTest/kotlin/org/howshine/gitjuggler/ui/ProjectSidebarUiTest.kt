package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.Identity
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.RepoStatus
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ProjectSidebarUiTest {
    @Test
    fun searchMatchesActualIdentityWhenNoRuleExists() =
        runComposeUiTest {
            val alpha = ProjectBinding(repoPath = "/projects/alpha")
            val beta = ProjectBinding(repoPath = "/projects/beta")
            val statuses =
                mapOf(
                    alpha.repoPath to
                        status(
                            repoPath = alpha.repoPath,
                            name = "Manual User",
                            email = "manual@test",
                        ),
                    beta.repoPath to
                        status(
                            repoPath = beta.repoPath,
                            name = "Other User",
                            email = "other@test",
                        ),
                )
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        ProjectSidebar(
                            bindings = listOf(alpha, beta),
                            statuses = statuses,
                            selectedPath = null,
                            onSelect = {},
                            onAddProject = {},
                            onManageIdentities = {},
                            onOpenSettings = {},
                        )
                    }
                }
            }

            onNodeWithText(
                "${ZhStrings.sidebar.actualIdentity}: Manual User · ${ZhStrings.sidebar.noRemote}",
            ).assertIsDisplayed()
            onNode(hasSetTextAction()).performTextInput("manual@test")
            onNodeWithText("alpha").assertIsDisplayed()
            onNodeWithText("beta").assertDoesNotExist()
        }

    @Test
    fun rightClickOpensContextMenuForClickedRepository() =
        runComposeUiTest {
            val alpha = ProjectBinding(repoPath = "/projects/alpha")
            val beta = ProjectBinding(repoPath = "/projects/beta")
            var selected: String? = null
            var edited: String? = null
            var removed: String? = null
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        ProjectSidebar(
                            bindings = listOf(alpha, beta),
                            statuses = emptyMap(),
                            selectedPath = null,
                            onSelect = { selected = it },
                            onAddProject = {},
                            onManageIdentities = {},
                            onOpenSettings = {},
                            onEditProjectPath = { edited = it.repoPath },
                            onRemoveProject = { removed = it.repoPath },
                        )
                    }
                }
            }

            onNodeWithText("alpha").performMouseInput { click(button = MouseButton.Secondary) }
            onNodeWithText(ZhStrings.detail.editPath).assertIsDisplayed().performClick()
            assertEquals(alpha.repoPath, selected)
            assertEquals(alpha.repoPath, edited)

            onNodeWithText("beta").performMouseInput { click(button = MouseButton.Secondary) }
            onNodeWithText(ZhStrings.detail.removeProject).assertIsDisplayed().performClick()
            assertEquals(beta.repoPath, selected)
            assertEquals(beta.repoPath, removed)
        }

    @Test
    fun emptyAndNoMatchStatesAreRendered() =
        runComposeUiTest {
            val alpha = ProjectBinding(repoPath = "/projects/alpha")
            var bindings by mutableStateOf(emptyList<ProjectBinding>())
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        ProjectSidebar(
                            bindings = bindings,
                            statuses = emptyMap(),
                            selectedPath = null,
                            onSelect = {},
                            onAddProject = {},
                            onManageIdentities = {},
                            onOpenSettings = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.sidebar.empty).assertIsDisplayed()
            bindings = listOf(alpha)
            waitForIdle()
            onNode(hasSetTextAction()).performTextInput("does-not-exist")
            onNodeWithText(ZhStrings.sidebar.noMatches).assertIsDisplayed()
            onNodeWithText("alpha").assertDoesNotExist()
        }

    @Test
    fun hidesActualIdentityWhenNameAndEmailMatchRuleIdentity() =
        runComposeUiTest {
            val project = ProjectBinding(repoPath = "/projects/gamma")
            val statuses =
                mapOf(
                    project.repoPath to
                        status(
                            repoPath = project.repoPath,
                            name = "panxc",
                            email = "panxc@test",
                        ).copy(
                            expectedIdentity =
                                Identity(
                                    id = "work",
                                    name = "Work",
                                    userName = "panxc",
                                    userEmail = "panxc@test",
                                ),
                            remoteHost = "github.com",
                            hasRules = true,
                        ),
                )
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        ProjectSidebar(
                            bindings = listOf(project),
                            statuses = statuses,
                            selectedPath = null,
                            onSelect = {},
                            onAddProject = {},
                            onManageIdentities = {},
                            onOpenSettings = {},
                        )
                    }
                }
            }

            onNodeWithText("master · Work").assertIsDisplayed()
            onNodeWithText("github.com").assertIsDisplayed()
            onNodeWithText(
                "${ZhStrings.sidebar.actualIdentity}: panxc · github.com",
            ).assertDoesNotExist()
        }

    private fun status(
        repoPath: String,
        name: String,
        email: String,
    ): RepoStatus =
        RepoStatus(
            repoPath = repoPath,
            valid = true,
            currentBranch = "master",
            remoteHost = null,
            expectedIdentity = null,
            actualName = name,
            actualEmail = email,
            postCheckoutInstalled = false,
            prePushInstalled = false,
            hookVersion = null,
            guardMode = GuardMode.OFF,
            hasRules = false,
            hooksOk = false,
        )
}
