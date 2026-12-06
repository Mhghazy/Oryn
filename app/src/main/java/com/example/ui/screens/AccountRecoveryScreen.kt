package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccountRecoveryState
import com.example.domain.model.RecoveryStep
import com.example.ui.components.OrynCountryPickerSheet
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynInputField
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.theme.OrynAmber
import com.example.ui.theme.OrynAmberSoft
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.oryn.app.core.util.OrynValidators
import kotlinx.coroutines.delay
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountRecoveryScreen(
    onBackToSignIn: () -> Unit,
    onRecoveredComplete: () -> Unit
) {
    var state by remember { mutableStateOf(AccountRecoveryState(countdownSeconds = 42)) }
    var showCountryModal by remember { mutableStateOf(false) }

    LaunchedEffect(state.step, state.countdownSeconds) {
        if ((state.step == RecoveryStep.OTP_CHANNEL || state.step == RecoveryStep.VOICE_CALL_SPOKEN) && state.countdownSeconds > 0) {
            delay(1000L)
            state = state.copy(countdownSeconds = state.countdownSeconds - 1)
        }
    }

    BackHandler {
        when (state.step) {
            RecoveryStep.LOOKUP, RecoveryStep.RESTORED -> onBackToSignIn()
            RecoveryStep.VOICE_CALL_SPOKEN -> state = state.copy(step = RecoveryStep.OTP_CHANNEL, errorMessage = null)
            RecoveryStep.OTP_CHANNEL -> state = state.copy(step = RecoveryStep.LOOKUP, errorMessage = null)
            RecoveryStep.PASSKEY_BIOMETRIC -> state = state.copy(step = RecoveryStep.OTP_CHANNEL, errorMessage = null)
            RecoveryStep.RESET_PASSWORD -> state = state.copy(step = RecoveryStep.OTP_CHANNEL, errorMessage = null)
        }
    }

    fun dispatchNewCode(channel: String) {
        val nextCode = Random.nextInt(100000, 999999).toString()
        state = state.copy(
            channel = channel,
            expectedCode = nextCode,
            otpInput = "",
            countdownSeconds = 45,
            isLockedBriefly = false,
            failedAttempts = 0,
            step = if (channel == "voice") RecoveryStep.VOICE_CALL_SPOKEN else RecoveryStep.OTP_CHANNEL,
            spokenCallActive = channel == "voice",
            statusMessage = "6-digit security code dispatched via ${channel.uppercase()} (Sandbox code: $nextCode)",
            errorMessage = null
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (state.step == RecoveryStep.LOOKUP || state.step == RecoveryStep.RESTORED) {
                            onBackToSignIn()
                        } else {
                            state = state.copy(step = RecoveryStep.LOOKUP, errorMessage = null)
                        }
                    },
                    modifier = Modifier.testTag("recovery_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = OrynEspresso)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "SECURITY & ACCESS",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta
                    )
                    Text(
                        text = "Account Recovery",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OrynInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (state.step) {
                RecoveryStep.LOOKUP -> {
                    Text(
                        text = "Locate your sanctuary.",
                        style = MaterialTheme.typography.headlineLarge,
                        color = OrynInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Choose how you'd like to receive a 6-digit code or authenticate with Passkey / Face ID.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrynUmber
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OrynSelectableChip(
                            label = "Phone Number",
                            selected = state.usePhoneMode,
                            onClick = { state = state.copy(usePhoneMode = true, errorMessage = null) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recovery_mode_phone")
                        )
                        OrynSelectableChip(
                            label = "Email Address",
                            selected = !state.usePhoneMode,
                            onClick = { state = state.copy(usePhoneMode = false, errorMessage = null) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recovery_mode_email")
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (state.usePhoneMode) {
                                OrynOutlinedButton(
                                    text = "Dial Code: ${state.dialCode} (Change Country)",
                                    onClick = { showCountryModal = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OrynInputField(
                                    label = "Registered Phone Number",
                                    value = state.phoneInput,
                                    onValueChange = { state = state.copy(phoneInput = it, errorMessage = null) },
                                    placeholder = "+44 7700 900123",
                                    keyboardType = KeyboardType.Phone,
                                    testTag = "recovery_phone_input"
                                )
                            } else {
                                OrynInputField(
                                    label = "Registered or Relay Email",
                                    value = state.emailInput,
                                    onValueChange = { state = state.copy(emailInput = it, errorMessage = null) },
                                    placeholder = "maya.patel@privaterelay.oryn.app",
                                    keyboardType = KeyboardType.Email,
                                    testTag = "recovery_email_input"
                                )
                            }

                            OrynPrimaryButton(
                                text = "Send Recovery Code",
                                onClick = {
                                    if (state.usePhoneMode && state.phoneInput.filter(Char::isDigit).length < 7) {
                                        state = state.copy(errorMessage = "Enter a valid phone number.")
                                        return@OrynPrimaryButton
                                    }
                                    if (!state.usePhoneMode && !OrynValidators.isValidEmail(state.emailInput)) {
                                        state = state.copy(errorMessage = "Enter a valid email address.")
                                        return@OrynPrimaryButton
                                    }
                                    dispatchNewCode(if (state.usePhoneMode) "sms" else "email")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_send_code_button")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    OrynOutlinedButton(
                        text = "Use Passkey / Biometric Face ID Instead",
                        leadingIcon = Icons.Filled.Fingerprint,
                        onClick = { state = state.copy(step = RecoveryStep.PASSKEY_BIOMETRIC, errorMessage = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_open_passkey_button")
                    )
                }

                RecoveryStep.OTP_CHANNEL -> {
                    val targetDisplay = if (state.usePhoneMode) state.phoneInput else state.emailInput
                    Text(
                        text = "Verify your 6-digit code",
                        style = MaterialTheme.typography.headlineLarge,
                        color = OrynInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Sent via ${state.channel.uppercase()} to $targetDisplay",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrynUmber
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Channel Selector Pills
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("sms" to "SMS", "whatsapp" to "WhatsApp", "voice" to "Voice Call", "email" to "Email").forEach { (ch, label) ->
                            OrynSelectableChip(
                                label = label,
                                selected = state.channel == ch,
                                onClick = { dispatchNewCode(ch) },
                                modifier = Modifier.testTag("recovery_channel_$ch")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Sandbox Demo Helper Banner
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = OrynLinen,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Demo Recovery Code: ${state.expectedCode}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OrynInk
                                )
                                Text(
                                    text = if (state.countdownSeconds > 0) "Resend available in ${state.countdownSeconds}s" else "Ready to resend",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynUmber
                                )
                            }
                            OrynSelectableChip(
                                label = "Fill ${state.expectedCode}",
                                selected = state.otpInput == state.expectedCode,
                                onClick = { state = state.copy(otpInput = state.expectedCode, errorMessage = null) },
                                modifier = Modifier.testTag("recovery_fill_code_chip")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OrynInputField(
                        label = "6-Digit Verification Code",
                        value = state.otpInput,
                        onValueChange = {
                            state = state.copy(otpInput = it.filter(Char::isDigit).take(6), errorMessage = null)
                        },
                        placeholder = state.expectedCode,
                        keyboardType = KeyboardType.Number,
                        testTag = "recovery_otp_input"
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    OrynPrimaryButton(
                        text = "Confirm Identity",
                        enabled = !state.isLockedBriefly,
                        onClick = {
                            if (state.otpInput == state.expectedCode) {
                                state = state.copy(step = RecoveryStep.RESET_PASSWORD, errorMessage = null)
                            } else {
                                val nextFailed = state.failedAttempts + 1
                                val locked = nextFailed >= 3
                                state = state.copy(
                                    failedAttempts = nextFailed,
                                    isLockedBriefly = locked,
                                    errorMessage = if (locked) {
                                        "3 incorrect attempts. Switch channels (WhatsApp / Voice Call) or request a fresh code."
                                    } else {
                                        "Incorrect code (Attempt $nextFailed of 3). Check the Demo code banner above."
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_verify_otp_button")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = { dispatchNewCode(state.channel) },
                            enabled = state.countdownSeconds == 0 || state.isLockedBriefly
                        ) {
                            Text(
                                text = if (state.countdownSeconds > 0) "Resend (${state.countdownSeconds}s)" else "Resend Code",
                                color = OrynTerracotta
                            )
                        }
                        TextButton(
                            onClick = { dispatchNewCode("voice") },
                            modifier = Modifier.testTag("recovery_call_me_fallback")
                        ) {
                            Text("Call Me Instead", color = OrynEspresso)
                        }
                    }
                }

                RecoveryStep.VOICE_CALL_SPOKEN -> {
                    val infiniteTransition = rememberInfiniteTransition(label = "voicePulse")
                    val pulseScale by infiniteTransition.animateFloat(
                        initialValue = 0.94f,
                        targetValue = 1.08f,
                        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                        label = "callPulse"
                    )

                    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = OrynTerracottaSoft,
                                border = BorderStroke(2.dp, OrynTerracotta),
                                modifier = Modifier
                                    .size(92.dp)
                                    .scale(pulseScale)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.PhoneInTalk,
                                        contentDescription = "Automated Voice Call active",
                                        tint = OrynEspresso,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Automated Oryn Voice Call",
                                style = MaterialTheme.typography.headlineSmall,
                                color = OrynInk
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Calling ${state.phoneInput} • Clear spoken verification",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = OrynLinen,
                                border = BorderStroke(1.dp, OrynOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "SPOKEN AUDIO TRANSCRIPT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OrynTerracotta
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "\"Your Oryn verification code is:\n${state.expectedCode.toCharArray().joinToString("  ·  ")}\"",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = OrynEspresso,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            OrynPrimaryButton(
                                text = "Use Spoken Code & Verify",
                                onClick = {
                                    state = state.copy(
                                        otpInput = state.expectedCode,
                                        step = RecoveryStep.OTP_CHANNEL,
                                        errorMessage = null
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_accept_spoken_code")
                            )
                        }
                    }
                }

                RecoveryStep.PASSKEY_BIOMETRIC -> {
                    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = OrynSageSoft,
                                modifier = Modifier.size(84.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Fingerprint,
                                        contentDescription = "Biometric passkey prompt",
                                        tint = OrynSage,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Passkey / Face ID Verification",
                                style = MaterialTheme.typography.headlineSmall,
                                color = OrynInk
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Hardware-backed WebAuthn verification restores account access instantly without SMS.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrynUmber,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            OrynPrimaryButton(
                                text = "Confirm Passkey Identity",
                                leadingIcon = Icons.Filled.Fingerprint,
                                onClick = {
                                    state = state.copy(
                                        passkeyConfirmed = true,
                                        step = RecoveryStep.RESET_PASSWORD,
                                        errorMessage = null
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_confirm_passkey_button")
                            )
                        }
                    }
                }

                RecoveryStep.RESET_PASSWORD -> {
                    val pwCheck = OrynValidators.evaluatePassword(state.newPassword)
                    val matches = state.newPassword.isNotEmpty() && state.newPassword == state.confirmPassword

                    Text(
                        text = "Create a new password",
                        style = MaterialTheme.typography.headlineLarge,
                        color = OrynInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Protect your sanctuary with a strong, unique passphrase.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrynUmber
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OrynInputField(
                                label = "New Password",
                                value = state.newPassword,
                                onValueChange = { state = state.copy(newPassword = it, errorMessage = null) },
                                placeholder = "Minimum 8 characters",
                                isPassword = true,
                                testTag = "recovery_new_password_input"
                            )
                            OrynInputField(
                                label = "Confirm Password",
                                value = state.confirmPassword,
                                onValueChange = { state = state.copy(confirmPassword = it, errorMessage = null) },
                                placeholder = "Re-enter new password",
                                isPassword = true,
                                testTag = "recovery_confirm_password_input"
                            )

                            PasswordRuleRow("At least 8 characters", pwCheck.hasMinLength)
                            PasswordRuleRow("Mixed uppercase & lowercase letters", pwCheck.hasMixedCase)
                            PasswordRuleRow("At least one number or symbol", pwCheck.hasDigitOrSymbol)
                            PasswordRuleRow("Passwords match", matches)

                            OrynPrimaryButton(
                                text = "Save New Password",
                                onClick = {
                                    if (!pwCheck.isValid) {
                                        state = state.copy(errorMessage = "Please meet all password strength rules above.")
                                        return@OrynPrimaryButton
                                    }
                                    if (!matches) {
                                        state = state.copy(errorMessage = "Passwords do not match.")
                                        return@OrynPrimaryButton
                                    }
                                    state = state.copy(step = RecoveryStep.RESTORED, errorMessage = null)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_save_password_button")
                            )
                        }
                    }
                }

                RecoveryStep.RESTORED -> {
                    OrynEditorialCard(containerColor = OrynSageSoft, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Restored",
                                tint = OrynSage,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Access Restored",
                                style = MaterialTheme.typography.headlineMedium,
                                color = OrynInk
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Your Oryn credentials and 256-bit privacy settings have been securely updated. Welcome back.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrynUmber,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            OrynPrimaryButton(
                                text = "Return to Oryn",
                                onClick = onRecoveredComplete,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_done_button")
                            )
                        }
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = OrynCrimsonSoft,
                    border = BorderStroke(1.dp, OrynCrimson.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = OrynCrimson, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(state.errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = OrynCrimson)
                    }
                }
            }
        }
    }

    if (showCountryModal) {
        OrynCountryPickerSheet(
            title = "Select Country Dial Code",
            onDismiss = { showCountryModal = false },
            onSelectCountry = { country ->
                state = state.copy(
                    dialCode = country.dialCode,
                    phoneInput = "${country.dialCode} "
                )
            }
        )
    }
}

@Composable
private fun PasswordRuleRow(label: String, satisfied: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (satisfied) Icons.Filled.CheckCircle else Icons.Filled.Sms,
            contentDescription = null,
            tint = if (satisfied) OrynSage else OrynUmber.copy(alpha = 0.45f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (satisfied) OrynSage else OrynUmber,
            fontWeight = if (satisfied) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
