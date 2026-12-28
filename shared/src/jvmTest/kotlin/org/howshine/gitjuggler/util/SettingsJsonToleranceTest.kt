package org.howshine.gitjuggler.util

import kotlinx.serialization.decodeFromString
import org.howshine.gitjuggler.model.Settings
import org.howshine.gitjuggler.model.WindowGeometry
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
        assertEquals(WindowGeometry(), settings.window)
    }

    @Test
    fun windowGeometryRoundTrips() {
        val settings =
            Settings(
                window =
                    WindowGeometry(
                        width = 1280,
                        height = 800,
                        x = 120,
                        y = 80,
                        maximized = true,
                    ),
            )
        val encoded = settingsJsonFormat.encodeToString(settings)
        val decoded = settingsJsonFormat.decodeFromString<Settings>(encoded)
        assertEquals(settings.window, decoded.window)
        assertEquals(
            WindowGeometry(width = WindowGeometry.MIN_WIDTH, height = WindowGeometry.MIN_HEIGHT),
            WindowGeometry(width = 100, height = 100).normalized(),
        )
    }
}
