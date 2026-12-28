package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.ConfigScope
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.Identity
import org.howshine.gitjuggler.model.IdentityLayer
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.RepoStatus
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class StatusCardUiTest {
    private val layers =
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
    private val status =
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
            managedByJuggler = true,
            guardMode = GuardMode.OFF,
            hasRules = true,
            hooksOk = true,
        )

    @Test
    fun showsEffectiveSourceAndOriginWithoutLayerExpander() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        StatusCard(
                            status = status,
                            onRepair = {},
                            onDiagnostics = {},
                            onPreviewPush = {},
                        )
                    }
                }
            }

            onNodeWithText(
                ZhStrings.scopeBadge(ConfigScope.LOCAL, managed = true, mixed = false),
            ).assertIsDisplayed()
            onNodeWithText("/repo/.git/config").assertIsDisplayed()
            onNodeWithText("查看配置层级").assertDoesNotExist()
            onNodeWithText(ZhStrings.common.copyDiagnostics).assertIsDisplayed()
        }

    @Test
    fun noRuleStatusDescribesExistingIdentityInsteadOfGlobalOnly() =
        runComposeUiTest {
            val noRuleStatus =
                status.copy(
                    expectedIdentity = null,
                    actualName = "Manual User",
                    actualEmail = "manual@test",
                    managedByJuggler = false,
                    hasRules = false,
                )
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        StatusCard(
                            status = noRuleStatus,
                            onRepair = {},
                            onDiagnostics = {},
                            onPreviewPush = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.status.noRule).assertIsDisplayed()
            onNodeWithText(ZhStrings.detail.expectedNoRule).assertIsDisplayed()
            onNodeWithText(ZhStrings.detail.hooksNotEnabled).assertIsDisplayed()
            onNodeWithText(
                ZhStrings.scopeBadge(ConfigScope.LOCAL, managed = false, mixed = false),
            ).assertIsDisplayed()
        }

    @Test
    fun diagnosticsStillContainsAllIdentityLayers() {
        val text = buildDiagnosticsText(ProjectBinding(repoPath = "/repo"), status, ZhStrings)
        assertTrue(text.contains(ZhStrings.diagnostics.identityLayers))
        assertTrue(text.contains(ZhStrings.scopeLabel(ConfigScope.GLOBAL)))
        assertTrue(text.contains(ZhStrings.scopeLabel(ConfigScope.LOCAL)))
        assertTrue(text.contains(ZhStrings.diagnostics.effectiveName))
        assertTrue(text.contains(ZhStrings.diagnostics.effectiveEmail))
    }
}
