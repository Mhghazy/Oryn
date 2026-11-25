package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.PhoneNumberFormatter
import com.example.data.PhoneVerificationHelper
import com.example.data.attemptAutoSignIn
import com.example.data.findActivity
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.google.firebase.auth.PhoneAuthProvider
import com.oryn.app.core.util.OrynValidators
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onNavigateToSignUp: () -> Unit = {},
    onEmailContinue: (String) -> Unit = {},
    onPhoneContinue: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val phoneHelper = remember { PhoneVerificationHelper() }

    var authTab by remember { mutableIntStateOf(0) } // 0 = Google, 1 = Phone OTP, 2 = Email
    var emailAddress by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var userInitiatedSignIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Phone OTP Sign-In State
    var phoneNumber by remember { mutableStateOf("") }
    var deliveryChannel by remember { mutableStateOf("sms") }
    var allowFakeNumberMode by remember { mutableStateOf(true) }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var sandboxOtpHint by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var codeSent by remember { mutableStateOf(false) }
    var isSendingCode by remember { mutableStateOf(false) }
    var isVerifyingCode by remember { mutableStateOf(false) }
    var countdownSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(codeSent, countdownSeconds) {
        if (codeSent && countdownSeconds > 0) {
            delay(1000L)
            countdownSeconds -= 1
        }
    }

    LaunchedEffect(Unit) {
        // Let MainActivity complete its initial SurfaceSyncGroup frame transaction before probing Credential Manager IPC
        withFrameNanos { }
        delay(180L)
        if (!userInitiatedSignIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    if (!userInitiatedSignIn) {
                        onAuthSuccess()
                    }
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = OrynLinen,
                    border = BorderStroke(1.5.dp, OrynEspresso.copy(alpha = 0.25f)),
                    modifier = Modifier.size(144.dp)
                ) {
                    AsyncImage(
                        model = remember(context) {
                            ImageRequest.Builder(context)
                                .data(R.drawable.img_oryn_welcome_emblem)
                                .crossfade(true)
                                .build()
                        },
                        contentDescription = "Oryn botanical concentric roots emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = OrynEspresso
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(id = R.string.tagline),
                    style = MaterialTheme.typography.headlineMedium,
                    color = OrynEspresso,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(id = R.string.welcome_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynUmber,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Auth Method Switcher (Google, Phone OTP, Email)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrynSelectableChip(
                        label = "Google",
                        selected = authTab == 0,
                        onClick = {
                            authTab = 0
                            errorMessage = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_tab_google")
                    )
                    OrynSelectableChip(
                        label = "Phone",
                        selected = authTab == 1,
                        onClick = {
                            authTab = 1
                            errorMessage = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_tab_phone")
                    )
                    OrynSelectableChip(
                        label = "Email",
                        selected = authTab == 2,
                        onClick = {
                            authTab = 2
                            errorMessage = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_tab_email")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (authTab == 0) {
                    OrynEditorialCard(
                        containerColor = OrynLinen,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = OrynEspresso,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(id = R.string.privacy_assurance_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OrynEspresso
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(id = R.string.privacy_assurance_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynUmber
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OrynPrimaryButton(
                        text = stringResource(id = R.string.sign_in_google),
                        isLoading = isLoading,
                        containerColor = OrynEspresso,
                        onClick = {
                            userInitiatedSignIn = true
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_sign_in_button")
                    )
                } else if (authTab == 1) {
                    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "SIGN IN WITH PHONE OTP",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynTerracotta
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("sms" to "SMS", "whatsapp" to "WhatsApp", "voice" to "Voice").forEach { (key, label) ->
                                    OrynSelectableChip(
                                        label = label,
                                        selected = deliveryChannel == key,
                                        onClick = { deliveryChannel = key },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            OrynInputField(
                                label = "Phone Number (Real or Test)",
                                value = phoneNumber,
                                onValueChange = {
                                    phoneNumber = it
                                    errorMessage = null
                                },
                                placeholder = "+1 650-555-3434 or 555-0199",
                                keyboardType = KeyboardType.Phone,
                                testTag = "welcome_phone_input"
                            )

                            val normalizedPreview = remember(phoneNumber) {
                                PhoneNumberFormatter.normalizeToE164(phoneNumber)
                            }
                            if (normalizedPreview != null && normalizedPreview != phoneNumber.trim()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "E.164 format: $normalizedPreview",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynTerracotta
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Quick fake / test numbers",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynUmber
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("+1 650-555-3434", "+44 7700 900123", "555-0199").forEach { sample ->
                                    OrynSelectableChip(
                                        label = sample,
                                        selected = phoneNumber == sample,
                                        onClick = {
                                            phoneNumber = sample
                                            errorMessage = null
                                        }
                                    )
                                }
                                OrynSelectableChip(
                                    label = if (allowFakeNumberMode) "Fake/Test Mode: ON" else "Fake/Test Mode: OFF",
                                    selected = allowFakeNumberMode,
                                    onClick = { allowFakeNumberMode = !allowFakeNumberMode },
                                    modifier = Modifier.testTag("welcome_fake_mode_chip")
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OrynOutlinedButton(
                                text = when {
                                    isSendingCode -> "Sending Code..."
                                    countdownSeconds > 0 -> "Resend in ${countdownSeconds}s"
                                    codeSent -> "Resend Verification Code"
                                    else -> "Send Verification Code"
                                },
                                enabled = !isSendingCode && countdownSeconds == 0 && activity != null,
                                leadingIcon = if (deliveryChannel == "voice") Icons.Filled.Phone else Icons.Filled.Sms,
                                onClick = {
                                    userInitiatedSignIn = true
                                    val normalized = PhoneNumberFormatter.normalizeToE164(phoneNumber)
                                    if (normalized == null) {
                                        errorMessage = "Enter a valid phone or fake number (e.g. +1 650-555-3434, 555-0199, or 07700 900123)."
                                        return@OrynOutlinedButton
                                    }
                                    if (activity == null) return@OrynOutlinedButton
                                    errorMessage = null
                                    sandboxOtpHint = null
                                    isSendingCode = true
                                    phoneHelper.sendOtpCode(
                                        activity = activity,
                                        phoneNumber = normalized,
                                        resendToken = resendToken,
                                        bypassAppVerificationForTesting = allowFakeNumberMode,
                                        onCodeSent = { vId, token ->
                                            isSendingCode = false
                                            verificationId = vId
                                            resendToken = token
                                            sandboxOtpHint = null
                                            codeSent = true
                                            countdownSeconds = 45
                                        },
                                        onSandboxCodeSent = { vId, demoCode ->
                                            isSendingCode = false
                                            verificationId = vId
                                            sandboxOtpHint = demoCode
                                            otpCode = ""
                                            codeSent = true
                                            countdownSeconds = 15
                                        },
                                        onAutoVerified = { credential ->
                                            scope.launch {
                                                val res = phoneHelper.signInWithPhoneCredential(credential)
                                                isSendingCode = false
                                                res.onSuccess {
                                                    onAuthSuccess()
                                                }.onFailure { err ->
                                                    errorMessage = err.localizedMessage ?: "Phone sign-in failed."
                                                }
                                            }
                                        },
                                        onVerificationFailed = { err ->
                                            isSendingCode = false
                                            errorMessage = err
                                        }
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("welcome_send_otp_button")
                            )

                            if (codeSent) {
                                Spacer(modifier = Modifier.height(14.dp))
                                val activeHint = sandboxOtpHint
                                if (!activeHint.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = OrynLinen,
                                        border = BorderStroke(1.dp, OrynOutline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Test OTP (Sandbox): $activeHint",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = OrynEspresso,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OrynSelectableChip(
                                                label = "Fill $activeHint",
                                                selected = otpCode == activeHint,
                                                onClick = {
                                                    otpCode = activeHint
                                                    errorMessage = null
                                                },
                                                modifier = Modifier.testTag("welcome_fill_sandbox_otp_chip")
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                                OrynInputField(
                                    label = "6-Digit OTP Code",
                                    value = otpCode,
                                    onValueChange = {
                                        otpCode = it.filter(Char::isDigit).take(6)
                                        errorMessage = null
                                    },
                                    placeholder = activeHint ?: "123456",
                                    keyboardType = KeyboardType.Number,
                                    testTag = "welcome_otp_input"
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OrynPrimaryButton(
                                    text = "Verify & Sign In",
                                    isLoading = isVerifyingCode,
                                    containerColor = OrynEspresso,
                                    onClick = {
                                        val vId = verificationId
                                        if (vId.isNullOrBlank()) {
                                            errorMessage = "Request a verification code first."
                                            return@OrynPrimaryButton
                                        }
                                        if (otpCode.length != 6) {
                                            errorMessage = "Enter all 6 digits of your verification code."
                                            return@OrynPrimaryButton
                                        }
                                        if (phoneHelper.isSandboxVerification(vId)) {
                                            phoneHelper.verifySandboxOtp(vId, otpCode)
                                                .onSuccess { verifiedPhone ->
                                                    sandboxOtpHint = null
                                                    errorMessage = null
                                                    onPhoneContinue(verifiedPhone)
                                                }
                                                .onFailure { err ->
                                                    errorMessage = err.localizedMessage
                                                        ?: "Incorrect test verification code."
                                                }
                                            return@OrynPrimaryButton
                                        }
                                        isVerifyingCode = true
                                        errorMessage = null
                                        scope.launch {
                                            val credential = PhoneAuthProvider.getCredential(vId, otpCode)
                                            val res = phoneHelper.signInWithPhoneCredential(credential)
                                            isVerifyingCode = false
                                            res.onSuccess {
                                                onAuthSuccess()
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage
                                                    ?: "Incorrect verification code. Please check and retry."
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("welcome_verify_otp_button")
                                )
                            }
                        }
                    }
                } else {
                    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "CONTINUE WITH EMAIL",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynTerracotta
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Enter your email or virtual relay address to proceed directly to Oryn without signing in with Google.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OrynInputField(
                                label = "Email Address",
                                value = emailAddress,
                                onValueChange = {
                                    emailAddress = it.take(120)
                                    errorMessage = null
                                },
                                placeholder = "maya.relay@privaterelay.oryn.app",
                                keyboardType = KeyboardType.Email,
                                testTag = "welcome_email_input"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OrynSelectableChip(
                                    label = "Use Demo Relay Email",
                                    selected = emailAddress == "maya.relay@privaterelay.oryn.app",
                                    onClick = {
                                        emailAddress = "maya.relay@privaterelay.oryn.app"
                                        errorMessage = null
                                    },
                                    modifier = Modifier.testTag("welcome_demo_email_chip")
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            OrynPrimaryButton(
                                text = "Continue with Email",
                                leadingIcon = Icons.Filled.AlternateEmail,
                                containerColor = OrynEspresso,
                                onClick = {
                                    userInitiatedSignIn = true
                                    val cleanEmail = emailAddress.trim()
                                    if (!OrynValidators.isValidEmail(cleanEmail)) {
                                        errorMessage = "Enter a valid email address (e.g. maya.relay@privaterelay.oryn.app)."
                                        return@OrynPrimaryButton
                                    }
                                    errorMessage = null
                                    onEmailContinue(cleanEmail)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("welcome_email_continue_button")
                            )
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = OrynCrimsonSoft,
                        border = BorderStroke(1.dp, OrynCrimson.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynCrimson
                            )
                            if (authTab == 1) {
                                if (!allowFakeNumberMode) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OrynOutlinedButton(
                                        text = "Enable Test / Fake Number Mode",
                                        onClick = {
                                            allowFakeNumberMode = true
                                            errorMessage = null
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("enable_fake_mode_fallback_button")
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OrynOutlinedButton(
                                    text = "Switch to Email",
                                    onClick = {
                                        authTab = 2
                                        errorMessage = null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("switch_to_email_fallback_button")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OrynOutlinedButton(
                    text = stringResource(id = R.string.sign_up_cta),
                    leadingIcon = Icons.Filled.PersonAdd,
                    onClick = onNavigateToSignUp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_sign_up_button")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Built for meaningful connections, shared values, and deliberate beginnings.",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynMutedTaupe,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
