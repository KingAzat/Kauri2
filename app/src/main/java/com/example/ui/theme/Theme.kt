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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class KauriExtendedColors(
    val income: Color,
    val expense: Color,
    val transfer: Color,
    val warning: Color,
    val danger: Color,
    val accent: Color,
    val accentContainer: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val glassShadow: Color,
    val mutedText: Color,
    val isDark: Boolean,
    val reduceTransparency: Boolean
)

val LocalKauriColors = staticCompositionLocalOf {
    KauriExtendedColors(
        income = IncomeGreenLight,
        expense = ExpenseCoralLight,
        transfer = TransferBlueLight,
        warning = WarningAmberLight,
        danger = DangerRedLight,
        accent = Blue500,
        accentContainer = Blue100,
        glassSurface = Color.White.copy(alpha = 0.68f),
        glassSurfaceStrong = Color.White.copy(alpha = 0.84f),
        glassBorder = Color.White.copy(alpha = 0.88f),
        glassHighlight = Color.White,
        glassShadow = Blue900.copy(alpha = 0.10f),
        mutedText = InkMuted,
        isDark = false,
        reduceTransparency = false
    )
}

val KauriShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val KauriLightColorScheme = lightColorScheme(
    primary = Blue500,
    onPrimary = Color.White,
    primaryContainer = Blue100,
    onPrimaryContainer = Blue900,
    secondary = Sky500,
    onSecondary = Color.White,
    secondaryContainer = Sky100,
    onSecondaryContainer = Blue900,
    tertiary = Blue700,
    onTertiary = Color.White,
    tertiaryContainer = Blue50,
    onTertiaryContainer = Blue900,
    background = FrostCanvas,
    onBackground = InkPrimary,
    surface = FrostSurface,
    onSurface = InkPrimary,
    surfaceVariant = FrostContainer,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = FrostElevated,
    surfaceContainerLow = Color(0xFFF8FAFF),
    surfaceContainer = FrostContainer,
    surfaceContainerHigh = Color(0xFFDEE7F5),
    surfaceContainerHighest = Color(0xFFD2DEF2),
    outline = FrostOutline,
    outlineVariant = FrostOutlineVariant,
    error = DangerRedLight,
    onError = Color.White
)

private val KauriDarkColorScheme = darkColorScheme(
    primary = Blue400,
    onPrimary = Blue950,
    primaryContainer = Blue800,
    onPrimaryContainer = Blue50,
    secondary = Sky400,
    onSecondary = Blue950,
    secondaryContainer = Color(0xFF103459),
    onSecondaryContainer = Sky300,
    tertiary = Blue300,
    onTertiary = Blue950,
    tertiaryContainer = Color(0xFF102A52),
    onTertiaryContainer = Blue100,
    background = MidnightCanvas,
    onBackground = LightInkPrimary,
    surface = MidnightSurface,
    onSurface = LightInkPrimary,
    surfaceVariant = MidnightContainer,
    onSurfaceVariant = LightInkSecondary,
    surfaceContainerLowest = Color(0xFF03070F),
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightElevated,
    surfaceContainerHigh = MidnightContainer,
    surfaceContainerHighest = Color(0xFF21375E),
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineVariant,
    error = DangerRedDark,
    onError = Color(0xFF3B0909)
)

@Composable
fun KauriTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduceTransparency: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KauriDarkColorScheme else KauriLightColorScheme
    val extended = if (darkTheme) {
        KauriExtendedColors(
            income = IncomeGreenDark,
            expense = ExpenseCoralDark,
            transfer = TransferBlueDark,
            warning = WarningAmberDark,
            danger = DangerRedDark,
            accent = Sky400,
            accentContainer = Color(0xFF103459),
            glassSurface = if (reduceTransparency) MidnightElevated else Color(0xFF132544).copy(alpha = 0.62f),
            glassSurfaceStrong = if (reduceTransparency) MidnightElevated else Color(0xFF162C52).copy(alpha = 0.78f),
            glassBorder = Color.White.copy(alpha = if (reduceTransparency) 0.20f else 0.16f),
            glassHighlight = Blue300.copy(alpha = 0.35f),
            glassShadow = Color.Black.copy(alpha = 0.32f),
            mutedText = LightInkMuted,
            isDark = true,
            reduceTransparency = reduceTransparency
        )
    } else {
        KauriExtendedColors(
            income = IncomeGreenLight,
            expense = ExpenseCoralLight,
            transfer = TransferBlueLight,
            warning = WarningAmberLight,
            danger = DangerRedLight,
            accent = Blue500,
            accentContainer = Blue100,
            glassSurface = if (reduceTransparency) FrostElevated else Color.White.copy(alpha = 0.64f),
            glassSurfaceStrong = if (reduceTransparency) FrostElevated else Color.White.copy(alpha = 0.82f),
            glassBorder = Color.White.copy(alpha = if (reduceTransparency) 0.96f else 0.88f),
            glassHighlight = Color.White,
            glassShadow = Blue700.copy(alpha = 0.11f),
            mutedText = InkMuted,
            isDark = false,
            reduceTransparency = reduceTransparency
        )
    }

    CompositionLocalProvider(LocalKauriColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KauriTypography,
            shapes = KauriShapes,
            content = content
        )
    }
}

object KauriThemeExtras {
    val colors: KauriExtendedColors
        @Composable get() = LocalKauriColors.current
}
