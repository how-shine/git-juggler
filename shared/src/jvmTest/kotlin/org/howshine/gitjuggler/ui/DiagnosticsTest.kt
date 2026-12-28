package org.howshine.gitjuggler.ui

import org.howshine.gitjuggler.i18n.ZhStrings
import org.howshine.gitjuggler.model.GuardMode
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.RepoStatus
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DiagnosticsTest {
    @Test
    fun usesReadablePlaceholdersForMissingValues() {
        val status =
            RepoStatus(
                repoPath = "/repo",
                valid = true,
                currentBranch = "master",
                remoteHost = null,
                expectedIdentity = null,
                actualName = null,
                actualEmail = null,
                postCheckoutInstalled = false,
                prePushInstalled = false,
                hookVersion = null,
                hooksDir = null,
                gitVersion = null,
                guardMode = GuardMode.OFF,
                hasRules = false,
                hooksOk = false,
            )
        val text = buildDiagnosticsText(ProjectBinding(repoPath = "/repo"), status, ZhStrings)

        assertTrue(text.contains("${ZhStrings.diagnostics.expectedIdentity}: ${ZhStrings.diagnostics.noRule}"))
        assertTrue(text.contains("${ZhStrings.diagnostics.actualIdentity}: ${ZhStrings.common.notSet}"))
        assertTrue(text.contains("${ZhStrings.diagnostics.hooksDir}: ${ZhStrings.common.notSet}"))
        assertTrue(text.contains("${ZhStrings.diagnostics.gitVersion}: ${ZhStrings.common.notSet}"))
        assertFalse(text.contains("?"))
    }
}
