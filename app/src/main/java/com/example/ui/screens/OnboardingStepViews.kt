package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.PhoneNumberFormatter
import com.example.domain.catalog.FaithTierSelection
import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.model.IdDocumentType
import com.example.domain.model.IdVerificationTelemetry
import com.example.domain.model.MapboxPlace
import com.example.domain.model.PhotoStorySlot
import com.example.ui.components.IdentityScannerCard
import com.example.ui.components.MapboxRadiusPickerCard
import com.example.ui.components.OrynCountryPickerSheet
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynHeightSliderSheet
import com.example.ui.components.OrynInputField
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.components.OrynVerifiedBadge
import com.example.ui.components.resolveOrynImageModel
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynOutlineStrong
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynSurfacePure
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.PhoneOtpUiState
import kotlin.math.roundToInt

private fun maskPhoneNumberForDisplay(rawPhone: String): String {
    val clean = PhoneNumberFormatter.normalizeToE164(rawPhone) ?: rawPhone.trim()
    if (clean.length <= 6) return clean.ifBlank { "+44 •••••• 0123" }
    val prefix = clean.take(3)
    val suffix = clean.takeLast(4)
    return "$prefix ••••• $suffix"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingPhoneStepView(
    otpState: PhoneOtpUiState,
    phoneAlreadyVerified: Boolean,
    activity: Activity?,
    onChannelChange: (String) -> Unit,
    onUpdatePhoneAndResend: (String) -> Unit,
    onSendOtp: () -> Unit,
    onOtpChange: (String) -> Unit,
    onVerifyAndAdvance: () -> Unit,
    onUsePasskey: () -> Unit,
    onSkipLater: () -> Unit
) {
    var showEditPhone by remember { mutableStateOf(false) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }
    var selectedCountry by remember {
        mutableStateOf(OrynCountriesCatalog.findByIsoOrName("GBR") ?: OrynCountriesCatalog.allCountries.first())
    }
    var editLocalPhone by remember { mutableStateOf("7700 900123") }

    val channelTitle = when (otpState.channel) {
        "whatsapp" -> "WhatsApp"
        "voice" -> "Voice Call"
        else -> "SMS"
    }
    val nextChannelOption = when (otpState.channel) {
        "sms" -> "whatsapp" to "Send via WhatsApp"
        "whatsapp" -> "voice" to "Send via Voice Call"
        else -> "sms" to "Send via SMS"
    }
    val maskedPhone = remember(otpState.phoneNumber) {
        maskPhoneNumberForDisplay(otpState.phoneNumber)
    }

    // Subheader: Shield Step 2 of 4 • Phone Verification   Secure Gateway
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = OrynTerracotta,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Step 2 of 4 • Phone Verification",
                style = MaterialTheme.typography.labelMedium,
                color = OrynTerracotta
            )
        }
        Text(
            text = "Secure Gateway",
            style = MaterialTheme.typography.labelMedium,
            color = OrynMutedTaupe
        )
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = "Verify your contact details.",
        style = MaterialTheme.typography.headlineLarge,
        color = OrynInk
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "We've sent a 6-digit verification code via $channelTitle to verify your mobile number and keep our community secure and authentic.",
        style = MaterialTheme.typography.bodyMedium,
        color = OrynUmber
    )
    Spacer(modifier = Modifier.height(16.dp))

    if (otpState.verified || phoneAlreadyVerified) {
        OrynVerifiedBadge(label = "Phone Number Verified")
        Spacer(modifier = Modifier.height(12.dp))
    }

    // Main Verification Code Card
    OrynEditorialCard(
        containerColor = OrynAlabaster,
        borderColor = OrynOutline,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OrynTerracottaSoft,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Smartphone,
                            contentDescription = null,
                            tint = OrynEspresso,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$channelTitle Verification Code",
                        style = MaterialTheme.typography.titleMedium,
                        color = OrynInk,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Sent to $maskedPhone",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                }
                Text(
                    text = if (showEditPhone) "Done" else "Edit",
                    style = MaterialTheme.typography.labelLarge,
                    color = OrynTerracotta,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showEditPhone = !showEditPhone }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("edit_phone_inline_button")
                )
            }

            if (showEditPhone) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = OrynSurfacePure,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showCountryPicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(selectedCountry.flag, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(selectedCountry.dialCode, style = MaterialTheme.typography.labelLarge, color = OrynInk)
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = OrynUmber, modifier = Modifier.size(16.dp))
                        }
                    }

                    OutlinedTextField(
                        value = editLocalPhone,
                        onValueChange = { editLocalPhone = it.take(20) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        placeholder = { Text("7700 900123") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OrynEspresso,
                            unfocusedBorderColor = OrynOutline,
                            focusedContainerColor = OrynSurfacePure,
                            unfocusedContainerColor = OrynSurfacePure
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("phone_number_input")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OrynOutlinedButton(
                    text = "Update & Send New Code",
                    onClick = {
                        val combined = if (editLocalPhone.trim().startsWith("+")) {
                            editLocalPhone.trim()
                        } else {
                            "${selectedCountry.dialCode}${editLocalPhone.filter(Char::isDigit).trimStart('0')}"
                        }
                        onUpdatePhoneAndResend(combined)
                        showEditPhone = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 6-Digit Rounded OTP Digit Boxes
            BasicTextField(
                value = otpState.otpCode,
                onValueChange = onOtpChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("otp_code_input"),
                decorationBox = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (index in 0 until 6) {
                            val char = otpState.otpCode.getOrNull(index)
                            val isFocusedBox = otpState.otpCode.length == index ||
                                (otpState.otpCode.length == 6 && index == 5)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = OrynSurfacePure,
                                border = BorderStroke(
                                    width = if (isFocusedBox) 1.6.dp else 1.dp,
                                    color = if (isFocusedBox) OrynEspresso else OrynOutline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = char?.toString() ?: "•",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (char != null) OrynInk else OrynMutedTaupe
                                    )
                                }
                            }
                        }
                    }
                }
            )

            otpState.sandboxOtpHint?.let { hint ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OrynLinen,
                    border = BorderStroke(1.dp, OrynOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOtpChange(hint) }
                        .testTag("onboarding_fill_sandbox_otp_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Demo OTP: $hint",
                            style = MaterialTheme.typography.labelMedium,
                            color = OrynInk
                        )
                        Text(
                            text = "Tap to fill",
                            style = MaterialTheme.typography.labelMedium,
                            color = OrynTerracotta,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Countdown + Channel Switch Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = otpState.countdownSeconds == 0 && !otpState.isSending && activity != null) {
                            onSendOtp()
                        }
                        .padding(vertical = 4.dp)
                        .testTag("send_otp_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = OrynUmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val secText = if (otpState.countdownSeconds > 0) {
                        "Resend code in 0:${otpState.countdownSeconds.toString().padStart(2, '0')}"
                    } else {
                        "Resend code"
                    }
                    Text(
                        text = secText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (otpState.countdownSeconds == 0) OrynEspresso else OrynUmber,
                        fontWeight = if (otpState.countdownSeconds == 0) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onChannelChange(nextChannelOption.first) }
                        .padding(vertical = 4.dp)
                        .testTag("switch_otp_channel_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = OrynTerracotta,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = nextChannelOption.second,
                        style = MaterialTheme.typography.labelMedium,
                        color = OrynTerracotta,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Privacy & Safety First card
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OrynLinen,
        border = BorderStroke(1.dp, OrynOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = OrynTerracottaSoft,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = OrynEspresso,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Privacy & Safety First",
                    style = MaterialTheme.typography.titleMedium,
                    color = OrynInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Your phone number is strictly private. It is only used for account security and recovery, and is never displayed on your public profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynUmber
                )
            }
        }
    }

    if (!otpState.errorMessage.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = OrynCrimsonSoft,
            border = BorderStroke(1.dp, OrynCrimson.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = otpState.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = OrynCrimson,
                modifier = Modifier.padding(12.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Primary CTA: Verify and Continue ->
    Button(
        onClick = onVerifyAndAdvance,
        enabled = !otpState.isVerifying,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = OrynEspresso,
            contentColor = OrynCream
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .minimumInteractiveComponentSize()
            .testTag("verify_otp_button")
    ) {
        if (otpState.isVerifying) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = OrynCream,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = "Verify and Continue",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Footer links: Use Passkey • Having trouble? Get help
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onUsePasskey() }
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("use_passkey_phone_step")
        ) {
            Icon(
                imageVector = Icons.Outlined.SentimentSatisfied,
                contentDescription = null,
                tint = OrynUmber,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Use Passkey",
                style = MaterialTheme.typography.labelMedium,
                color = OrynInk
            )
        }

        Text("  •  ", color = OrynMutedTaupe)

        Text(
            text = "Having trouble? Get help",
            style = MaterialTheme.typography.labelMedium,
            color = OrynUmber,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { showHelpSheet = true }
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("skip_otp_for_now")
        )
    }

    if (showCountryPicker) {
        OrynCountryPickerSheet(
            title = "Select Country & Dial Code",
            selectedIsoCodes = setOf(selectedCountry.iso3),
            onDismiss = { showCountryPicker = false },
            onSelectCountry = { selectedCountry = it }
        )
    }

    if (showHelpSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHelpSheet = false },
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
                    text = "Verification Options",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OrynInk
                )
                Text(
                    text = "Switch between SMS, WhatsApp, or automated Voice Call anytime, or finish phone verification later in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynUmber
                )
                OrynOutlinedButton(
                    text = "Send Automated Voice Call Instead",
                    onClick = {
                        onChannelChange("voice")
                        showHelpSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OrynPrimaryButton(
                    text = "Verify Phone Later & Continue",
                    onClick = {
                        showHelpSheet = false
                        onSkipLater()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun OnboardingCovenantStepView(
    covenantAccepted: Boolean,
    onToggleCovenant: (Boolean) -> Unit
) {
    Text(
        text = "The Community Covenant",
        style = MaterialTheme.typography.headlineLarge,
        color = OrynInk
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Oryn is a sanctuary for purpose-driven adults seeking meaningful connections, shared values, and deliberate beginnings.",
        style = MaterialTheme.typography.bodyMedium,
        color = OrynUmber
    )
    Spacer(modifier = Modifier.height(16.dp))

    val pledges = listOf(
        Triple(Icons.Filled.VerifiedUser, "Authenticity First", "Every member represents themselves honestly with verified identity and recent portraits."),
        Triple(Icons.Filled.Shield, "Emotional Safety", "Respectful boundaries, kind communication, and zero tolerance for harassment or pressure."),
        Triple(Icons.Filled.Lock, "Absolute Discretion", "Profiles and personal locations stay protected inside a masked privacy halo."),
        Triple(Icons.Filled.Favorite, "Zero Ghosting Ethic", "When a path diverges, we close conversations warmly using Kind Closure micro-interactions.")
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        pledges.forEach { (icon, title, body) ->
            OrynEditorialCard(containerColor = OrynAlabaster, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = OrynTerracottaSoft,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = OrynEspresso, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(body, style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (covenantAccepted) OrynSageSoft else OrynLinen,
        border = BorderStroke(1.dp, if (covenantAccepted) OrynSage else OrynOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onToggleCovenant(!covenantAccepted) }
            .testTag("covenant_accept_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = covenantAccepted,
                onCheckedChange = onToggleCovenant,
                colors = CheckboxDefaults.colors(checkedColor = OrynEspresso, checkmarkColor = OrynCream)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "I affirm the Oryn Community Covenant for authentic, kind, and unhurried dialogue.",
                style = MaterialTheme.typography.titleSmall,
                color = OrynInk
            )
        }
    }
}

@Composable
fun OnboardingIdentityStepView(
    telemetry: IdVerificationTelemetry,
    onSelectDocumentType: (IdDocumentType) -> Unit,
    onCaptureDocument: () -> Unit,
    onCaptureSelfie: () -> Unit,
    onToggleLowLightIssue: () -> Unit,
    onContinueToPhotos: () -> Unit,
    onSkipLater: () -> Unit
) {
    var showGovIdScanner by remember { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Outlined.VerifiedUser,
            contentDescription = null,
            tint = OrynTerracotta,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "STEP 3 OF 4 • VERIFICATION",
            style = MaterialTheme.typography.labelSmall,
            color = OrynTerracotta
        )
    }

    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Verify your identity",
        style = MaterialTheme.typography.headlineLarge,
        color = OrynInk
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Help keep our community authentic and secure by verifying your profile with a quick photo match.",
        style = MaterialTheme.typography.bodyMedium,
        color = OrynUmber
    )
    Spacer(modifier = Modifier.height(16.dp))

    // Dashed Viewfinder Card with Corner Alignment Brackets
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = OrynLinen,
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 1.4.dp.toPx()
                val dash = 6.dp.toPx()
                drawRoundRect(
                    color = OrynOutlineStrong,
                    topLeft = Offset(10.dp.toPx(), 10.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(
                        size.width - 20.dp.toPx(),
                        size.height - 20.dp.toPx()
                    ),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = Stroke(
                        width = strokePx,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash), 0f)
                    )
                )

                val inset = 22.dp.toPx()
                val arm = 18.dp.toPx()
                val bracketColor = if (telemetry.selfieCaptured) OrynSage else OrynEspresso
                val bracketStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)

                // Top-left bracket
                drawPath(Path().apply {
                    moveTo(inset, inset + arm)
                    lineTo(inset, inset)
                    lineTo(inset + arm, inset)
                }, color = bracketColor, style = bracketStroke)

                // Top-right bracket
                drawPath(Path().apply {
                    moveTo(size.width - inset - arm, inset)
                    lineTo(size.width - inset, inset)
                    lineTo(size.width - inset, inset + arm)
                }, color = bracketColor, style = bracketStroke)

                // Bottom-left bracket
                drawPath(Path().apply {
                    moveTo(inset, size.height - inset - arm)
                    lineTo(inset, size.height - inset)
                    lineTo(inset + arm, size.height - inset)
                }, color = bracketColor, style = bracketStroke)

                // Bottom-right bracket
                drawPath(Path().apply {
                    moveTo(size.width - inset - arm, size.height - inset)
                    lineTo(size.width - inset, size.height - inset)
                    lineTo(size.width - inset, size.height - inset - arm)
                }, color = bracketColor, style = bracketStroke)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(if (telemetry.selfieCaptured) OrynSageSoft else OrynAlabaster)
                            .border(
                                width = 1.5.dp,
                                color = if (telemetry.selfieCaptured) OrynSage else OrynOutlineStrong,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (telemetry.selfieCaptured) Icons.Filled.CheckCircle else Icons.Outlined.Face,
                            contentDescription = "Face alignment frame",
                            tint = if (telemetry.selfieCaptured) OrynSage else OrynEspresso,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = OrynEspresso,
                        modifier = Modifier
                            .offset(x = 2.dp, y = (-2).dp)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = OrynCream,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (telemetry.selfieCaptured) {
                        "Face match verified"
                    } else {
                        "Align your face within the frame"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = OrynInk,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (telemetry.selfieCaptured) {
                        "Encrypted inside Oryn's 256-bit security vault."
                    } else {
                        "Position your face in the center and ensure even lighting."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynUmber,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 1-2-3 Guidelines Card
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OrynLinen,
        border = BorderStroke(1.dp, OrynOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf(
                "1" to "Look straight at the camera with eyes open",
                "2" to "Keep good lighting and avoid shadows",
                "3" to "Match a relaxed, neutral expression"
            ).forEach { (num, text) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = OrynTerracottaSoft,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = num,
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynEspresso,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrynInk
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Privacy Assured Card
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OrynLinen,
        border = BorderStroke(1.dp, OrynOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = OrynEspresso,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Privacy Assured",
                    style = MaterialTheme.typography.titleSmall,
                    color = OrynInk,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Your verification photo is used solely by our security team to confirm authenticity and is never displayed on your public profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynUmber
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        TextButton(
            onClick = { showGovIdScanner = !showGovIdScanner }
        ) {
            Text(
                text = if (showGovIdScanner) "Hide Government ID Scanner" else "Or scan Government ID (National ID / Passport)",
                style = MaterialTheme.typography.labelMedium,
                color = OrynTerracotta
            )
        }
    }

    if (showGovIdScanner) {
        Spacer(modifier = Modifier.height(6.dp))
        IdentityScannerCard(
            telemetry = telemetry,
            onSelectDocumentType = onSelectDocumentType,
            onCaptureDocument = onCaptureDocument,
            onCaptureSelfie = onCaptureSelfie,
            onToggleLowLightIssue = onToggleLowLightIssue
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Primary CTA: Take Verification Photo ->
    Button(
        onClick = {
            if (!telemetry.selfieCaptured) {
                onCaptureSelfie()
            }
            onContinueToPhotos()
        },
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = OrynEspresso,
            contentColor = OrynCream
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .minimumInteractiveComponentSize()
            .testTag("take_verification_photo_button")
    ) {
        Text(
            text = if (telemetry.selfieCaptured || telemetry.status == "verified") {
                "Verified • Continue to Photos"
            } else {
                "Take Verification Photo"
            },
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        TextButton(
            onClick = onSkipLater,
            modifier = Modifier.testTag("skip_identity_button")
        ) {
            Text(
                text = "Skip for now • Do this later",
                style = MaterialTheme.typography.bodySmall,
                color = OrynUmber
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnboardingVisualStoryStepView(
    slots: List<PhotoStorySlot>,
    defaultPortraitUrl: String,
    onPickPhotoForSlot: (Int) -> Unit,
    onApplyPresetForSlot: (Int, String, String) -> Unit,
    onCaptionChanged: (Int, String) -> Unit,
    onSaveAndContinue: () -> Unit
) {
    var editingSlotIndex by remember { mutableIntStateOf(0) }
    var zoomScale by remember { mutableFloatStateOf(1.08f) }
    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    var showPhotoSheet by remember { mutableStateOf(false) }

    val coverSlot = slots.firstOrNull() ?: PhotoStorySlot(0)
    val coverModel = remember(coverSlot.url) { resolveOrynImageModel(coverSlot.url) }
    val activeSlot = slots.getOrNull(editingSlotIndex) ?: coverSlot

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Shape your first impression.",
            style = MaterialTheme.typography.headlineLarge,
            color = OrynInk,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Your primary photo appears across discovery cards. Choose a clear, warm solo portrait.",
            style = MaterialTheme.typography.bodyMedium,
            color = OrynUmber,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Circular Framing Preview with Optimal Framing Pill
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier.padding(bottom = 14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = OrynLinen,
                border = BorderStroke(1.5.dp, OrynOutlineStrong),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(230.dp)
                    .clickable { showPhotoSheet = true }
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverModel != null) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = "Primary profile portrait",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    rotationZ = rotationDegrees
                                }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .border(1.5.dp, OrynOutlineStrong, CircleShape)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = OrynCream,
                border = BorderStroke(1.dp, OrynOutline),
                shadowElevation = 2.dp,
                modifier = Modifier.offset(y = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = OrynTerracotta,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Optimal Framing",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrynInk,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Zoom Slider Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ZoomOut,
                contentDescription = "Zoom out",
                tint = OrynUmber,
                modifier = Modifier
                    .size(22.dp)
                    .clickable { zoomScale = (zoomScale - 0.15f).coerceAtLeast(1.0f) }
            )
            Slider(
                value = zoomScale,
                onValueChange = { zoomScale = it },
                valueRange = 1.0f..2.2f,
                colors = SliderDefaults.colors(
                    thumbColor = OrynEspresso,
                    activeTrackColor = OrynTerracotta,
                    inactiveTrackColor = OrynSand
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("photo_zoom_slider")
            )
            Icon(
                imageVector = Icons.Outlined.ZoomIn,
                contentDescription = "Zoom in",
                tint = OrynUmber,
                modifier = Modifier
                    .size(22.dp)
                    .clickable { zoomScale = (zoomScale + 0.15f).coerceAtMost(2.2f) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Rotate 90° and Auto Center Pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { rotationDegrees = (rotationDegrees + 90f) % 360f }
                    .testTag("photo_rotate_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.RotateRight,
                        contentDescription = null,
                        tint = OrynEspresso,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Rotate 90°",
                        style = MaterialTheme.typography.labelLarge,
                        color = OrynInk
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        zoomScale = 1.0f
                        rotationDegrees = 0f
                    }
                    .testTag("photo_auto_center_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CenterFocusWeak,
                        contentDescription = null,
                        tint = OrynEspresso,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Auto Center",
                        style = MaterialTheme.typography.labelLarge,
                        color = OrynInk
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Intentional framing tips Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = OrynLinen,
            border = BorderStroke(1.dp, OrynOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = CircleShape,
                    color = OrynTerracottaSoft,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.WbSunny,
                            contentDescription = null,
                            tint = OrynEspresso,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Intentional framing tips",
                        style = MaterialTheme.typography.headlineSmall,
                        color = OrynInk
                    )
                    listOf(
                        "Face clearly visible and well-lit",
                        "Natural morning or soft ambient light",
                        "Genuine smile or welcoming expression"
                    ).forEach { tip ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = OrynTerracotta,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Primary CTA: Save and Continue
        Button(
            onClick = {
                if (coverSlot.url.isBlank()) {
                    onApplyPresetForSlot(0, defaultPortraitUrl, "Primary portrait")
                }
                onSaveAndContinue()
            },
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OrynEspresso,
                contentColor = OrynCream
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .minimumInteractiveComponentSize()
                .testTag("photos_save_continue_button")
        ) {
            Text(
                text = "Save and Continue",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Secondary CTA: Choose another photo
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = OrynLinen,
            border = BorderStroke(1.dp, OrynOutline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(RoundedCornerShape(28.dp))
                .clickable { showPhotoSheet = true }
                .minimumInteractiveComponentSize()
                .testTag("photos_choose_another_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "Choose another photo",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                    color = OrynInk
                )
            }
        }
    }

    if (showPhotoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPhotoSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = OrynCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose Portrait & Story Slots",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OrynInk
                )
                Text(
                    text = "Pick from your device gallery or select a sample portrait for any of your 6 visual story slots.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynUmber
                )

                // 3x2 Story Slots
                for (row in 0..1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (col in 0..2) {
                            val idx = row * 3 + col
                            val slot = slots.getOrNull(idx) ?: PhotoStorySlot(idx)
                            val isFocused = editingSlotIndex == idx
                            val model = remember(slot.url) { resolveOrynImageModel(slot.url) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.78f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isFocused) OrynTerracottaSoft else OrynLinen)
                                    .border(
                                        width = if (isFocused) 2.dp else 1.dp,
                                        color = if (isFocused) OrynEspresso else OrynOutline,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { editingSlotIndex = idx }
                                    .testTag("photo_story_slot_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (model != null) {
                                    AsyncImage(
                                        model = model,
                                        contentDescription = "Story photo ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = OrynInk.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = if (idx == 0) "Cover" else "#${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OrynCream,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Filled.AddAPhoto,
                                            contentDescription = "Add slot ${idx + 1}",
                                            tint = OrynTerracotta,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (idx == 0) "Cover" else "Slot ${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OrynUmber
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OrynOutlinedButton(
                    text = "Open Android Photo Picker (Slot #${editingSlotIndex + 1})",
                    leadingIcon = Icons.Filled.AddAPhoto,
                    onClick = { onPickPhotoForSlot(editingSlotIndex) },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Sample Portraits",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynTerracotta
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("Maya Studio", "drawable://img_maya_portrait", "Morning espresso & studio sketches"),
                        Triple("Omar Terrace", "drawable://img_omar_portrait", "Afternoon architectural field walk"),
                        Triple("Soraya Light", "drawable://img_soraya_portrait", "Quiet tea & botanical reading"),
                        Triple("Daniel Glasshouse", "drawable://img_daniel_portrait", "Golden hour conservatory walk")
                    ).forEach { (label, uri, cap) ->
                        OrynSelectableChip(
                            label = label,
                            selected = activeSlot.url == uri,
                            onClick = { onApplyPresetForSlot(editingSlotIndex, uri, cap) }
                        )
                    }
                }

                OrynInputField(
                    label = "Photo Story Caption",
                    value = activeSlot.caption,
                    onValueChange = { onCaptionChanged(editingSlotIndex, it.take(120)) },
                    placeholder = "Describe the context behind this moment...",
                    testTag = "photo_slot_caption_input"
                )

                OrynPrimaryButton(
                    text = "Done Framing",
                    onClick = { showPhotoSheet = false },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingFaithStepView(
    selection: FaithTierSelection,
    onSelectionChange: (FaithTierSelection) -> Unit
) {
    Text(
        text = "Nuanced Faith & Worldview",
        style = MaterialTheme.typography.headlineLarge,
        color = OrynInk
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Specify your tradition, branch, and school of thought. Choosing 'Other' requires a brief write-in so partners understand your path.",
        style = MaterialTheme.typography.bodyMedium,
        color = OrynUmber
    )
    Spacer(modifier = Modifier.height(14.dp))
    com.example.ui.components.MultilingualWorldviewResolverCard(
        selection = selection,
        onSelectionChange = onSelectionChange
    )
    Spacer(modifier = Modifier.height(16.dp))

    Text("1. Faith Tradition / Worldview", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OrynFaithCatalog.tier1Traditions.forEach { t ->
            OrynSelectableChip(
                label = t,
                selected = selection.tradition == t,
                onClick = {
                    val defaultBranch = OrynFaithCatalog.branchesFor(t).firstOrNull() ?: "Other"
                    val defaultSchool = OrynFaithCatalog.schoolsFor(defaultBranch).firstOrNull() ?: "Other"
                    onSelectionChange(
                        selection.copy(
                            tradition = t,
                            branch = defaultBranch,
                            schoolOfThought = defaultSchool
                        )
                    )
                },
                modifier = Modifier.testTag("faith_tier1_${t.lowercase()}")
            )
        }
    }
    if (selection.tradition == "Other") {
        Spacer(modifier = Modifier.height(10.dp))
        OrynInputField(
            label = "Specify Faith / Worldview (Required)",
            value = selection.customTraditionWriteIn,
            onValueChange = { onSelectionChange(selection.copy(customTraditionWriteIn = it.take(80))) },
            placeholder = "e.g. Unitarian Universalist or Interfaith Ethics",
            testTag = "faith_other_tradition_input"
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text("2. Branch / Tradition", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    val branches = remember(selection.tradition) { OrynFaithCatalog.branchesFor(selection.tradition) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        branches.forEach { b ->
            OrynSelectableChip(
                label = b,
                selected = selection.branch == b,
                onClick = {
                    val defaultSchool = OrynFaithCatalog.schoolsFor(b).firstOrNull() ?: "Other"
                    onSelectionChange(selection.copy(branch = b, schoolOfThought = defaultSchool))
                }
            )
        }
    }
    if (selection.branch == "Other") {
        Spacer(modifier = Modifier.height(10.dp))
        OrynInputField(
            label = "Specify Branch (Required)",
            value = selection.customBranchWriteIn,
            onValueChange = { onSelectionChange(selection.copy(customBranchWriteIn = it.take(80))) },
            placeholder = "Describe your tradition or branch...",
            testTag = "faith_other_branch_input"
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text("3. School of Thought / Practice", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    val schools = remember(selection.branch) { OrynFaithCatalog.schoolsFor(selection.branch) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        schools.forEach { s ->
            OrynSelectableChip(
                label = s,
                selected = selection.schoolOfThought == s,
                onClick = { onSelectionChange(selection.copy(schoolOfThought = s)) }
            )
        }
    }
    if (selection.schoolOfThought == "Other") {
        Spacer(modifier = Modifier.height(10.dp))
        OrynInputField(
            label = "Specify School of Thought (Required)",
            value = selection.customSchoolWriteIn,
            onValueChange = { onSelectionChange(selection.copy(customSchoolWriteIn = it.take(80))) },
            placeholder = "Describe your practice or school of thought...",
            testTag = "faith_other_school_input"
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text("Practice Cadence", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OrynFaithCatalog.practiceCadences.forEach { p ->
            OrynSelectableChip(
                label = p,
                selected = selection.practiceCadence == p,
                onClick = { onSelectionChange(selection.copy(practiceCadence = p)) }
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text("Dietary Living", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OrynFaithCatalog.dietaryOptions.forEach { d ->
            OrynSelectableChip(
                label = d,
                selected = selection.dietaryLiving == d,
                onClick = { onSelectionChange(selection.copy(dietaryLiving = d)) }
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text("Daily Reflection Habit", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OrynFaithCatalog.reflectionHabits.forEach { h ->
            OrynSelectableChip(
                label = h,
                selected = selection.reflectionHabit == h,
                onClick = { onSelectionChange(selection.copy(reflectionHabit = h)) }
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    com.example.ui.components.StructuredBeliefsAndIntentionsSection(
        selection = selection,
        onSelectionChange = onSelectionChange
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingAboutStepView(
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    ageText: String,
    onAgeChange: (String) -> Unit,
    gender: String,
    onGenderChange: (String) -> Unit,
    lifeChapter: String,
    onLifeChapterChange: (String) -> Unit,
    heightCm: Int,
    onHeightChange: (Int) -> Unit,
    fitnessRhythm: String,
    onFitnessChange: (String) -> Unit,
    primaryNationalityIso: String,
    onPrimaryNationalityChange: (String) -> Unit,
    heritage: String,
    onHeritageChange: (String) -> Unit,
    hometown: String,
    onHometownChange: (String) -> Unit,
    occupation: String,
    onOccupationChange: (String) -> Unit,
    companyOrStudio: String,
    onCompanyChange: (String) -> Unit,
    education: String,
    onEducationChange: (String) -> Unit,
    almaMater: String,
    onAlmaMaterChange: (String) -> Unit,
    bio: String,
    onBioChange: (String) -> Unit,
    promptQuestion: String,
    onPromptQuestionChange: (String) -> Unit,
    promptAnswer: String,
    onPromptAnswerChange: (String) -> Unit,
    selectedTags: List<String>,
    onToggleTag: (String) -> Unit
) {
    var showHeightModal by remember { mutableStateOf(false) }
    var showNationalityModal by remember { mutableStateOf(false) }

    val feetInches = remember(heightCm) {
        val totalInches = (heightCm / 2.54).roundToInt()
        "${totalInches / 12}'${totalInches % 12}\""
    }
    val countryObj = remember(primaryNationalityIso) {
        OrynCountriesCatalog.findByIsoOrName(primaryNationalityIso) ?: OrynCountriesCatalog.allCountries.first()
    }

    Text(
        text = "About You",
        style = MaterialTheme.typography.headlineLarge,
        color = OrynInk
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Vitals, heritage, craft, and the reflections that invite genuine conversation.",
        style = MaterialTheme.typography.bodyMedium,
        color = OrynUmber
    )
    Spacer(modifier = Modifier.height(16.dp))

    OrynInputField(
        label = "First Name",
        value = displayName,
        onValueChange = onDisplayNameChange,
        placeholder = "e.g. Maya",
        testTag = "onboarding_name_input"
    )
    Spacer(modifier = Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(modifier = Modifier.weight(0.45f)) {
            OrynInputField(
                label = "Age (18+)",
                value = ageText,
                onValueChange = { onAgeChange(it.filter(Char::isDigit).take(2)) },
                placeholder = "28",
                keyboardType = KeyboardType.Number,
                testTag = "onboarding_age_input"
            )
        }
        Column(modifier = Modifier.weight(0.55f)) {
            Text("Height & Stature", style = MaterialTheme.typography.titleSmall, color = OrynInk)
            Spacer(modifier = Modifier.height(6.dp))
            OrynOutlinedButton(
                text = "$feetInches • $heightCm cm",
                leadingIcon = Icons.Filled.Height,
                onClick = { showHeightModal = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_height_slider_button")
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text("Identity", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Woman", "Man").forEach { g ->
            OrynSelectableChip(label = g, selected = gender == g, onClick = { onGenderChange(g) })
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text("Life Chapter", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Single", "Previously Partnered", "Widowed").forEach { c ->
            OrynSelectableChip(label = c, selected = lifeChapter == c, onClick = { onLifeChapterChange(c) })
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text("Fitness & Movement", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Active & Grounded", "Pilates & Long Walks", "Running & Rowing", "Mindful Mobility").forEach { f ->
            OrynSelectableChip(label = f, selected = fitnessRhythm == f, onClick = { onFitnessChange(f) })
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text("Nationality & Cultural Roots", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    OrynOutlinedButton(
        text = "${countryObj.flag} ${countryObj.name} (${countryObj.iso3})",
        leadingIcon = Icons.Filled.Public,
        onClick = { showNationalityModal = true },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(12.dp))
    OrynInputField(
        label = "Heritage / Cultural Roots",
        value = heritage,
        onValueChange = onHeritageChange,
        placeholder = "e.g. British South Asian"
    )
    Spacer(modifier = Modifier.height(12.dp))
    OrynInputField(
        label = "Hometown",
        value = hometown,
        onValueChange = onHometownChange,
        placeholder = "e.g. Oxford, United Kingdom"
    )
    Spacer(modifier = Modifier.height(12.dp))
    OrynInputField(
        label = "Occupation / Craft",
        value = occupation,
        onValueChange = onOccupationChange,
        placeholder = "e.g. Architectural Designer"
    )
    Spacer(modifier = Modifier.height(12.dp))
    OrynInputField(
        label = "Studio / Company",
        value = companyOrStudio,
        onValueChange = onCompanyChange,
        placeholder = "e.g. Studio Foster"
    )
    Spacer(modifier = Modifier.height(12.dp))
    OrynInputField(
        label = "Education",
        value = education,
        onValueChange = onEducationChange,
        placeholder = "e.g. Master's Degree"
    )
    Spacer(modifier = Modifier.height(12.dp))
    OrynInputField(
        label = "Alma Mater",
        value = almaMater,
        onValueChange = onAlmaMaterChange,
        placeholder = "e.g. The Bartlett, UCL"
    )

    Spacer(modifier = Modifier.height(14.dp))
    OrynInputField(
        label = "Intentional Bio",
        value = bio,
        onValueChange = { onBioChange(it.take(450)) },
        placeholder = "What shapes your days and what kind of dialogue inspires you?",
        singleLine = false
    )

    Spacer(modifier = Modifier.height(14.dp))
    Text("Editorial Prompt", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            "My non-negotiable on values and intentional life...",
            "Together, we could...",
            "On Sunday mornings, you'll find me..."
        ).forEach { q ->
            OrynSelectableChip(
                label = q,
                selected = promptQuestion == q,
                onClick = { onPromptQuestionChange(q) }
            )
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    OrynInputField(
        label = "Your Reflection",
        value = promptAnswer,
        onValueChange = { onPromptAnswerChange(it.take(350)) },
        placeholder = "Morning stillness, quiet espresso, and intentional companionship...",
        singleLine = false
    )

    Spacer(modifier = Modifier.height(14.dp))
    Text("Values & Rhythms (Pick up to 5)", style = MaterialTheme.typography.titleSmall, color = OrynInk)
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            "Quiet Mornings", "Architecture", "Ceramics", "Tea Rituals", "Bookshops",
            "Nature Walks", "Community Service", "Chess", "Culinary Arts", "Travel"
        ).forEach { tag ->
            OrynSelectableChip(
                label = tag,
                selected = tag in selectedTags,
                onClick = { onToggleTag(tag) }
            )
        }
    }

    if (showHeightModal) {
        OrynHeightSliderSheet(
            initialHeightCm = heightCm,
            onDismiss = { showHeightModal = false },
            onConfirmCm = onHeightChange
        )
    }

    if (showNationalityModal) {
        OrynCountryPickerSheet(
            title = "Select Primary Nationality",
            selectedIsoCodes = setOf(primaryNationalityIso),
            onDismiss = { showNationalityModal = false },
            onSelectCountry = { onPrimaryNationalityChange(it.iso3) }
        )
    }
}

@Composable
fun OnboardingLocationStepView(
    latitude: Double,
    longitude: Double,
    cityName: String,
    neighborhoodName: String,
    maxDistanceKm: Long,
    locationPrecision: String,
    reachMode: String,
    priorityOrder: String,
    selectedCountries: List<String>,
    selectedSubregions: List<String>,
    hasLiveMapboxToken: Boolean,
    staticMapUrl: String?,
    searchResults: List<MapboxPlace>,
    isSearching: Boolean,
    onSearchQuery: (String) -> Unit,
    onSelectPlace: (MapboxPlace) -> Unit,
    onRequestGps: () -> Unit,
    onRadiusChanged: (Long) -> Unit,
    onCoordinatesPan: (Double, Double) -> Unit,
    onPrecisionChanged: (String) -> Unit,
    onReachModeChanged: (String) -> Unit,
    onPriorityOrderChanged: (String) -> Unit,
    onToggleCountry: (String) -> Unit,
    onToggleSubregion: (String) -> Unit
) {
    Text(
        text = "Where are you rooted?",
        style = MaterialTheme.typography.headlineLarge,
        color = OrynInk
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Your raw GPS stays strictly private inside a ~2.4km geohash halo. Set milestones or expand to Worldwide Reach.",
        style = MaterialTheme.typography.bodyMedium,
        color = OrynUmber
    )
    Spacer(modifier = Modifier.height(14.dp))

    MapboxRadiusPickerCard(
        latitude = latitude,
        longitude = longitude,
        cityName = cityName,
        neighborhoodName = neighborhoodName,
        radiusKm = maxDistanceKm,
        locationPrecision = locationPrecision,
        reachMode = reachMode,
        priorityOrder = priorityOrder,
        selectedCountries = selectedCountries,
        selectedSubregions = selectedSubregions,
        hasLiveMapboxToken = hasLiveMapboxToken,
        staticMapUrl = staticMapUrl,
        searchResults = searchResults,
        isSearching = isSearching,
        onSearchQuery = onSearchQuery,
        onSelectPlace = onSelectPlace,
        onRequestGps = onRequestGps,
        onRadiusChanged = onRadiusChanged,
        onCoordinatesPan = onCoordinatesPan,
        onPrecisionChanged = onPrecisionChanged,
        onReachModeChanged = onReachModeChanged,
        onPriorityOrderChanged = onPriorityOrderChanged,
        onToggleCountry = onToggleCountry,
        onToggleSubregion = onToggleSubregion
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingPartnerPrefsStepView(
    minAge: Float,
    maxAge: Float,
    onAgeRangeChange: (Float, Float) -> Unit,
    openToAllTraditions: Boolean,
    onOpenToAllChange: (Boolean) -> Unit,
    acceptedTraditions: List<String>,
    onToggleTradition: (String) -> Unit,
    verifiedOnly: Boolean,
    onVerifiedOnlyChange: (Boolean) -> Unit,
    datingPreferences: com.example.domain.model.DatingPreferences = com.example.domain.model.DatingPreferences(),
    onDatingPreferencesChange: (com.example.domain.model.DatingPreferences) -> Unit = {},
    requireSameReligion: Boolean = false,
    onRequireSameReligionChange: (Boolean) -> Unit = {},
    requireSameBranch: Boolean = false,
    onRequireSameBranchChange: (Boolean) -> Unit = {},
    requireSameSchool: Boolean = false,
    onRequireSameSchoolChange: (Boolean) -> Unit = {},
    acceptUnknownReligiousDetails: Boolean = true,
    onAcceptUnknownReligiousDetailsChange: (Boolean) -> Unit = {}
) {
    var showDatingPrefsModal by remember { mutableStateOf(false) }

    Text(
        text = "Who are you hoping to meet?",
        style = MaterialTheme.typography.headlineLarge,
        color = OrynInk
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Refine who appears in your curated daily sanctuary feed. Oryn suggests compatible introductions — never forced volume.",
        style = MaterialTheme.typography.bodyMedium,
        color = OrynUmber
    )
    Spacer(modifier = Modifier.height(16.dp))

    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Age Window", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                Text("${minAge.roundToInt()} – ${maxAge.roundToInt()} yrs", style = MaterialTheme.typography.titleSmall, color = OrynTerracotta)
            }
            RangeSlider(
                value = minAge..maxAge,
                onValueChange = { onAgeRangeChange(it.start, it.endInclusive) },
                valueRange = 18f..65f,
                colors = SliderDefaults.colors(
                    thumbColor = OrynEspresso,
                    activeTrackColor = OrynTerracotta,
                    inactiveTrackColor = OrynSand
                )
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Open to All Worldviews", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                    Text("Discover shared character across traditions", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                }
                Switch(
                    checked = openToAllTraditions,
                    onCheckedChange = onOpenToAllChange,
                    colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                )
            }

            if (!openToAllTraditions) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Accepted Traditions", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrynFaithCatalog.tier1Traditions.filter { it != "Other" }.forEach { t ->
                        OrynSelectableChip(
                            label = t,
                            selected = t in acceptedTraditions,
                            onClick = { onToggleTradition(t) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Require Same Faith", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                    Text("Hard filter for identical canonical tradition", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                }
                Switch(
                    checked = requireSameReligion,
                    onCheckedChange = onRequireSameReligionChange,
                    colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Require Same Branch", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                    Text("Match only within your denomination / branch", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                }
                Switch(
                    checked = requireSameBranch,
                    onCheckedChange = onRequireSameBranchChange,
                    colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Require Same School", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                    Text("Strict alignment on school of thought", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                }
                Switch(
                    checked = requireSameSchool,
                    onCheckedChange = onRequireSameSchoolChange,
                    colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Include Unspecified Faith Details", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                    Text("Keep profiles with 'Not specified' or 'No particular school'", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                }
                Switch(
                    checked = acceptUnknownReligiousDetails,
                    onCheckedChange = onAcceptUnknownReligiousDetailsChange,
                    colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Verified Members Only", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                    Text("Only show members with ID or Phone verification", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                }
                Switch(
                    checked = verifiedOnly,
                    onCheckedChange = onVerifiedOnlyChange,
                    colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    com.example.ui.components.DatingPreferencesSummaryCard(
        preferences = datingPreferences,
        onOpenPreferences = { showDatingPrefsModal = true },
        testTag = "onboarding_dating_preferences_button"
    )

    if (showDatingPrefsModal) {
        com.example.ui.components.DatingPreferencesModalSheet(
            initialPreferences = datingPreferences,
            onDismiss = { showDatingPrefsModal = false },
            onSavePreferences = onDatingPreferencesChange
        )
    }
}
