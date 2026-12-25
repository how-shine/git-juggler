package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.Settings
import kotlinx.serialization.decodeFromString
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsJsonToleranceTest {
    @Test
    fun unknownFieldsAreIgnored() {
        val content =
            """
            {
              "schemaVersion": 1,
              "identities": [],
              "projectBindings": [],
              "preferences": {
                "theme": "dark",
                "language": "en",
                "autoRefresh": false
              }
            }
            """.trimIndent()

        val settings = settingsJsonFormat.decodeFromString<Settings>(content)

        assertEquals("dark", settings.preferences.theme)
        assertEquals("en", settings.preferences.language)
    }
}
