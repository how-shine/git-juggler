package org.howshine.gitjuggler.util

import kotlinx.serialization.decodeFromString
import org.howshine.gitjuggler.model.Settings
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
