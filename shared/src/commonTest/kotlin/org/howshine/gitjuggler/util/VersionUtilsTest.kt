package org.howshine.gitjuggler.util

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VersionUtilsTest {
    @Test
    fun comparesSemanticVersions() {
        assertTrue(isNewerVersion("1.1.0", "1.0.0"))
        assertTrue(isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(isNewerVersion("2.0", "1.9.9"))
        assertFalse(isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(isNewerVersion("1.0.0", "1.0.1"))
        assertFalse(isNewerVersion("1.0.0-beta", "1.0.0"))
    }

    @Test
    fun comparesPrereleaseVersions() {
        assertTrue(isNewerVersion("1.0.0", "1.0.0-beta"))
        assertTrue(isNewerVersion("1.0.0-beta.2", "1.0.0-beta.1"))
        assertFalse(isNewerVersion("1.0.0-beta.1", "1.0.0-beta.2"))
        assertTrue(isNewerVersion("1.0.0-rc.1", "1.0.0-beta.9"))
        assertTrue(isNewerVersion("1.0.0-beta", "1.0.0-alpha"))
        assertTrue(isNewerVersion("1.0.0-alpha.1", "1.0.0-alpha"))
        assertFalse(isNewerVersion("1.0.0+build2", "1.0.0+build1"))
    }
}
