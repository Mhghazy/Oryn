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
    onSecondary = OrynCream,
    secondaryContainer = OrynTerracottaSoft,
    onSecondaryContainer = OrynEspressoDark,
    tertiary = OrynSage,
    onTertiary = OrynCream,
    tertiaryContainer = OrynSageSoft,
    onTertiaryContainer = OrynEspressoDark,
    background = OrynCream,
    onBackground = OrynInk,
    surface = OrynAlabaster,
    onSurface = OrynInk,
    surfaceVariant = OrynLinen,
    onSurfaceVariant = OrynUmber,
    surfaceContainerLowest = OrynSurfacePure,
    surfaceContainerLow = OrynAlabaster,
    surfaceContainer = OrynLinen,
    surfaceContainerHigh = OrynSand,
    outline = OrynOutlineStrong,
    outlineVariant = OrynOutline,
    error = OrynCrimson,
    onError = OrynCream,
    errorContainer = OrynCrimsonSoft,
    onErrorContainer = OrynCrimson
)

// Standardized 16dp geometry per PRD alongside crisp small/large shapes
val OrynShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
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
