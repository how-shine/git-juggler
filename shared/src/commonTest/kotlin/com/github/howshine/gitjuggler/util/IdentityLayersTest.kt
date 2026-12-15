package com.github.howshine.gitjuggler.util

import com.github.howshine.gitjuggler.model.ConfigScope
import kotlin.test.Test
import kotlin.test.assertEquals

class IdentityLayersTest {
    @Test
    fun parsesMultipleScopesInPriorityOrder() {
        val name =
            """
            global	file:C:/Users/me/.gitconfig	panxc
            local	file:.git/config	how-shine
            """.trimIndent()
        val email =
            """
            global	file:C:/Users/me/.gitconfig	panxc@home
            local	file:.git/config	hello@howshine.org
            """.trimIndent()

        val layers = parseIdentityLayers(name, email)

        assertEquals(listOf(ConfigScope.GLOBAL, ConfigScope.LOCAL), layers.map { it.scope })
        assertEquals("panxc", layers[0].name)
        assertEquals("panxc@home", layers[0].email)
        assertEquals(".git/config", layers[1].origin)
        assertEquals("how-shine", layers[1].name)
        assertEquals("hello@howshine.org", layers[1].email)
    }

    @Test
    fun supportsNameAndEmailFromDifferentScopes() {
        val name = "local\tfile:.git/config\tLocal Name"
        val email = "global\tfile:C:/Users/me/.gitconfig\tglobal@test"

        val layers = parseIdentityLayers(name, email)

        assertEquals(listOf(ConfigScope.GLOBAL, ConfigScope.LOCAL), layers.map { it.scope })
        assertEquals(null, layers[0].name)
        assertEquals("global@test", layers[0].email)
        assertEquals("Local Name", layers[1].name)
        assertEquals(null, layers[1].email)
    }

    @Test
    fun ignoresBlankAndMalformedLines() {
        val layers = parseIdentityLayers("\n\nlocal\tfile:.git/config\tName\nbad-line\n", "")

        assertEquals(1, layers.size)
        assertEquals(ConfigScope.LOCAL, layers.single().scope)
        assertEquals("Name", layers.single().name)
    }

    @Test
    fun supportsWorktreeScope() {
        val layers =
            parseIdentityLayers(
                "worktree\tfile:.git/config.worktree\tWorktree User",
                "worktree\tfile:.git/config.worktree\tworktree@test",
            )

        assertEquals(ConfigScope.WORKTREE, layers.single().scope)
    }
}
