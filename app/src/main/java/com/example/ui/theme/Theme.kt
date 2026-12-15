package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SarvXExtendedColors(
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val error: Color,
    val errorBg: Color,
    val info: Color,
    val infoBg: Color,
    val cardBorder: Color
) {
    val heroGradient: Brush
        get() = Brush.linearGradient(listOf(heroGradientStart, heroGradientEnd))
}

val LocalSarvXColors = staticCompositionLocalOf {
    SarvXExtendedColors(
        heroGradientStart = SarvDeepNavy,
        heroGradientEnd = SarvElectricBlue,
        success = StatusSuccess,
        successBg = StatusSuccessBg,
        warning = StatusWarning,
        warningBg = StatusWarningBg,
        error = StatusError,
        errorBg = StatusErrorBg,
        info = StatusInfo,
        infoBg = StatusInfoBg,
        cardBorder = SarvBorderLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = SarvRoyalBlue,
    onPrimary = SarvPureWhite,
    primaryContainer = SarvPrimaryContainer,
    onPrimaryContainer = SarvOnPrimaryContainer,
    secondary = SarvAzure,
    onSecondary = SarvPureWhite,
    secondaryContainer = SarvSecondaryContainer,
    onSecondaryContainer = SarvOnSecondaryContainer,
    tertiary = SarvCyanAccent,
    onTertiary = SarvPureWhite,
    background = SarvIceBackground,
    onBackground = SarvInkPrimary,
    surface = SarvPureWhite,
    onSurface = SarvInkPrimary,
    surfaceVariant = SarvSurfaceBlue,
    onSurfaceVariant = SarvInkSecondary,
    outline = SarvBorderLight,
    error = StatusError,
    onError = SarvPureWhite,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError
)

private val DarkColorScheme = darkColorScheme(
    primary = SarvDarkPrimary,
    onPrimary = SarvDarkOnPrimary,
    primaryContainer = SarvDarkPrimaryContainer,
    onPrimaryContainer = SarvDarkOnPrimaryContainer,
    secondary = SarvDarkSecondary,
    onSecondary = SarvDarkOnPrimary,
    secondaryContainer = Color(0xFF0C3559),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = SarvCyanAccent,
    onTertiary = SarvDarkOnPrimary,
    background = SarvDarkBackground,
    onBackground = SarvDarkInkPrimary,
    surface = SarvDarkSurface,
    onSurface = SarvDarkInkPrimary,
    surfaceVariant = SarvDarkSurfaceVariant,
    onSurfaceVariant = SarvDarkInkSecondary,
    outline = SarvDarkBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA)
)

val SarvXShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SarvXTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        SarvXExtendedColors(
            heroGradientStart = Color(0xFF0A2463),
            heroGradientEnd = Color(0xFF1D4ED8),
            success = Color(0xFF34D399),
            successBg = Color(0xFF064E3B),
            warning = Color(0xFFFBBF24),
            warningBg = Color(0xFF78350F),
            error = Color(0xFFF87171),
            errorBg = Color(0xFF7F1D1D),
            info = Color(0xFF38BDF8),
            infoBg = Color(0xFF0C4A6E),
            cardBorder = SarvDarkBorder
        )
    } else {
        SarvXExtendedColors(
            heroGradientStart = SarvDeepNavy,
            heroGradientEnd = SarvElectricBlue,
            success = StatusSuccess,
            successBg = StatusSuccessBg,
            warning = StatusWarning,
            warningBg = StatusWarningBg,
            error = StatusError,
            errorBg = StatusErrorBg,
            info = StatusInfo,
            infoBg = StatusInfoBg,
            cardBorder = SarvBorderLight
        )
    }

    CompositionLocalProvider(LocalSarvXColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SarvXTypography,
            shapes = SarvXShapes,
            content = content
        )
    }
}
