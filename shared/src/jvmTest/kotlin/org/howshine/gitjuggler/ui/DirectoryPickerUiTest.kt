package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.ui.theme.GitJugglerTheme
import org.howshine.gitjuggler.util.DirectoryBrowserProvider
import org.howshine.gitjuggler.util.DirectoryEntry
import org.howshine.gitjuggler.util.DirectoryError
import org.howshine.gitjuggler.util.DirectorySnapshot
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DirectoryPickerUiTest {
    private val snapshots =
        mapOf(
            "/" to
                DirectorySnapshot(
                    path = "/",
                    parentPath = null,
                    entries =
                        listOf(
                            DirectoryEntry(".hidden", "/.hidden", isGitRepo = false),
                            DirectoryEntry("empty", "/empty", isGitRepo = false),
                            DirectoryEntry("repo", "/repo", isGitRepo = true),
                            DirectoryEntry("work", "/work", isGitRepo = true),
                        ),
                ),
            "/repo" to
                DirectorySnapshot(
                    path = "/repo",
                    parentPath = "/",
                    entries = listOf(DirectoryEntry("src", "/repo/src", isGitRepo = false)),
                    isGitRepo = true,
                ),
            "/repo/src" to DirectorySnapshot("/repo/src", "/repo"),
            "/empty" to DirectorySnapshot("/empty", "/"),
            "/.hidden" to DirectorySnapshot("/.hidden", "/"),
            "/work" to DirectorySnapshot("/work", "/", isGitRepo = true),
            "/home/user" to
                DirectorySnapshot(
                    path = "/home/user",
                    parentPath = "/home",
                    entries = listOf(DirectoryEntry("projects", "/home/user/projects", isGitRepo = false)),
                ),
        )

    private val fakeBrowser =
        object : DirectoryBrowserProvider {
            override fun homePath(): String = "/home/user"

            override fun rootPaths(): List<String> = listOf("/")

            override fun resolvePath(
                input: String,
                basePath: String?,
            ): String? {
                val raw = input.trim()
                if (raw.isEmpty()) return null
                if (raw == "~") return "/home/user"
                if (raw.startsWith("/")) return raw
                return listOfNotNull(basePath, raw).joinToString("/")
            }

            override fun isDirectory(path: String): Boolean = snapshots.containsKey(path)

            override fun parentPath(path: String): String? {
                val trimmed = path.trimEnd('/')
                if (trimmed.isEmpty()) return null
                val index = trimmed.lastIndexOf('/')
                return if (index <= 0) "/" else trimmed.substring(0, index)
            }

            override fun read(
                path: String,
                includeHidden: Boolean,
            ): DirectorySnapshot {
                val base =
                    snapshots[path] ?: return DirectorySnapshot(
                        path,
                        parentPath = "/",
                        error = DirectoryError.NOT_FOUND,
                    )
                return base.copy(
                    entries =
                        base.entries.filter { entry ->
                            includeHidden || !entry.name.startsWith(".")
                        },
                )
            }
        }

    @Test
    fun selectsGitRepoFolderDirectly() =
        runComposeUiTest {
            var selected: String? = null
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        DirectoryPickerDialog(
                            title = ZhStrings.addProject.pickerTitle,
                            initialPath = "/",
                            onDismiss = {},
                            onSelect = { selected = it },
                            browser = fakeBrowser,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("repo").fetchSemanticsNodes().isNotEmpty()
            }
            onAllNodesWithText(ZhStrings.directoryPicker.gitRepo).assertCountEquals(2)
            onNodeWithText(ZhStrings.directoryPicker.notRepoHint).assertIsDisplayed()
            onNodeWithText(ZhStrings.directoryPicker.chooseCurrent).assertIsNotEnabled()

            onNodeWithText("repo").performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.directoryPicker.selectedRepo)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            onNodeWithText(ZhStrings.directoryPicker.selectedRepo).assertIsDisplayed()
            onNodeWithText("repo").performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.directoryPicker.notRepoHint)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            onNodeWithText(ZhStrings.directoryPicker.chooseCurrent).assertIsNotEnabled()
            onNodeWithText("repo").performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.directoryPicker.selectedRepo)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            onNodeWithText(ZhStrings.directoryPicker.chooseCurrent).performClick()
            assertEquals("/repo", selected)
        }

    @Test
    fun doubleClickOpensFolderAndChoosesCurrentDirectory() =
        runComposeUiTest {
            var selected: String? = null
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        DirectoryPickerDialog(
                            title = ZhStrings.addProject.pickerTitle,
                            initialPath = "/",
                            onDismiss = {},
                            onSelect = { selected = it },
                            browser = fakeBrowser,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("repo").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("repo").performMouseInput { doubleClick() }
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("src").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText(ZhStrings.directoryPicker.isRepoHint).assertIsDisplayed()
            onNodeWithText(ZhStrings.directoryPicker.chooseCurrent).performClick()
            assertEquals("/repo", selected)
        }

    @Test
    fun addressBarNavigatesToTypedPath() =
        runComposeUiTest {
            var selected: String? = null
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        DirectoryPickerDialog(
                            title = ZhStrings.addProject.pickerTitle,
                            initialPath = "/",
                            onDismiss = {},
                            onSelect = { selected = it },
                            browser = fakeBrowser,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("work").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithTag(DIRECTORY_PATH_FIELD_TAG).performTextReplacement("/work")
            onNodeWithText(ZhStrings.directoryPicker.go).performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("work").fetchSemanticsNodes().isEmpty() &&
                    onAllNodesWithText(ZhStrings.directoryPicker.emptyFolder).fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText(ZhStrings.directoryPicker.chooseCurrent).performClick()
            assertEquals("/work", selected)
        }

    @Test
    fun togglesHiddenFolders() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        DirectoryPickerDialog(
                            title = ZhStrings.addProject.pickerTitle,
                            initialPath = "/",
                            onDismiss = {},
                            onSelect = {},
                            browser = fakeBrowser,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("repo").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText(".hidden").assertDoesNotExist()
            onNodeWithText(ZhStrings.directoryPicker.showHidden).performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(".hidden").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText(".hidden").assertIsDisplayed()
            onNodeWithText(".hidden").performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.directoryPicker.selectedNotRepo)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            onNodeWithText(ZhStrings.directoryPicker.showHidden).performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(".hidden").fetchSemanticsNodes().isEmpty() &&
                    onAllNodesWithText(ZhStrings.directoryPicker.notRepoHint)
                        .fetchSemanticsNodes()
                        .isNotEmpty()
            }
            onNodeWithText(ZhStrings.directoryPicker.chooseCurrent).assertIsNotEnabled()
        }

    @Test
    fun keyboardNavigatesOpensParentAndSelects() =
        runComposeUiTest {
            var selected: String? = null
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        DirectoryPickerDialog(
                            title = ZhStrings.addProject.pickerTitle,
                            initialPath = "/",
                            onDismiss = {},
                            onSelect = { selected = it },
                            browser = fakeBrowser,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("repo").fetchSemanticsNodes().isNotEmpty()
            }
            val root = onNodeWithTag(DIRECTORY_PICKER_TAG)
            root.performKeyInput {
                pressKey(Key.DirectionDown)
                pressKey(Key.DirectionDown)
            }
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.directoryPicker.selectedRepo)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            root.performKeyInput { pressKey(Key.Enter) }
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("src").fetchSemanticsNodes().isNotEmpty()
            }
            root.performKeyInput { pressKey(Key.Backspace) }
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("repo").fetchSemanticsNodes().isNotEmpty() &&
                    onAllNodesWithText("src").fetchSemanticsNodes().isEmpty()
            }
            root.performKeyInput {
                pressKey(Key.DirectionDown)
                pressKey(Key.DirectionDown)
            }
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.directoryPicker.selectedRepo)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            root.performKeyInput { pressKey(Key.Spacebar) }
            assertEquals("/repo", selected)
        }

    @Test
    fun keyboardActivatesFocusedButtonInsteadOfPickerShortcut() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        DirectoryPickerDialog(
                            title = ZhStrings.addProject.pickerTitle,
                            initialPath = "/",
                            onDismiss = {},
                            onSelect = {},
                            browser = fakeBrowser,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("repo").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText(ZhStrings.directoryPicker.showHidden)
                .requestFocus()
                .performKeyInput { pressKey(Key.Spacebar) }
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(".hidden").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText(".hidden").assertIsDisplayed()
        }

    @Test
    fun keyboardSelectionScrollsIntoView() =
        runComposeUiTest {
            val names = (0 until 30).map { index -> "folder-${index.toString().padStart(2, '0')}" }
            val entries =
                names.map { name ->
                    DirectoryEntry(name = name, path = "/many/$name", isGitRepo = false)
                }
            val snapshot = DirectorySnapshot("/many", parentPath = null, entries = entries, isGitRepo = false)
            val provider =
                object : DirectoryBrowserProvider {
                    override fun homePath(): String = "/many"

                    override fun rootPaths(): List<String> = listOf("/many")

                    override fun resolvePath(
                        input: String,
                        basePath: String?,
                    ): String = input.trim()

                    override fun isDirectory(path: String): Boolean = path == "/many"

                    override fun parentPath(path: String): String? = null

                    override fun read(
                        path: String,
                        includeHidden: Boolean,
                    ): DirectorySnapshot = snapshot
                }
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        DirectoryPickerDialog(
                            title = ZhStrings.addProject.pickerTitle,
                            initialPath = "/many",
                            onDismiss = {},
                            onSelect = {},
                            browser = provider,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("folder-00").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("folder-25").assertDoesNotExist()
            onNodeWithTag(DIRECTORY_PICKER_TAG).performKeyInput {
                repeat(26) { pressKey(Key.DirectionDown) }
            }
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("folder-25").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("folder-25").assertIsDisplayed()
        }

    @Test
    fun showsNotFoundErrorForTypedMissingPath() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        DirectoryPickerDialog(
                            title = ZhStrings.addProject.pickerTitle,
                            initialPath = "/",
                            onDismiss = {},
                            onSelect = {},
                            browser = fakeBrowser,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("repo").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithTag(DIRECTORY_PATH_FIELD_TAG).performTextReplacement("/missing")
            onNodeWithText(ZhStrings.directoryPicker.go).performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText(ZhStrings.directoryPicker.notFound)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            onNodeWithText(ZhStrings.directoryPicker.notFound).assertIsDisplayed()
            onNodeWithText(ZhStrings.directoryPicker.chooseCurrent).assertIsNotEnabled()
        }

    @Test
    fun missingInitialPathFallsBackToNearestExistingParent() =
        runComposeUiTest {
            var selected: String? = null
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalStrings provides ZhStrings) {
                        DirectoryPickerDialog(
                            title = ZhStrings.addProject.pickerTitle,
                            initialPath = "/repo/missing/deeper",
                            onDismiss = {},
                            onSelect = { selected = it },
                            browser = fakeBrowser,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("src").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText(ZhStrings.directoryPicker.isRepoHint).assertIsDisplayed()
            onNodeWithText(ZhStrings.directoryPicker.chooseCurrent).performClick()
            assertEquals("/repo", selected)
        }
}
