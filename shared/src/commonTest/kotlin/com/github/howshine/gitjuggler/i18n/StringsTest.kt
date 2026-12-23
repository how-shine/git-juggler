package com.github.howshine.gitjuggler.i18n

import com.github.howshine.gitjuggler.model.ConfigScope
import com.github.howshine.gitjuggler.model.GuardMode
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
        assertEquals("Used by 1 rule", EnStrings.identityUsage(1, 0))
        assertEquals("Used by 2 rules", EnStrings.identityUsage(2, 0))
        assertEquals("Fallback for 1 project", EnStrings.identityUsage(0, 1))
        assertEquals("Fallback for 2 projects", EnStrings.identityUsage(0, 2))
        assertEquals("Used by 1 rule · fallback for 2 projects", EnStrings.identityUsage(1, 2))
        assertEquals("Synced 1 project", EnStrings.syncedProjects(1))
        assertEquals("Synced 3 projects", EnStrings.syncedProjects(3))
        assertEquals("Startup sync failed for 1 project; see the log for details.", EnStrings.startupSyncFailedCount(1))
        assertEquals("Startup sync failed for 2 projects; see the log for details.", EnStrings.startupSyncFailedCount(2))
    }

    @Test
    fun chineseDynamicText() {
        assertEquals("被 2 条分支规则使用", ZhStrings.identityUsage(2, 0))
        assertEquals("作为 1 个项目的兜底身份", ZhStrings.identityUsage(0, 1))
        assertEquals("被 1 条分支规则使用 · 2 个项目兜底", ZhStrings.identityUsage(1, 2))
        assertEquals("已同步 3 个项目", ZhStrings.syncedProjects(3))
        assertEquals("2 个项目启动同步失败，详情见日志。", ZhStrings.startupSyncFailedCount(2))
    }

    @Test
    fun identityImpactMessagesIncludeFallbacks() {
        assertTrue(EnStrings.identityDeleteConfirm("Work", 1, 1).contains("project fallback"))
        assertTrue(EnStrings.identityDisableConfirm("Work", 0, 1).contains("project fallback"))
        assertTrue(ZhStrings.identityDeleteConfirm("工作", 1, 1).contains("项目兜底"))
        assertTrue(ZhStrings.identityDisableConfirm("工作", 0, 1).contains("项目兜底"))
        assertEquals("Delete \"Work\"?", EnStrings.identityDeleteConfirm("Work", 0, 0))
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
