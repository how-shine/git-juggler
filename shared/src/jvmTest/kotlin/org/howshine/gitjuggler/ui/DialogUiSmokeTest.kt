package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import org.howshine.gitjuggler.util.RepoPathUtils
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DialogUiSmokeTest {
    @Test
    fun addProjectDialogRendersPathField() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        AddProjectDialog(
                            existingPaths = emptyList(),
                            onDismiss = {},
                            onConfirm = { null },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.addProject.addTitle).assertIsDisplayed()
            onNodeWithText(ZhStrings.addProject.pathLabel).assertIsDisplayed()
            onNodeWithText(ZhStrings.addProject.pickFolder).assertIsDisplayed()
        }

    @Test
    fun addProjectDialogRequiresPath() =
        runComposeUiTest {
            var confirmed = false
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        AddProjectDialog(
                            existingPaths = emptyList(),
                            onDismiss = {},
                            onConfirm = {
                                confirmed = true
                                null
                            },
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.addProject.confirmAdd).performClick()
            onNodeWithText(ZhStrings.addProject.pathRequired).assertIsDisplayed()
            assertFalse(confirmed)
        }

    @Test
    fun addProjectDialogLocatesRepositoryRootFromSubdirectory() =
        runComposeUiTest {
            val repo = Files.createTempDirectory("gj-add-project").toFile()
            try {
                File(repo, ".git").mkdirs()
                val subdir = File(repo, "packages/app").also { it.mkdirs() }
                val rootPath = RepoPathUtils.normalize(repo.absolutePath)
                var confirmedPath: String? = null
                setContent {
                    GitJugglerTheme(darkTheme = false) {
                        CompositionLocalProvider(LocalStrings provides ZhStrings) {
                            AddProjectDialog(
                                existingPaths = emptyList(),
                                onDismiss = {},
                                onConfirm = {
                                    confirmedPath = it
                                    null
                                },
                            )
                        }
                    }
                }

                onNode(hasSetTextAction()).performTextInput(subdir.absolutePath)
                onNodeWithText(ZhStrings.addProject.confirmAdd).performClick()
                onNodeWithText(ZhStrings.locatedRepoRoot(rootPath)).assertIsDisplayed()
                onNode(hasSetTextAction()).assertTextContains(rootPath)
                assertNull(confirmedPath)

                onNodeWithText(ZhStrings.addProject.confirmAdd).performClick()
                waitUntil(timeoutMillis = 5_000) { confirmedPath != null }
                assertEquals(rootPath, confirmedPath)
            } finally {
                repo.deleteRecursively()
            }
        }

    @Test
    fun addProjectDialogRejectsInvalidPath() =
        runComposeUiTest {
            var confirmed = false
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        AddProjectDialog(
                            existingPaths = emptyList(),
                            onDismiss = {},
                            onConfirm = {
                                confirmed = true
                                null
                            },
                        )
                    }
                }
            }

            onNode(hasSetTextAction()).performTextInput("/definitely/not/a/git/repo")
            onNodeWithText(ZhStrings.addProject.confirmAdd).performClick()
            onNodeWithText(ZhStrings.addProject.invalidRepo).assertIsDisplayed()
            assertFalse(confirmed)
        }

    @Test
    fun identitiesDialogOffersCreateForm() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        IdentitiesDialog(
                            identities = emptyList(),
                            bindings = emptyList(),
                            onUpdate = { null },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.identityDialog.emptyHint).assertIsDisplayed()
            onNodeWithText(ZhStrings.identityDialog.add).performClick()
            onNodeWithText(ZhStrings.identityDialog.displayName).assertIsDisplayed()
        }

    @Test
    fun startupWarningsDialogListsDetails() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        StartupWarningsDialog(
                            warnings = listOf("Project A: invalid repo", "Project B: hooks failed"),
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.app.startupSyncFailed).assertIsDisplayed()
            onNodeWithText("Project A: invalid repo").assertIsDisplayed()
            onNodeWithText("Project B: hooks failed").assertIsDisplayed()
        }

    @Test
    fun diagnosticsDialogShowsTextAndCopies() =
        runComposeUiTest {
            var copied = false
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        DiagnosticsDialog(
                            text = "Project: /repo\nBranch: main",
                            onCopy = { copied = true },
                            onDismiss = {},
                        )
                    }
                }
            }

            onNodeWithText(ZhStrings.diagnostics.title).assertIsDisplayed()
            onNodeWithText("Project: /repo\nBranch: main").assertIsDisplayed()
            onNodeWithText(ZhStrings.diagnostics.copyAll).performClick()
            assertTrue(copied)
        }
}
