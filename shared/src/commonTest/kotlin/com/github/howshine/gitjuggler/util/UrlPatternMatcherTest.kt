package com.github.howshine.gitjuggler.util

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UrlPatternMatcherTest {

    @Test
    fun matchesSshAndHttpsSeparately() {
        assertTrue(UrlPatternMatcher.matches("git@github.com:my-company/**", "git@github.com:my-company/proj.git"))
        assertFalse(UrlPatternMatcher.matches("git@github.com:my-company/**", "git@github.com:other-org/proj.git"))
        assertTrue(UrlPatternMatcher.matches("https://github.com/my-company/**", "https://github.com/my-company/a/b.git"))
        assertFalse(UrlPatternMatcher.matches("https://github.com/my-company/**", "git@github.com:my-company/proj.git"))
    }

    @Test
    fun singleStarDoesNotCrossSlash() {
        assertTrue(UrlPatternMatcher.matches("git@github.com:org/*", "git@github.com:org/repo.git"))
        assertFalse(UrlPatternMatcher.matches("git@github.com:org/*", "git@github.com:org/sub/repo.git"))
    }

    @Test
    fun doubleStarDirectoryPrefix() {
        assertTrue(UrlPatternMatcher.matches("**/repo.git", "repo.git"))
        assertTrue(UrlPatternMatcher.matches("**/repo.git", "a/b/repo.git"))
        assertFalse(UrlPatternMatcher.matches("**/repo.git", "a/b/other.git"))
    }

    @Test
    fun exactAndQuestionMark() {
        assertTrue(UrlPatternMatcher.matches("git@github.com:org/repo.git", "git@github.com:org/repo.git"))
        assertFalse(UrlPatternMatcher.matches("git@github.com:org/repo.git", "git@github.com:org/other.git"))
        assertTrue(UrlPatternMatcher.matches("https://github.com/org/repo-?.git", "https://github.com/org/repo-1.git"))
        assertFalse(UrlPatternMatcher.matches("https://github.com/org/repo-?.git", "https://github.com/org/repo-12.git"))
    }

    @Test
    fun regexSpecialCharactersAreLiteral() {
        assertTrue(UrlPatternMatcher.matches("https://github.com/org/a.b/**", "https://github.com/org/a.b/x"))
        assertFalse(UrlPatternMatcher.matches("https://github.com/org/a.b/**", "https://github.com/org/aXb/x"))
        assertFalse(UrlPatternMatcher.matches("", "anything"))
    }
}
