package com.github.howshine.gitjuggler.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsCompatibilityTest {
    @Test
    fun legacyRemovedFieldsAreIgnored() {
        val legacy =
            """
            {
              "schemaVersion": 1,
              "identities": [
                {
                  "id": "work",
                  "name": "Work",
                  "userName": "Work User",
                  "userEmail": "work@test",
                  "enable": true
                }
              ],
              "projectBindings": [
                {
                  "repoPath": "/repo",
                  "branches": [
                    { "id": "r1", "branchName": "master", "identityId": "work" }
                  ],
                  "guardMode": "BLOCK",
                  "identityMode": "INCLUDE_IF",
                  "fallbackIdentityId": "work",
                  "remoteRules": [
                    { "id": "rr1", "urlPattern": "git@github.com:org/**", "identityId": "work" }
                  ]
                }
              ],
              "preferences": {
                "theme": "dark",
                "language": "en",
                "syncOnLaunch": false,
                "autoRefresh": false
              }
            }
            """.trimIndent()

        val settings = Json { ignoreUnknownKeys = true }.decodeFromString<Settings>(legacy)

        assertEquals("dark", settings.preferences.theme)
        assertEquals("en", settings.preferences.language)
        val binding = settings.projectBindings.single()
        assertEquals("/repo", binding.repoPath)
        assertEquals("work", binding.fallbackIdentityId)
        assertEquals(1, binding.branches.size)
    }
}
