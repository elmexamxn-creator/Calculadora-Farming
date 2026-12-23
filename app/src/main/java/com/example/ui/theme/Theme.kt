package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CalcDarkColorScheme = darkColorScheme(
    primary = CalcColors.AmberGold,
    onPrimary = CalcColors.TextDark,
    primaryContainer = CalcColors.IconBoxTop,
    onPrimaryContainer = CalcColors.AmberLight,
    secondary = CalcColors.AmberPrimary,
    onSecondary = CalcColors.TextDark,
    secondaryContainer = CalcColors.ControlSecondaryBg,
    onSecondaryContainer = CalcColors.TextZinc100,
    background = CalcColors.CanvasBg,
    onBackground = CalcColors.TextZinc100,
    surface = CalcColors.CardBg,
    onSurface = CalcColors.TextZinc100,
    surfaceVariant = CalcColors.OverlayBg,
    onSurfaceVariant = CalcColors.TextZinc400,
    outline = CalcColors.BorderZinc,
    outlineVariant = CalcColors.DividerSubtle,
    error = CalcColors.ErrorBorder,
    onError = CalcColors.ErrorText,
    errorContainer = CalcColors.ErrorBg,
    onErrorContainer = CalcColors.ErrorText
)

private val CalcShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CalcFlotanteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CalcDarkColorScheme,
        typography = CalcTypography,
        shapes = CalcShapes,
        content = content
    )
}
