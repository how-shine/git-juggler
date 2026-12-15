package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.BranchRule
import com.github.howshine.gitjuggler.model.Identity
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RemoteUrlRule
import com.github.howshine.gitjuggler.model.Settings
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsImportExportTest {
    private fun sampleSettings() =
        Settings(
            identities =
                listOf(
                    Identity(id = "work", name = "工作", userName = "Work User", userEmail = "work@test"),
                ),
            projectBindings =
                listOf(
                    ProjectBinding(
                        repoPath = "/tmp/repo",
                        branches = listOf(BranchRule(id = "r1", branchName = "master", identityId = "work")),
                        fallbackIdentityId = "work",
                        remoteRules =
                            listOf(
                                RemoteUrlRule(id = "rr1", urlPattern = "git@github.com:org/**", identityId = "work"),
                            ),
                    ),
                ),
        )

    @Test
    fun roundTripExportImport() =
        runBlocking<Unit> {
            val dir = Files.createTempDirectory("gj-export").toFile()
            val file = dir.resolve("settings.json")
            try {
                val settings = sampleSettings()
                exportAndExpectSuccess(settings, file.absolutePath)

                val result = DotGitJugglerDirectoryUtils.importSettings(file.absolutePath)

                assertNull(result.error)
                assertEquals(settings, result.settings)
            } finally {
                dir.deleteRecursively()
            }
        }

    @Test
    fun rejectsUnsupportedSchemaVersion() =
        runBlocking<Unit> {
            val dir = Files.createTempDirectory("gj-export").toFile()
            val file = dir.resolve("settings.json")
            try {
                exportAndExpectSuccess(Settings(schemaVersion = 2), file.absolutePath)

                val result = DotGitJugglerDirectoryUtils.importSettings(file.absolutePath)

                val error = assertIs<ImportError.UnsupportedVersion>(result.error)
                assertEquals(2, error.version)
            } finally {
                dir.deleteRecursively()
            }
        }

    @Test
    fun rejectsDuplicateProjectAndIdentity() =
        runBlocking<Unit> {
            val dir = Files.createTempDirectory("gj-export").toFile()
            val duplicateProjectFile = dir.resolve("dup-project.json")
            val duplicateIdentityFile = dir.resolve("dup-identity.json")
            try {
                val duplicateProject =
                    Settings(
                        projectBindings =
                            listOf(
                                ProjectBinding(repoPath = "/tmp/a"),
                                ProjectBinding(repoPath = "/tmp/a"),
                            ),
                    )
                exportAndExpectSuccess(duplicateProject, duplicateProjectFile.absolutePath)
                assertIs<ImportError.DuplicateProject>(
                    DotGitJugglerDirectoryUtils.importSettings(duplicateProjectFile.absolutePath).error,
                )

                val identity = Identity(id = "dup", name = "A", userName = "A", userEmail = "a@test")
                exportAndExpectSuccess(
                    Settings(identities = listOf(identity, identity.copy(userEmail = "b@test"))),
                    duplicateIdentityFile.absolutePath,
                )
                assertIs<ImportError.DuplicateIdentity>(
                    DotGitJugglerDirectoryUtils.importSettings(duplicateIdentityFile.absolutePath).error,
                )
            } finally {
                dir.deleteRecursively()
            }
        }

    @Test
    fun rejectsInvalidJsonMissingFileAndBlankFields() =
        runBlocking<Unit> {
            val dir = Files.createTempDirectory("gj-export").toFile()
            val invalidJson = dir.resolve("bad.json")
            val blankFields = dir.resolve("blank.json")
            try {
                Files.writeString(invalidJson.toPath(), "{ not json")
                assertIs<ImportError.InvalidJson>(
                    DotGitJugglerDirectoryUtils.importSettings(invalidJson.absolutePath).error,
                )

                assertIs<ImportError.Unreadable>(
                    DotGitJugglerDirectoryUtils.importSettings(dir.resolve("missing.json").absolutePath).error,
                )

                val blankIdentity =
                    Settings(
                        identities = listOf(Identity(id = "x", name = " ", userName = "X", userEmail = "x@test")),
                    )
                exportAndExpectSuccess(blankIdentity, blankFields.absolutePath)
                assertIs<ImportError.InvalidContent>(
                    DotGitJugglerDirectoryUtils.importSettings(blankFields.absolutePath).error,
                )
            } finally {
                dir.deleteRecursively()
            }
        }

    private suspend fun exportAndExpectSuccess(
        settings: Settings,
        path: String,
    ) {
        val result = DotGitJugglerDirectoryUtils.exportSettings(settings, path)
        assertTrue(result.isSuccess, "导出失败: ${result.exceptionOrNull()?.message}")
    }
}
