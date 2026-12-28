package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.ConfigScope
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.Identity
import org.howshine.gitjuggler.model.IdentityLayer
import org.howshine.gitjuggler.model.RepoStatus
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class IdentityLayersUiTest {
    @Test
    fun marksEffectiveFieldsInlineAndShowsOrigins() =
        runComposeUiTest {
            val layers =
                listOf(
                    IdentityLayer(
                        scope = ConfigScope.GLOBAL,
                        name = "Global User",
                        email = "global@test",
                        origin = "/home/.gitconfig",
                    ),
                    IdentityLayer(
                        scope = ConfigScope.LOCAL,
                        name = "Work User",
                        email = "work@test",
                        origin = "/repo/.git/config",
                    ),
                )
            val status =
                RepoStatus(
                    repoPath = "/repo",
                    valid = true,
                    currentBranch = "main",
                    remoteHost = "github.com",
                    expectedIdentity =
                        Identity(id = "work", name = "Work", userName = "Work User", userEmail = "work@test"),
                    actualName = "Work User",
                    actualEmail = "work@test",
                    postCheckoutInstalled = true,
                    prePushInstalled = true,
                    hookVersion = 1,
                    identityLayers = layers,
                    guardMode = GuardMode.OFF,
                    hasRules = true,
                    hooksOk = true,
                )

            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        IdentityLayers(status)
                    }
                }
            }

            onNodeWithText(ZhStrings.detail.layersHint).assertIsDisplayed()
            onNodeWithText("/home/.gitconfig").assertIsDisplayed()
            onNodeWithText("/repo/.git/config").assertIsDisplayed()
            onNodeWithText("Work User").assertIsDisplayed()
            onNodeWithText("work@test").assertIsDisplayed()
            onAllNodesWithText(ZhStrings.detail.effective).assertCountEquals(2)
        }
}
