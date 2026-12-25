package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppThemeMode
import com.example.domain.model.ResolvedTheme

val LocalCrownGridPalette = staticCompositionLocalOf { NightPalette }

private fun buildColorScheme(palette: CrownGridPalette): ColorScheme =
    if (palette.isDark) {
        darkColorScheme(
            primary = palette.crownGold,
            onPrimary = palette.onCrownGold,
            primaryContainer = palette.cardHigh,
            onPrimaryContainer = palette.crownGoldBright,
            secondary = palette.hintAzure,
            onSecondary = palette.onCrownGold,
            secondaryContainer = palette.cardHigh,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.successEmerald,
            onTertiary = palette.onCrownGold,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardHigh,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.stroke,
            error = palette.conflictCoral,
            onError = palette.onCrownGold,
        )
    } else {
        lightColorScheme(
            primary = palette.crownGold,
            onPrimary = palette.onCrownGold,
            primaryContainer = palette.cardHigh,
            onPrimaryContainer = palette.crownGoldBright,
            secondary = palette.hintAzure,
            onSecondary = palette.onCrownGold,
            secondaryContainer = palette.cardHigh,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.successEmerald,
            onTertiary = palette.onCrownGold,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardHigh,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.stroke,
            error = palette.conflictCoral,
            onError = palette.onCrownGold,
        )
    }

private val CrownGridShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object CrownGridTheme {
    val palette: CrownGridPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalCrownGridPalette.current
}

@Composable
fun CrownGridTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val resolved: ResolvedTheme = themeMode.resolve(isSystemInDarkTheme())
    val palette = resolveCrownGridPalette(resolved)
    val colorScheme = buildColorScheme(palette)

    CompositionLocalProvider(LocalCrownGridPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = CrownGridShapes,
            content = content,
        )
    }
}
