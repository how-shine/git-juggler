package com.github.howshine.gitjuggler.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import com.github.howshine.gitjuggler.model.RepoHealth

/**
 * 状态色按主题各给一套：亮色用深一点的绿/黄/红，暗色用亮一点的，
 * 避免在深底上对比不足、整片发灰。
 */
@Composable
internal fun RepoHealth.statusColor(): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) {
        when (this) {
            RepoHealth.OK -> Color(0xFF66BB6A)
            RepoHealth.NO_RULE -> Color(0xFFA8A8A8)
            RepoHealth.BROKEN_RULE, RepoHealth.HOOK_MISSING -> Color(0xFFFFB74D)
            RepoHealth.DRIFT, RepoHealth.INVALID -> Color(0xFFEF5350)
        }
    } else {
        when (this) {
            RepoHealth.OK -> Color(0xFF2E7D32)
            RepoHealth.NO_RULE -> Color(0xFF6D6D6D)
            RepoHealth.BROKEN_RULE, RepoHealth.HOOK_MISSING -> Color(0xFFB26A00)
            RepoHealth.DRIFT, RepoHealth.INVALID -> Color(0xFFC62828)
        }
    }
}

internal fun RepoHealth.icon(): ImageVector =
    when (this) {
        RepoHealth.OK -> Icons.Default.CheckCircle
        RepoHealth.NO_RULE -> Icons.Default.Info
        RepoHealth.BROKEN_RULE, RepoHealth.HOOK_MISSING -> Icons.Default.Warning
        RepoHealth.DRIFT, RepoHealth.INVALID -> Icons.Default.Error
    }
