package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.IdDocumentType
import com.example.domain.model.IdVerificationTelemetry
import com.example.ui.theme.OrynAmber
import com.example.ui.theme.OrynAmberSoft
import com.example.ui.theme.OrynBurntOrange
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynScannerBackdrop
import com.example.ui.theme.OrynScannerFrame
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdentityScannerCard(
    telemetry: IdVerificationTelemetry,
    onSelectDocumentType: (IdDocumentType) -> Unit,
    onCaptureDocument: () -> Unit,
    onCaptureSelfie: () -> Unit,
    onToggleLowLightIssue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "idScannerBeam")
    val beamProgress by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanBeam"
    )

    val allSensorsReady = !telemetry.simulateLowLightIssue &&
        telemetry.lightingScore >= 0.75f &&
        telemetry.glareScore <= 0.2f &&
        telemetry.distanceAligned &&
        telemetry.mrzOrBarcodeDetected

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Document Type Selector
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IdDocumentType.entries.forEach { docType ->
                OrynSelectableChip(
                    label = docType.label,
                    selected = telemetry.documentType == docType,
                    onClick = { onSelectDocumentType(docType) },
                    modifier = Modifier.testTag("id_doc_type_${docType.name.lowercase()}")
                )
            }
        }

        // Simulated Live Camera Viewfinder HUD
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = OrynScannerBackdrop,
            border = BorderStroke(1.5.dp, if (allSensorsReady) OrynSage else OrynAmber),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = OrynScannerFrame,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                telemetry.status == "verified" -> "DOCUMENT VERIFIED"
                                telemetry.capturingBackSide -> "${telemetry.documentType.label.uppercase()} • BACK SIDE"
                                else -> "${telemetry.documentType.label.uppercase()} • FRONT"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynScannerFrame
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (allSensorsReady) OrynSage.copy(alpha = 0.25f) else OrynAmber.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = if (allSensorsReady) "ALIGNMENT LOCKED" else "ADJUST LIGHTING",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (allSensorsReady) Color(0xFF9DE0B8) else Color(0xFFFFD38B),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Viewfinder Canvas with Corner Brackets, Ghost Silhouette & Scan Beam
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF251D1A))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val padX = size.width * 0.11f
                        val padY = size.height * 0.14f
                        val rectW = size.width - padX * 2f
                        val rectH = size.height - padY * 2f
                        val bracketLen = 22.dp.toPx()
                        val bracketStroke = 3.dp.toPx()
                        val bracketColor = if (allSensorsReady) Color(0xFF7ED9A4) else OrynBurntOrange

                        // Ghost document silhouette
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.07f),
                            topLeft = Offset(padX + 10.dp.toPx(), padY + 10.dp.toPx()),
                            size = Size(rectW - 20.dp.toPx(), rectH - 20.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )

                        // Corner Brackets (TL, TR, BL, BR)
                        drawLine(bracketColor, Offset(padX, padY), Offset(padX + bracketLen, padY), bracketStroke)
                        drawLine(bracketColor, Offset(padX, padY), Offset(padX, padY + bracketLen), bracketStroke)

                        drawLine(bracketColor, Offset(padX + rectW, padY), Offset(padX + rectW - bracketLen, padY), bracketStroke)
                        drawLine(bracketColor, Offset(padX + rectW, padY), Offset(padX + rectW, padY + bracketLen), bracketStroke)

                        drawLine(bracketColor, Offset(padX, padY + rectH), Offset(padX + bracketLen, padY + rectH), bracketStroke)
                        drawLine(bracketColor, Offset(padX, padY + rectH), Offset(padX, padY + rectH - bracketLen), bracketStroke)

                        drawLine(bracketColor, Offset(padX + rectW, padY + rectH), Offset(padX + rectW - bracketLen, padY + rectH), bracketStroke)
                        drawLine(bracketColor, Offset(padX + rectW, padY + rectH), Offset(padX + rectW, padY + rectH - bracketLen), bracketStroke)

                        // Animated Scan Line
                        val beamY = padY + rectH * beamProgress
                        drawLine(
                            color = bracketColor.copy(alpha = 0.75f),
                            start = Offset(padX + 8.dp.toPx(), beamY),
                            end = Offset(padX + rectW - 8.dp.toPx(), beamY),
                            strokeWidth = 2.dp.toPx()
                        )
                    }

                    // ID Ghost Silhouette Card Interior Details
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        if (telemetry.status == "verified") {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Verified",
                                tint = Color(0xFF7ED9A4),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Encrypted Capture Complete",
                                style = MaterialTheme.typography.titleMedium,
                                color = OrynScannerFrame
                            )
                            Text(
                                text = "Vault SHA: ${telemetry.vaultHash.take(14)}…",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Face,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (telemetry.capturingBackSide) {
                                            "Align Barcode / MRZ Side"
                                        } else {
                                            "Align Photo ID Inside Frame"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OrynScannerFrame
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = telemetry.documentType.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Real-Time Sensor Telemetry Pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SensorHudPill(
                        label = "Lighting ${(telemetry.lightingScore * 100).roundToInt()}%",
                        ok = telemetry.lightingScore >= 0.75f
                    )
                    SensorHudPill(
                        label = "Glare ${(telemetry.glareScore * 100).roundToInt()}%",
                        ok = telemetry.glareScore <= 0.2f
                    )
                    SensorHudPill(
                        label = if (telemetry.distanceAligned) "Distance OK" else "Move Closer",
                        ok = telemetry.distanceAligned
                    )
                    SensorHudPill(
                        label = if (telemetry.mrzOrBarcodeDetected) "MRZ / Barcode Locked" else "Scanning MRZ…",
                        ok = telemetry.mrzOrBarcodeDetected
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OrynPrimaryButton(
                        text = when {
                            telemetry.status == "verified" -> "Re-Scan Document"
                            telemetry.capturingBackSide -> "Capture Back Side"
                            else -> "Capture Front Side"
                        },
                        leadingIcon = Icons.Filled.CameraAlt,
                        containerColor = OrynTerracotta,
                        onClick = onCaptureDocument,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("capture_id_document_button")
                    )
                }
            }
        }

        // Edge-Case Sensor Tester + Selfie Alignment Row
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OrynOutlinedButton(
                text = if (telemetry.simulateLowLightIssue) "Fix Sensor Lighting" else "Test Glare / Light Warn",
                leadingIcon = Icons.Filled.WbSunny,
                onClick = onToggleLowLightIssue,
                modifier = Modifier
                    .weight(1f)
                    .testTag("toggle_low_light_sensor_button")
            )
            OrynOutlinedButton(
                text = if (telemetry.selfieCaptured) "Selfie Aligned ✓" else "Selfie Frame Check",
                leadingIcon = Icons.Filled.QrCodeScanner,
                onClick = onCaptureSelfie,
                modifier = Modifier
                    .weight(1f)
                    .testTag("capture_selfie_frame_button")
            )
        }

        // Bank-Grade 256-Bit Encryption Assurance
        OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = OrynSageSoft,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = OrynSage, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "256-Bit Encrypted Identity Vault",
                        style = MaterialTheme.typography.titleSmall,
                        color = OrynInk,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Your Verified Member Badge appears on your profile; raw ID scans are never shared publicly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                }
            }
        }
    }
}

@Composable
private fun SensorHudPill(label: String, ok: Boolean) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (ok) OrynSageSoft.copy(alpha = 0.18f) else OrynAmberSoft.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, if (ok) Color(0xFF7ED9A4).copy(alpha = 0.5f) else OrynAmber)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = if (ok) Color(0xFF7ED9A4) else Color(0xFFFFD38B),
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = OrynCream
            )
        }
    }
}
