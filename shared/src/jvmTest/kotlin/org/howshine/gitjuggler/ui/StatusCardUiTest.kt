package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.RepoStatus
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import org.howshine.gitjuggler.util.RepoError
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
                            expectedSource = ExpectedIdentitySource.BRANCH_RULE,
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
            onAllNodesWithText("Work User <work@test>").assertCountEquals(2)
            onNodeWithText(ZhStrings.expectedFromBranchRule("main", "Work")).assertIsDisplayed()
            onNodeWithText(ZhStrings.detail.identityMatches).assertIsDisplayed()
            onNodeWithText(ZhStrings.detail.managedHint).assertIsDisplayed()
            onNodeWithText("查看配置层级").assertDoesNotExist()
            onNodeWithText(ZhStrings.common.copyDiagnostics).assertIsDisplayed()
        }

    @Test
    fun showsNameAndEmailMismatchBadges() =
        runComposeUiTest {
            var current by mutableStateOf(status.copy(actualName = "Other User"))
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        StatusCard(
                            status = current,
                            onRepair = {},
                            onDiagnostics = {},
                            onPreviewPush = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.detail.nameMismatchBadge).assertIsDisplayed()
            current = current.copy(actualName = "Work User", actualEmail = "other@test")
            waitForIdle()
            onNodeWithText(ZhStrings.detail.emailMismatch).assertIsDisplayed()
        }

    @Test
    fun showsFallbackIdentitySource() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        StatusCard(
                            status = status,
                            expectedSource = ExpectedIdentitySource.FALLBACK,
                            onRepair = {},
                            onDiagnostics = {},
                            onPreviewPush = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.expectedFromFallback("Work")).assertIsDisplayed()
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
    fun detachedHeadExplainsIdentityIsNotSwitched() =
        runComposeUiTest {
            val detachedStatus =
                status.copy(
                    currentBranch = null,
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
                            status = detachedStatus,
                            onRepair = {},
                            onDiagnostics = {},
                            onPreviewPush = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.status.detachedHead).assertIsDisplayed()
            onNodeWithText(ZhStrings.detail.expectedDetachedHead).assertIsDisplayed()
        }

    @Test
    fun invalidRepoHidesIdentityRowsAndRepair() =
        runComposeUiTest {
            val invalidStatus = status.copy(valid = false, error = RepoError.InvalidRepo)
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        StatusCard(
                            status = invalidStatus,
                            onRepair = {},
                            onDiagnostics = {},
                            onPreviewPush = {},
                        )
                    }
                }
            }

            onAllNodesWithText(ZhStrings.repoError(RepoError.InvalidRepo)).assertCountEquals(2)
            onNodeWithText(ZhStrings.detail.expected).assertDoesNotExist()
            onNodeWithText(ZhStrings.detail.actual).assertDoesNotExist()
            onNodeWithText(ZhStrings.common.repair).assertDoesNotExist()
        }

    @Test
    fun driftShowsRepairAndEmailMismatchBadge() =
        runComposeUiTest {
            val driftStatus = status.copy(actualEmail = "other@test")
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        StatusCard(
                            status = driftStatus,
                            onRepair = {},
                            onDiagnostics = {},
                            onPreviewPush = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.detail.emailMismatch).assertIsDisplayed()
            onNodeWithText(ZhStrings.common.repair).assertIsDisplayed()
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
