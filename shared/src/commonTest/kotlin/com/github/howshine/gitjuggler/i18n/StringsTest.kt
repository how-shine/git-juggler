package com.github.howshine.gitjuggler.i18n

import com.github.howshine.gitjuggler.model.ConfigScope
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.IdentityMode
import com.github.howshine.gitjuggler.model.RepoHealth
import com.github.howshine.gitjuggler.util.HookError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StringsTest {

    @Test
    fun explicitLanguagesResolveDirectly() {
        assertEquals(AppLanguage.ZH, AppLanguage.resolve(AppLanguage.ZH))
        assertEquals(AppLanguage.EN, AppLanguage.resolve(AppLanguage.EN))
    }

    @Test
    fun systemLanguageFallsBackToSupportedLanguage() {
        assertTrue(AppLanguage.resolve(AppLanguage.SYSTEM) in setOf(AppLanguage.ZH, AppLanguage.EN))
    }

    @Test
    fun stringsForReturnsMatchingImplementation() {
        assertTrue(AppLanguage.stringsFor(AppLanguage.ZH) is ZhStrings)
        assertTrue(AppLanguage.stringsFor(AppLanguage.EN) is EnStrings)
    }

    @Test
    fun englishHandlesPlurals() {
        assertEquals("Used by 1 rule", EnStrings.rulesUsage(1))
        assertEquals("Used by 2 rules", EnStrings.rulesUsage(2))
        assertEquals("Synced 1 project", EnStrings.syncedProjects(1))
        assertEquals("Synced 3 projects", EnStrings.syncedProjects(3))
        assertTrue(EnStrings.updatedAgo(61).contains("minute"))
    }

    @Test
    fun chineseDynamicText() {
        assertEquals("被 2 条规则使用", ZhStrings.rulesUsage(2))
        assertEquals("已同步 3 个项目", ZhStrings.syncedProjects(3))
        assertEquals("刚刚", ZhStrings.updatedAgo(1))
    }

    @Test
    fun allHealthStatesAndScopesAreTranslated() {
        RepoHealth.entries.forEach { health ->
            assertTrue(ZhStrings.healthTitle(health).isNotBlank())
            assertTrue(EnStrings.healthTitle(health).isNotBlank())
        }
        ConfigScope.entries.forEach { scope ->
            assertTrue(ZhStrings.scopeLabel(scope).isNotBlank())
            assertTrue(EnStrings.scopeLabel(scope).isNotBlank())
        }
    }

    @Test
    fun hookErrorsAreLocalized() {
        val zh = ZhStrings.hookError(HookError.HooksPathOutside("/tmp/hooks"))
        val en = EnStrings.hookError(HookError.HooksPathOutside("/tmp/hooks"))
        assertTrue(zh.contains("/tmp/hooks"))
        assertTrue(en.contains("/tmp/hooks"))
        assertTrue(zh != en)
    }

    @Test
    fun identityModeSwitchMessages() {
        assertTrue(ZhStrings.identityModeSwitched(IdentityMode.INCLUDE_IF).contains("includeIf"))
        assertTrue(ZhStrings.identityModeSwitched(IdentityMode.HOOK).contains("Git 钩子"))
        assertTrue(EnStrings.identityModeSwitched(IdentityMode.HOOK).contains("Git hooks"))
        assertTrue(EnStrings.identityModeSwitched(IdentityMode.INCLUDE_IF).contains("includeIf"))
    }

    @Test
    fun guardModeSwitchMessages() {
        assertTrue(ZhStrings.guardModeChanged(GuardMode.OFF).contains(ZhStrings.detail.guardOffLabel))
        assertTrue(EnStrings.guardModeChanged(GuardMode.BLOCK).contains(EnStrings.detail.guardBlock))
    }

    @Test
    fun scopeBadgeIncludesManagedSuffix() {
        val zh = ZhStrings.scopeBadge(ConfigScope.LOCAL, managed = true, mixed = false)
        val en = EnStrings.scopeBadge(ConfigScope.LOCAL, managed = true, mixed = false)
        assertTrue(zh.contains(ZhStrings.common.managedSuffix.trim()))
        assertTrue(en.contains(EnStrings.common.managedSuffix.trim()))
    }
}
