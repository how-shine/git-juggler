package com.github.howshine.gitjuggler.ui.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

// cc-switch 风格暖橙主题

// 亮色主题
private val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFFDC6937), // 暖橙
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
        background = Color(0xFFFAFAF7), // 米白
        onBackground = Color(0xFF1A1A1A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1A1A1A),
        surfaceVariant = Color(0xFFF5F4F0),
        onSurfaceVariant = Color(0xFF42474E),
        outline = Color(0xFFB0AEA8),
        outlineVariant = Color(0xFFC8C6C0),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFE8E6E1),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAF9F5),
        surfaceContainer = Color(0xFFF4F2ED),
        surfaceContainerHigh = Color(0xFFEDEBE5),
        surfaceContainerHighest = Color(0xFFE6E4DE),
        scrim = Color.Black,
        inverseSurface = Color(0xFF2F3033),
        inverseOnSurface = Color(0xFFF1F0F4),
        inversePrimary = Color(0xFFFFB994),
    )

// 暗色主题：暖中性黑，和 logo 的暖橙是一套
private val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFFFF8A4C), // 亮暖橙
        onPrimary = Color(0xFF3D0D00),
        primaryContainer = Color(0xFF4A2008),
        onPrimaryContainer = Color(0xFFFFDCC8),
        secondary = Color(0xFFD8C8BA),
        onSecondary = Color(0xFF3A2E25),
        secondaryContainer = Color(0xFF3A3029),
        onSecondaryContainer = Color(0xFFF0E4D8),
        tertiary = Color(0xFFD9C3B0),
        onTertiary = Color(0xFF3A2A1C),
        tertiaryContainer = Color(0xFF4A3829),
        onTertiaryContainer = Color(0xFFF0E0D0),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF121212),
        onBackground = Color(0xFFEDE8E3),
        surface = Color(0xFF1C1A19),
        onSurface = Color(0xFFEDE8E3),
        surfaceVariant = Color(0xFF2A2623),
        onSurfaceVariant = Color(0xFFB5ADA5),
        outline = Color(0xFF3D3733),
        outlineVariant = Color(0xFF2F2B28),
        surfaceBright = Color(0xFF332E2A),
        surfaceDim = Color(0xFF121212),
        surfaceContainerLowest = Color(0xFF0D0C0B),
        surfaceContainerLow = Color(0xFF1C1A19),
        surfaceContainer = Color(0xFF221F1D),
        surfaceContainerHigh = Color(0xFF2A2623),
        surfaceContainerHighest = Color(0xFF332E2A),
        scrim = Color.Black,
        inverseSurface = Color(0xFFEDE8E3),
        inverseOnSurface = Color(0xFF1C1A19),
        inversePrimary = Color(0xFFDC6937),
    )

// 自定义排版（暂时使用默认字体，Inter 需要配置字体资源）
private val GitJugglerTypography = Typography()

/**
 * Material 3 主题包装器
 */
@Composable
fun GitJugglerTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GitJugglerTypography,
    ) {
        // 根 Surface 负责两件事：铺背景色，并提供 LocalContentColor。
        // 没有它，Card 之外的 Text 会退回默认黑色，暗色模式下就“看不见”了。
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colorScheme.background,
            contentColor = colorScheme.onBackground,
        ) {
            content()
        }
    }
}
