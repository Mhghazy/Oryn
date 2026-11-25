package com.oryn.app.core.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val OrynLightColorScheme: ColorScheme = lightColorScheme(
    primary = OrynBrandColors.ButtonBrown,
    onPrimary = OrynBrandColors.Ivory,
    primaryContainer = OrynBrandColors.PeachBg,
    onPrimaryContainer = OrynBrandColors.EspressoText,
    secondary = OrynBrandColors.DeepOrange,
    onSecondary = OrynBrandColors.PureWhite,
    secondaryContainer = OrynBrandColors.SoftLinen,
    onSecondaryContainer = OrynBrandColors.EspressoText,
    tertiary = OrynBrandColors.Burgundy,
    onTertiary = OrynBrandColors.Ivory,
    tertiaryContainer = OrynBrandColors.WarningAmberSoft,
    onTertiaryContainer = OrynBrandColors.EspressoText,
    background = OrynBrandColors.Ivory,
    onBackground = OrynBrandColors.EspressoText,
    surface = OrynBrandColors.PureWhite,
    onSurface = OrynBrandColors.EspressoText,
    surfaceVariant = OrynBrandColors.SoftLinen,
    onSurfaceVariant = OrynBrandColors.MutedBrown,
    surfaceContainerLowest = OrynBrandColors.PureWhite,
    surfaceContainerLow = OrynBrandColors.Ivory,
    surfaceContainer = OrynBrandColors.SoftLinen,
    surfaceContainerHigh = OrynBrandColors.PeachBg,
    surfaceContainerHighest = OrynBrandColors.WarmSand,
    outline = OrynBrandColors.OutlineStrong,
    outlineVariant = OrynBrandColors.OutlineWarm,
    error = OrynBrandColors.ErrorCrimson,
    onError = OrynBrandColors.PureWhite,
    errorContainer = OrynBrandColors.ErrorCrimsonSoft,
    onErrorContainer = OrynBrandColors.ErrorCrimson
)

private val OrynDarkColorScheme: ColorScheme = darkColorScheme(
    primary = OrynBrandColors.GoldenOrange,
    onPrimary = OrynBrandColors.EspressoText,
    primaryContainer = OrynBrandColors.ButtonBrown,
    onPrimaryContainer = OrynBrandColors.PeachBg,
    secondary = OrynBrandColors.Amber,
    onSecondary = OrynBrandColors.EspressoText,
    secondaryContainer = OrynBrandColors.Burgundy,
    onSecondaryContainer = OrynBrandColors.Ivory,
    tertiary = OrynBrandColors.DeepOrange,
    onTertiary = OrynBrandColors.Ivory,
    background = Color(0xFF1D0D08),
    onBackground = OrynBrandColors.Ivory,
    surface = Color(0xFF28130C),
    onSurface = OrynBrandColors.Ivory,
    surfaceVariant = Color(0xFF3A1D13),
    onSurfaceVariant = OrynBrandColors.PeachBg,
    outline = Color(0xFF7A5544),
    outlineVariant = Color(0xFF4E2B1E),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

object OrynTheme {
    val spacing: OrynSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalOrynSpacing.current

    val elevation: OrynElevation
        @Composable
        @ReadOnlyComposable
        get() = LocalOrynElevation.current
}

/**
 * Root theme for Oryn wrapping Material 3 with brand tokens, spacing, and elevation scales.
 */
@Composable
fun OrynTheme(
    darkTheme: Boolean = false,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> OrynDarkColorScheme
        else -> OrynLightColorScheme
    }

    CompositionLocalProvider(
        LocalOrynSpacing provides OrynSpacing(),
        LocalOrynElevation provides OrynElevation()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OrynAppTypography,
            shapes = OrynAppShapes,
            content = content
        )
    }
}
