package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OrynColorScheme = lightColorScheme(
    primary = OrynEspresso,
    onPrimary = OrynCream,
    primaryContainer = OrynLinen,
    onPrimaryContainer = OrynEspressoDark,
    secondary = OrynTerracotta,
    onSecondary = OrynAlabaster,
    secondaryContainer = OrynTerracottaSoft,
    onSecondaryContainer = OrynEspressoDark,
    tertiary = OrynSage,
    onTertiary = OrynAlabaster,
    tertiaryContainer = OrynSageSoft,
    onTertiaryContainer = OrynEspressoDark,
    background = OrynCream,
    onBackground = OrynEspresso,
    surface = OrynAlabaster,
    onSurface = OrynEspresso,
    surfaceVariant = OrynLinen,
    onSurfaceVariant = OrynUmber,
    surfaceContainerLowest = OrynAlabaster,
    surfaceContainerLow = OrynCream,
    surfaceContainer = OrynLinen,
    surfaceContainerHigh = OrynSand,
    outline = OrynOutlineStrong,
    outlineVariant = OrynOutline,
    error = OrynCrimson,
    onError = OrynAlabaster,
    errorContainer = OrynCrimsonSoft,
    onErrorContainer = OrynCrimson
)

val OrynShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun OrynTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OrynColorScheme,
        typography = OrynTypography,
        shapes = OrynShapes,
        content = content
    )
}
