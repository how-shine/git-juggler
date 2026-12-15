package com.github.howshine.gitjuggler.util

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GitVersionTest {

    @Test
    fun includeIfRequiresGit236() {
        assertTrue(gitSupportsIncludeIf("git version 2.36.0"))
        assertTrue(gitSupportsIncludeIf("git version 2.51.0.windows.1"))
        assertTrue(gitSupportsIncludeIf("git version 3.0.0"))
        assertFalse(gitSupportsIncludeIf("git version 2.35.9"))
        assertFalse(gitSupportsIncludeIf(null))
        assertFalse(gitSupportsIncludeIf("unknown"))
    }
}
