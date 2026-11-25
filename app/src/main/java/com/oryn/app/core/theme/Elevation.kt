package com.oryn.app.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class OrynElevation(
    val none: Dp = 0.dp,
    val card: Dp = 3.dp,
    val floating: Dp = 6.dp,
    val modal: Dp = 12.dp,
    val button: Dp = 4.dp
)

val LocalOrynElevation = staticCompositionLocalOf { OrynElevation() }
