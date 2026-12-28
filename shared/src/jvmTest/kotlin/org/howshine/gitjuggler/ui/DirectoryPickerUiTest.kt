package org.howshine.gitjuggler.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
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
                            DirectoryEntry("empty", "/empty", isGitRepo = false),
                            DirectoryEntry("repo", "/repo", isGitRepo = true),
                            DirectoryEntry("work", "/work", isGitRepo = false),
                        ),
                ),
            "/repo" to
                DirectorySnapshot(
                    path = "/repo",
                    parentPath = "/",
                    entries = listOf(DirectoryEntry("src", "/repo/src", isGitRepo = false)),
                ),
            "/repo/src" to DirectorySnapshot("/repo/src", "/repo"),
            "/empty" to DirectorySnapshot("/empty", "/"),
            "/work" to DirectorySnapshot("/work", "/"),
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

            override fun read(path: String): DirectorySnapshot = snapshots[path] ?: DirectorySnapshot(path, parentPath = "/", error = DirectoryError.NOT_FOUND)
        }

    @Test
    fun navigatesFoldersAndSelectsCurrentDirectory() =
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
            onNodeWithText(ZhStrings.directoryPicker.gitRepo).assertIsDisplayed()
            onNodeWithText("empty").assertIsDisplayed()

            onNodeWithText("repo").performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodesWithText("src").fetchSemanticsNodes().isNotEmpty()
            }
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
}
