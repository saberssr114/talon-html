package com.talon.vault.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** TALON brand palette: red #FF3B4D on near-black #07080C, flat surfaces (no glows). */
object Brand {
    val Red = Color(0xFFFF3B4D)
    val RedDark = Color(0xFFD91F33)
    val BgDark = Color(0xFF07080C)
    val SurfaceDark = Color(0xFF0E1016)
    val SurfaceDarkLow = Color(0xFF0B0D12)
    val SurfaceDarkHigh = Color(0xFF171A23)
    val SurfaceDarkHighest = Color(0xFF1F2330)
    val OutlineDark = Color(0xFF2A2E3A)
    val TextDark = Color(0xFFF4F5F7)
    val TextMutedDark = Color(0xFF9AA0AE)

    val BgLight = Color(0xFFF7F8FA)
    val SurfaceLight = Color(0xFFFFFFFF)
    val SurfaceLightLow = Color(0xFFFFFFFF)
    val SurfaceLightHigh = Color(0xFFEEF0F4)
    val SurfaceLightHighest = Color(0xFFE4E7ED)
    val OutlineLight = Color(0xFFD5D8E0)
    val TextLight = Color(0xFF12141A)
    val TextMutedLight = Color(0xFF5A6070)
}

private val DarkColors = darkColorScheme(
    primary = Brand.Red,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A0D14),
    onPrimaryContainer = Color(0xFFFFDADB),
    inversePrimary = Brand.RedDark,
    secondary = Color(0xFFC9CCD4),
    onSecondary = Color(0xFF1A1C22),
    secondaryContainer = Color(0xFF232733),
    onSecondaryContainer = Color(0xFFE2E4EA),
    tertiary = Color(0xFFFFB4AB),
    onTertiary = Color(0xFF56130F),
    tertiaryContainer = Color(0xFF3B1512),
    onTertiaryContainer = Color(0xFFFFDAD6),
    background = Brand.BgDark,
    onBackground = Brand.TextDark,
    surface = Brand.SurfaceDark,
    onSurface = Brand.TextDark,
    surfaceVariant = Brand.SurfaceDarkHigh,
    onSurfaceVariant = Brand.TextMutedDark,
    surfaceTint = Brand.Red,
    inverseSurface = Color(0xFFE9EAEE),
    inverseOnSurface = Color(0xFF1A1C22),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3A0A0A),
    errorContainer = Color(0xFF5A1418),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Brand.OutlineDark,
    outlineVariant = Color(0xFF20242F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF1C2029),
    surfaceDim = Brand.BgDark,
    surfaceContainerLowest = Color(0xFF080A0E),
    surfaceContainerLow = Brand.SurfaceDarkLow,
    surfaceContainer = Brand.SurfaceDark,
    surfaceContainerHigh = Brand.SurfaceDarkHigh,
    surfaceContainerHighest = Brand.SurfaceDarkHighest
)

private val LightColors = lightColorScheme(
    primary = Brand.RedDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE0E2),
    onPrimaryContainer = Color(0xFF5B0710),
    inversePrimary = Color(0xFFFFB3B8),
    secondary = Color(0xFF5A6070),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6E8EE),
    onSecondaryContainer = Color(0xFF1A1C22),
    tertiary = Color(0xFF9A4A44),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE0DC),
    onTertiaryContainer = Color(0xFF3B0A07),
    background = Brand.BgLight,
    onBackground = Brand.TextLight,
    surface = Brand.SurfaceLight,
    onSurface = Brand.TextLight,
    surfaceVariant = Brand.SurfaceLightHigh,
    onSurfaceVariant = Brand.TextMutedLight,
    surfaceTint = Brand.RedDark,
    inverseSurface = Color(0xFF22252E),
    inverseOnSurface = Color(0xFFF1F2F5),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Brand.OutlineLight,
    outlineVariant = Color(0xFFE6E8EE),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE9EBF0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Brand.SurfaceLightLow,
    surfaceContainer = Brand.SurfaceLight,
    surfaceContainerHigh = Brand.SurfaceLightHigh,
    surfaceContainerHighest = Brand.SurfaceLightHighest
)

private val TalonTypography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
        bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
        bodyLarge = base.bodyLarge.copy(lineHeight = 24.sp)
    )
}

@Composable
fun TalonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = TalonTypography,
        content = content
    )
}
