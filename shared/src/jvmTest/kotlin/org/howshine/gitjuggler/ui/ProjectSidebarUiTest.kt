package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.RepoStatus
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test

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
