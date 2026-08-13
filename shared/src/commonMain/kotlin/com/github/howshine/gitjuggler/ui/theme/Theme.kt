package com.github.howshine.gitjuggler.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Material 3 颜色方案（亮色）
 *
 * 基于 Material 3 动态配色系统，这里使用静态颜色作为基础。
 * 后期可根据用户偏好动态生成。
 */
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0061A4),          // 深邃蓝
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCEE5FF),
    onPrimaryContainer = Color(0xFF001C3A),
    secondary = Color(0xFF006874),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF9EF0FF),
    onSecondaryContainer = Color(0xFF001F26),
    tertiary = Color(0xFF005B8E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCEE5FF),
    onTertiaryContainer = Color(0xFF001C3A),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFDFCFF),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFDFCFF),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFDEE3EB),
    onSurfaceVariant = Color(0xFF42474E),
    outline = Color(0xFF72777F),
    outlineVariant = Color(0xFFC2C7CF),
    scrim = Color.Black,
    inverseSurface = Color(0xFF2F3033),
    inverseOnSurface = Color(0xFFF1F0F4),
    inversePrimary = Color(0xFF95CCFF)
)

/**
 * Material 3 颜色方案（暗色）
 */
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF95CCFF),
    onPrimary = Color(0xFF003259),
    primaryContainer = Color(0xFF00497A),
    onPrimaryContainer = Color(0xFFCEE5FF),
    secondary = Color(0xFF9EF0FF),
    onSecondary = Color(0xFF00363F),
    secondaryContainer = Color(0xFF004F5A),
    onSecondaryContainer = Color(0xFF9EF0FF),
    tertiary = Color(0xFF95CCFF),
    onTertiary = Color(0xFF003259),
    tertiaryContainer = Color(0xFF00497A),
    onTertiaryContainer = Color(0xFFCEE5FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A1C1E),
    onBackground = Color(0xFFE2E2E6),
    surface = Color(0xFF1A1C1E),
    onSurface = Color(0xFFE2E2E6),
    surfaceVariant = Color(0xFF42474E),
    onSurfaceVariant = Color(0xFFC2C7CF),
    outline = Color(0xFF8C9199),
    outlineVariant = Color(0xFF42474E),
    scrim = Color.Black,
    inverseSurface = Color(0xFFE2E2E6),
    inverseOnSurface = Color(0xFF1A1C1E),
    inversePrimary = Color(0xFF0061A4)
)

/**
 * Material 3 主题包装器
 *
 * 使用 M3 的 `MaterialTheme`，自动适配动态颜色（如果系统支持）。
 */
@Composable
fun GitJugglerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(), // 使用 Material 3 默认排版
        content = content
    )
}