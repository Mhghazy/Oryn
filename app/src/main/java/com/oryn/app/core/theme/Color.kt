package com.oryn.app.core.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Brand color tokens for Oryn, aligned 1:1 with the Stitch composite design system.
 */
object OrynBrandColors {
    val PeachBg = Color(0xFFF7D9BE)
    val Ivory = Color(0xFFFFF7EE)
    val PureWhite = Color(0xFFFFFFFF)
    val WarmSand = Color(0xFFEEDBC9)
    val SoftLinen = Color(0xFFF6E7D8)
    val GoldenOrange = Color(0xFFFF9A00)
    val Amber = Color(0xFFF77F00)
    val DeepOrange = Color(0xFFD9480F)
    val Burgundy = Color(0xFF6A0D12)
    val EspressoText = Color(0xFF2B1009)
    val MutedBrown = Color(0xFF7A5544)
    val ButtonBrown = Color(0xFF6F331D)
    val ButtonBrownDark = Color(0xFF4F2110)

    val OutlineWarm = Color(0xFFE6D0BE)
    val OutlineStrong = Color(0xFFCBB09B)

    val VerifiedSage = Color(0xFF3E6B48)
    val VerifiedSageSoft = Color(0xFFE7F2E9)
    val WarningAmberSoft = Color(0xFFFFF0D9)
    val ErrorCrimson = Color(0xFFB3261E)
    val ErrorCrimsonSoft = Color(0xFFFCEAE9)

    val GlossyEmblemGradient: Brush = Brush.linearGradient(
        colors = listOf(GoldenOrange, Amber, DeepOrange, Burgundy)
    )

    val WarmHeroGradient: Brush = Brush.linearGradient(
        colors = listOf(PeachBg, Ivory)
    )

    val MatchGlowGradient: Brush = Brush.linearGradient(
        colors = listOf(GoldenOrange, DeepOrange, ButtonBrown)
    )
}
