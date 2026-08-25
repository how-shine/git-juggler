package com.github.howshine.gitjuggler.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

/**
 * cc-switch 风格暖橙主题
 */

// 亮色主题
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFDC6937),      // 暖橙
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE0CC),
    onPrimaryContainer = Color(0xFF5C2000),
    secondary = Color(0xFF5B6D7A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDEE5EC),
    onSecondaryContainer = Color(0xFF18252F),
    tertiary = Color(0xFF4A6B8A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD8E5F0),
    onTertiaryContainer = Color(0xFF031A2E),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFAFAF7),   // 米白
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFF5F4F0),
    onSurfaceVariant = Color(0xFF42474E),
    outline = Color(0xFFB0AEA8),
    outlineVariant = Color(0xFFC8C6C0),
    scrim = Color.Black,
    inverseSurface = Color(0xFF2F3033),
    inverseOnSurface = Color(0xFFF1F0F4),
    inversePrimary = Color(0xFFFFB994)
)

// 暗色主题
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFE8784A),      // 更亮的暖橙
    onPrimary = Color(0xFF3D0D00),
    primaryContainer = Color(0xFF5C2000),
    onPrimaryContainer = Color(0xFFFFDCC8),
    secondary = Color(0xFFBEC6CF),
    onSecondary = Color(0xFF2D353C),
    secondaryContainer = Color(0xFF434B53),
    onSecondaryContainer = Color(0xFFDAE2EB),
    tertiary = Color(0xFFB3CCE0),
    onTertiary = Color(0xFF153045),
    tertiaryContainer = Color(0xFF2D465A),
    onTertiaryContainer = Color(0xFFD8E5F0),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A1A2E),   // 深蓝黑
    onBackground = Color(0xFFE8E6E0),
    surface = Color(0xFF1E1E32),
    onSurface = Color(0xFFE8E6E0),
    surfaceVariant = Color(0xFF252540),
    onSurfaceVariant = Color(0xFFC2C7CF),
    outline = Color(0xFF4A4A5E),
    outlineVariant = Color(0xFF252540),
    scrim = Color.Black,
    inverseSurface = Color(0xFFE2E2E6),
    inverseOnSurface = Color(0xFF1A1A2E),
    inversePrimary = Color(0xFFDC6937)
)

// 自定义排版（暂时使用默认字体，Inter 需要配置字体资源）
private val GitJugglerTypography = Typography()

/**
 * Material 3 主题包装器
 */
@Composable
fun GitJugglerTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GitJugglerTypography,
        content = content
    )
}
