package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DemoPersona
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynRibbonEmblem
import com.example.ui.components.OrynSelectableChip
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynSurfacePure
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeScreen(
    onCreateAccount: () -> Unit,
    onSignIn: () -> Unit,
    onEnterInteractiveDemo: (DemoPersona) -> Unit
) {
    var activePolicySheet by remember { mutableStateOf<String?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "welcome_ambient")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "circle_pulse"
    )
    val faithFloatY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "faith_float"
    )
    val lifeFloatY by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "life_float"
    )
    val connectionFloatY by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "connection_float"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Emblem + Oryn on left, "A little closer" pill on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrynRibbonEmblem(sizeDp = 34)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Oryn",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OrynInk,
                        fontWeight = FontWeight.Medium
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = OrynLinen,
                    border = BorderStroke(1.dp, OrynOutline)
                ) {
                    Text(
                        text = "A little closer",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrynUmber,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Animated Hero Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = OrynAlabaster,
                border = BorderStroke(1.dp, OrynOutline),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(352.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    // Pulsing warm sand circle
                    val density = LocalDensity.current
                    val circleOffsetY = with(density) { (-12).dp.toPx() }
                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .align(Alignment.Center)
                            .graphicsLayer {
                                translationY = circleOffsetY
                                scaleX = pulseScale
                                scaleY = pulseScale
                            }
                            .background(OrynSand.copy(alpha = 0.62f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = OrynSurfacePure,
                                border = BorderStroke(1.dp, OrynOutline),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    OrynRibbonEmblem(sizeDp = 64)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Oryn",
                                style = MaterialTheme.typography.headlineMedium,
                                color = OrynInk
                            )
                        }
                    }

                    // Floating pill: Faith
                    WelcomeFloatingPill(
                        label = "Faith",
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 12.dp, top = 16.dp)
                            .graphicsLayer { translationY = faithFloatY * density.density }
                    )

                    // Floating pill: Life
                    WelcomeFloatingPill(
                        label = "Life",
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 16.dp, top = 8.dp)
                            .graphicsLayer { translationY = lifeFloatY * density.density }
                    )

                    // Floating pill: Connection
                    WelcomeFloatingPill(
                        label = "Connection",
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 2.dp, top = 66.dp)
                            .graphicsLayer { translationY = connectionFloatY * density.density }
                    )

                    // Caption at bottom of hero card
                    Text(
                        text = "Different stories. Shared intention.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrynUmber,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "A connection with deeper\nroots.",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 31.sp,
                    lineHeight = 38.sp
                ),
                color = OrynInk,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Start with the basics, then complete your profile",
                style = MaterialTheme.typography.bodyMedium,
                color = OrynUmber,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Primary CTA: Create an account
            Button(
                onClick = onCreateAccount,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrynEspresso,
                    contentColor = OrynCream
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("welcome_create_account_button")
            ) {
                Text(
                    text = "Create an account",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary link: Sign in
            TextButton(
                onClick = onSignIn,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("welcome_sign_in_button")
            ) {
                Text(
                    text = "Sign in",
                    style = MaterialTheme.typography.titleMedium,
                    color = OrynInk
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Compact Instant Demo Entry (Maya / Omar)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrynSelectableChip(
                    label = "Demo as Maya",
                    selected = false,
                    onClick = { onEnterInteractiveDemo(DemoPersona.MAYA) },
                    modifier = Modifier.testTag("welcome_demo_maya_chip")
                )
                OrynSelectableChip(
                    label = "Demo as Omar",
                    selected = false,
                    onClick = { onEnterInteractiveDemo(DemoPersona.OMAR) },
                    modifier = Modifier.testTag("welcome_demo_omar_chip")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Terms & Privacy Policy footer
            val termsAnnotated = buildAnnotatedString {
                append("By continuing, you agree to our ")
                withStyle(SpanStyle(color = OrynUmber, textDecoration = TextDecoration.Underline)) {
                    append("Terms")
                }
                append(" and ")
                withStyle(SpanStyle(color = OrynUmber, textDecoration = TextDecoration.Underline)) {
                    append("Privacy Policy")
                }
                append(". For people aged 18 and over.")
            }
            Text(
                text = termsAnnotated,
                style = MaterialTheme.typography.bodySmall,
                color = OrynMutedTaupe,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clickable { activePolicySheet = "Terms & Privacy Policy" }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }

    if (activePolicySheet != null) {
        ModalBottomSheet(
            onDismissRequest = { activePolicySheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = OrynCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Oryn Terms & Privacy Charter",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OrynInk
                )
                Text(
                    text = "1. Adults 18+ Only: Oryn is exclusively for adults seeking meaningful connections, shared values, and deliberate beginnings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynUmber
                )
                Text(
                    text = "2. Privacy Halo & Discretion: Exact GPS coordinates, phone numbers, and verification photos stay private inside 256-bit encrypted storage and never appear on public discovery cards.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynUmber
                )
                Text(
                    text = "3. Respect & Zero Ghosting: Members commit to honest representation, thoughtful dialogue, and warm Kind Closure when parting ways.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynUmber
                )
                Spacer(modifier = Modifier.height(4.dp))
                OrynPrimaryButton(
                    text = "I Understand",
                    onClick = { activePolicySheet = null },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun WelcomeFloatingPill(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = OrynSurfacePure,
        border = BorderStroke(1.dp, OrynOutline.copy(alpha = 0.85f)),
        shadowElevation = 2.dp,
        modifier = modifier.shadow(2.dp, RoundedCornerShape(50))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = OrynInk,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
