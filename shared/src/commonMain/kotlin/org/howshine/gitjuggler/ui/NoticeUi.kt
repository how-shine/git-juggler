package org.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** 提示级别：用于统一 Snackbar 和弹窗内提示的配色与时长。 */
enum class NoticeLevel {
    SUCCESS,
    INFO,
    WARNING,
    ERROR,
}

data class Notice(
    val message: String,
    val level: NoticeLevel = NoticeLevel.INFO,
    val actionLabel: String? = null,
)

data class NoticeColors(
    val container: Color,
    val content: Color,
)

/** 成功绿 / 信息中性 / 警告琥珀 / 错误红，和状态灯保持同一套语义。 */
@Composable
fun noticeColors(level: NoticeLevel): NoticeColors {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (level) {
        NoticeLevel.SUCCESS -> {
            if (dark) {
                NoticeColors(Color(0xFF1E3A24), Color(0xFFB9E6C0))
            } else {
                NoticeColors(Color(0xFFE6F4E8), Color(0xFF1B5E20))
            }
        }

        NoticeLevel.INFO -> {
            NoticeColors(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        NoticeLevel.WARNING -> {
            if (dark) {
                NoticeColors(Color(0xFF4A3410), Color(0xFFFFD28A))
            } else {
                NoticeColors(Color(0xFFFFF3D6), Color(0xFF7A4A00))
            }
        }

        NoticeLevel.ERROR -> {
            NoticeColors(
                MaterialTheme.colorScheme.errorContainer,
                MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

fun noticeIcon(level: NoticeLevel): ImageVector =
    when (level) {
        NoticeLevel.SUCCESS -> Icons.Default.CheckCircle
        NoticeLevel.INFO -> Icons.Default.Info
        NoticeLevel.WARNING -> Icons.Default.Warning
        NoticeLevel.ERROR -> ErrorIcon
    }

private data class AppSnackbarVisuals(
    override val message: String,
    val level: NoticeLevel,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration,
) : SnackbarVisuals

suspend fun SnackbarHostState.showNotice(notice: Notice): SnackbarResult {
    val duration =
        if (notice.level == NoticeLevel.ERROR || notice.level == NoticeLevel.WARNING) {
            SnackbarDuration.Long
        } else {
            SnackbarDuration.Short
        }
    return showSnackbar(
        AppSnackbarVisuals(
            message = notice.message,
            level = notice.level,
            actionLabel = notice.actionLabel,
            duration = duration,
        ),
    )
}

@Composable
fun AppSnackbarHost(hostState: SnackbarHostState) {
    SnackbarHost(hostState) { data ->
        val level = (data.visuals as? AppSnackbarVisuals)?.level ?: NoticeLevel.INFO
        val colors = noticeColors(level)
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(10.dp),
            containerColor = colors.container,
            contentColor = colors.content,
            actionColor = colors.content,
            dismissActionContentColor = colors.content,
        )
    }
}

/** 弹窗内部提示（Snackbar 会被 Dialog 遮住，所以对话框里用这个）。 */
@Composable
fun NoticeText(
    notice: Notice,
    modifier: Modifier = Modifier,
) {
    val colors = noticeColors(notice.level)
    Row(modifier = modifier, verticalAlignment = Alignment.Top) {
        Icon(
            noticeIcon(notice.level),
            contentDescription = null,
            tint = colors.content,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            notice.message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.content,
        )
    }
}
