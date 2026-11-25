package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.PhoneNumberFormatter
import com.example.data.PhoneVerificationHelper
import com.example.data.findActivity
import com.example.data.onGoogleSignInClicked
import com.example.domain.model.SignUpDraft
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynAmberSoft
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.google.firebase.auth.PhoneAuthProvider
import com.oryn.app.core.util.OrynValidators
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SignUpScreen(
    onNavigateBackToSignIn: () -> Unit,
    onPrepareSignUpDraft: (SignUpDraft) -> Unit,
    onEmailSignUpSuccess: (SignUpDraft) -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val phoneHelper = remember { PhoneVerificationHelper() }

    var displayName by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("28") }
    var gender by remember { mutableStateOf("Woman") }
    var cityName by remember { mutableStateOf("London") }
    var acceptedPledge by remember { mutableStateOf(false) }

    // Virtual Email Address Demo State
    var virtualEmail by remember { mutableStateOf("") }
    var useVirtualRelayAlias by remember { mutableStateOf(true) }
    var virtualPingSent by remember { mutableStateOf(false) }
    var virtualDemoOtp by remember { mutableStateOf("") }
    var virtualDemoExpectedCode by remember { mutableStateOf("482910") }
    var virtualEmailVerifiedDemo by remember { mutableStateOf(false) }
    var virtualEmailStatusMessage by remember { mutableStateOf<String?>(null) }

    var methodTab by remember { mutableIntStateOf(0) } // 0 = Email, 1 = Google Account, 2 = Phone OTP
    var isLoadingGoogle by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Phone OTP Sign-Up state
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

    BackHandler(onBack = onNavigateBackToSignIn)

    fun generateVirtualAliasEmail(seedName: String): String {
        val cleanHandle = seedName.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")
            .ifEmpty { "oryn" }
            .take(14)
        val suffix = Random.nextInt(1000, 9999)
        return "$cleanHandle.$suffix@privaterelay.oryn.app"
    }

    fun buildValidatedDraft(): SignUpDraft? {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) {
            errorMessage = "Enter your preferred first name to create your account."
            return null
        }
        val parsedAge = ageText.toLongOrNull()
        if (parsedAge == null || parsedAge !in 18L..99L) {
            errorMessage = "You must be 18 or older (18–99) to join Oryn."
            return null
        }
        val cleanCity = cityName.trim()
        if (cleanCity.isEmpty()) {
            errorMessage = "Enter or select your home city."
            return null
        }
        val cleanEmail = virtualEmail.trim()
        if (cleanEmail.isNotEmpty() && !OrynValidators.isValidEmail(cleanEmail)) {
            errorMessage = "Enter a valid virtual email address (e.g. layla.4821@privaterelay.oryn.app)."
            return null
        }
        if (!acceptedPledge) {
            errorMessage = "Please confirm the 18+ intentional community pledge before continuing."
            return null
        }
        return SignUpDraft(
            displayName = cleanName,
            age = parsedAge,
            gender = gender,
            cityName = cleanCity,
            email = cleanEmail,
            isVirtualEmailAlias = useVirtualRelayAlias && cleanEmail.isNotBlank(),
            acceptedPledge = true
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
                    onClick = onNavigateBackToSignIn,
                    modifier = Modifier.testTag("sign_up_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to sign in",
                        tint = OrynEspresso
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "CREATE ACCOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta
                    )
                    Text(
                        text = stringResource(id = R.string.sign_up_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = OrynEspresso
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(id = R.string.sign_up_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = OrynUmber,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Basics Card
            OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "1. YOUR BASICS",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OrynInputField(
                        label = "Preferred First Name",
                        value = displayName,
                        onValueChange = {
                            displayName = it.take(60)
                            errorMessage = null
                        },
                        placeholder = "e.g. Layla",
                        testTag = "sign_up_name_input"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OrynInputField(
                        label = "Age (18+)",
                        value = ageText,
                        onValueChange = {
                            ageText = it.filter(Char::isDigit).take(2)
                            errorMessage = null
                        },
                        placeholder = "28",
                        keyboardType = KeyboardType.Number,
                        testTag = "sign_up_age_input"
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Identity",
                        style = MaterialTheme.typography.titleSmall,
                        color = OrynEspresso
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Woman", "Man", "Non-binary").forEach { option ->
                            OrynSelectableChip(
                                label = option,
                                selected = gender == option,
                                onClick = {
                                    gender = option
                                    errorMessage = null
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    OrynInputField(
                        label = "Home City",
                        value = cityName,
                        onValueChange = {
                            cityName = it.take(100)
                            errorMessage = null
                        },
                        placeholder = "London",
                        testTag = "sign_up_city_input"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("London", "New York", "Dubai", "Toronto", "Chicago").forEach { preset ->
                            OrynSelectableChip(
                                label = preset,
                                selected = cityName.equals(preset, ignoreCase = true),
                                onClick = {
                                    cityName = preset
                                    errorMessage = null
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Virtual Email Address Demo Card
            OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "2. VIRTUAL EMAIL ADDRESS",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynTerracotta
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OrynAmberSoft,
                            border = BorderStroke(1.dp, OrynTerracotta.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "DEMO",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynTerracotta,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Try adding a private relay alias so your personal inbox stays masked during registration.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OrynOutlinedButton(
                        text = "Fill Demo Virtual Email & Basics",
                        leadingIcon = Icons.Filled.AutoAwesome,
                        onClick = {
                            if (displayName.isBlank()) displayName = "Maya"
                            if (ageText.isBlank()) ageText = "28"
                            if (cityName.isBlank()) cityName = "London"
                            val alias = generateVirtualAliasEmail(displayName)
                            virtualEmail = alias
                            useVirtualRelayAlias = true
                            acceptedPledge = true
                            virtualPingSent = false
                            virtualEmailVerifiedDemo = false
                            virtualDemoOtp = ""
                            virtualEmailStatusMessage = "Generated virtual alias $alias — tap 'Send Demo Relay Code' below to preview verification."
                            errorMessage = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_up_virtual_email_demo_button")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OrynInputField(
                        label = "Virtual / Relay Email Address",
                        value = virtualEmail,
                        onValueChange = {
                            virtualEmail = it.take(120)
                            virtualPingSent = false
                            virtualEmailVerifiedDemo = false
                            virtualEmailStatusMessage = null
                            errorMessage = null
                        },
                        placeholder = "e.g. maya.4829@privaterelay.oryn.app",
                        keyboardType = KeyboardType.Email,
                        testTag = "sign_up_virtual_email_input"
                    )

                    val emailTrimmed = virtualEmail.trim()
                    val isEmailValid = OrynValidators.isValidEmail(emailTrimmed)
                    if (emailTrimmed.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isEmailValid) {
                                if (virtualEmailVerifiedDemo) {
                                    "Virtual email verified (Demo) • Masked relay active"
                                } else {
                                    "Valid email format • Privacy relay ready"
                                }
                            } else {
                                "Enter a valid email format (name@domain.com)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                !isEmailValid -> OrynCrimson
                                virtualEmailVerifiedDemo -> OrynSage
                                else -> OrynTerracotta
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "maya.relay@privaterelay.oryn.app",
                            "tariq.oryn@sandbox.oryn.app"
                        ).forEach { sampleEmail ->
                            OrynSelectableChip(
                                label = sampleEmail.substringBefore("@") + "@…",
                                selected = virtualEmail.equals(sampleEmail, ignoreCase = true),
                                onClick = {
                                    virtualEmail = sampleEmail
                                    useVirtualRelayAlias = true
                                    virtualPingSent = false
                                    virtualEmailVerifiedDemo = false
                                    virtualEmailStatusMessage = null
                                    errorMessage = null
                                }
                            )
                        }
                        OrynSelectableChip(
                            label = "New Random Alias",
                            selected = false,
                            onClick = {
                                virtualEmail = generateVirtualAliasEmail(displayName)
                                useVirtualRelayAlias = true
                                virtualPingSent = false
                                virtualEmailVerifiedDemo = false
                                virtualDemoOtp = ""
                                virtualEmailStatusMessage = null
                                errorMessage = null
                            },
                            modifier = Modifier.testTag("sign_up_generate_virtual_email_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OrynOutlinedButton(
                        text = if (virtualPingSent) "Resend Demo Relay Ping" else "Send Demo Relay Code",
                        leadingIcon = if (virtualPingSent) Icons.Filled.Refresh else Icons.Filled.AlternateEmail,
                        onClick = {
                            if (emailTrimmed.isEmpty()) {
                                val alias = generateVirtualAliasEmail(displayName)
                                virtualEmail = alias
                            }
                            val target = virtualEmail.trim()
                            if (!OrynValidators.isValidEmail(target)) {
                                errorMessage = "Enter a valid virtual email address first."
                                return@OrynOutlinedButton
                            }
                            virtualDemoExpectedCode = Random.nextInt(100000, 999999).toString()
                            virtualPingSent = true
                            virtualEmailVerifiedDemo = false
                            virtualDemoOtp = ""
                            virtualEmailStatusMessage = "Demo relay inbox received code $virtualDemoExpectedCode for $target"
                            errorMessage = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_up_send_virtual_ping_button")
                    )

                    if (virtualPingSent) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (virtualEmailVerifiedDemo) OrynSageSoft else OrynLinen,
                            border = BorderStroke(
                                1.dp,
                                if (virtualEmailVerifiedDemo) OrynSage.copy(alpha = 0.35f) else OrynOutline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (virtualEmailVerifiedDemo) Icons.Filled.CheckCircle else Icons.Filled.MarkEmailRead,
                                        contentDescription = null,
                                        tint = if (virtualEmailVerifiedDemo) OrynSage else OrynTerracotta,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (virtualEmailVerifiedDemo) {
                                            "Virtual Email Verified (Demo)"
                                        } else {
                                            "Relay Inbox Preview (Demo)"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (virtualEmailVerifiedDemo) OrynSage else OrynEspresso
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = virtualEmailStatusMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynUmber
                                )
                                if (!virtualEmailVerifiedDemo) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OrynInputField(
                                        label = "Enter Demo Relay Code ($virtualDemoExpectedCode)",
                                        value = virtualDemoOtp,
                                        onValueChange = {
                                            virtualDemoOtp = it.filter(Char::isDigit).take(6)
                                            errorMessage = null
                                        },
                                        placeholder = virtualDemoExpectedCode,
                                        keyboardType = KeyboardType.Number,
                                        testTag = "sign_up_virtual_otp_input"
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OrynPrimaryButton(
                                        text = "Verify Virtual Email (Demo)",
                                        containerColor = OrynEspresso,
                                        onClick = {
                                            if (virtualDemoOtp == virtualDemoExpectedCode) {
                                                virtualEmailVerifiedDemo = true
                                                virtualEmailStatusMessage = "Alias ${virtualEmail.trim()} verified in demo mode and attached to your sign-up draft."
                                                errorMessage = null
                                            } else {
                                                errorMessage = "Enter the 6-digit demo relay code ($virtualDemoExpectedCode)."
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("sign_up_verify_virtual_email_button")
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OrynPrimaryButton(
                                        text = "Continue to Profile Setup",
                                        containerColor = OrynEspresso,
                                        onClick = {
                                            if (displayName.isBlank()) displayName = "Maya"
                                            if (ageText.isBlank()) ageText = "28"
                                            if (cityName.isBlank()) cityName = "London"
                                            acceptedPledge = true
                                            val draft = buildValidatedDraft() ?: return@OrynPrimaryButton
                                            onPrepareSignUpDraft(draft)
                                            onEmailSignUpSuccess(draft)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("sign_up_virtual_verified_continue_button")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Community Pledge Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        acceptedPledge = !acceptedPledge
                        errorMessage = null
                    }
                    .minimumInteractiveComponentSize()
                    .testTag("sign_up_pledge_row")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = acceptedPledge,
                        onCheckedChange = {
                            acceptedPledge = it
                            errorMessage = null
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = OrynEspresso,
                            uncheckedColor = OrynUmber,
                            checkmarkColor = OrynAlabaster
                        ),
                        modifier = Modifier.testTag("sign_up_pledge_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(id = R.string.sign_up_pledge),
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynEspresso
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Verification & Account Creation Card
            Text(
                text = "3. VERIFY & CREATE ACCOUNT",
                style = MaterialTheme.typography.labelSmall,
                color = OrynTerracotta,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OrynSelectableChip(
                    label = "Email",
                    selected = methodTab == 0,
                    onClick = {
                        methodTab = 0
                        errorMessage = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sign_up_tab_email")
                )
                OrynSelectableChip(
                    label = "Google",
                    selected = methodTab == 1,
                    onClick = {
                        methodTab = 1
                        errorMessage = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sign_up_tab_google")
                )
                OrynSelectableChip(
                    label = "Phone",
                    selected = methodTab == 2,
                    onClick = {
                        methodTab = 2
                        errorMessage = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sign_up_tab_phone")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (methodTab == 0) {
                OrynEditorialCard(
                    containerColor = OrynLinen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Filled.AlternateEmail,
                                contentDescription = null,
                                tint = OrynEspresso,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sign up with your email or virtual relay address and continue straight to profile setup — no Google account or phone OTP required.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OrynInputField(
                            label = "Sign-Up Email Address",
                            value = virtualEmail,
                            onValueChange = {
                                virtualEmail = it.take(120)
                                virtualPingSent = false
                                virtualEmailVerifiedDemo = false
                                errorMessage = null
                            },
                            placeholder = "you@example.com or maya.4829@privaterelay.oryn.app",
                            keyboardType = KeyboardType.Email,
                            testTag = "sign_up_email_input"
                        )
                        if (virtualEmail.isBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OrynSelectableChip(
                                label = "Use Virtual Relay Alias",
                                selected = false,
                                onClick = {
                                    virtualEmail = generateVirtualAliasEmail(displayName)
                                    useVirtualRelayAlias = true
                                    errorMessage = null
                                },
                                modifier = Modifier.testTag("sign_up_email_tab_alias_chip")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OrynPrimaryButton(
                    text = "Create Account with Email & Continue",
                    containerColor = OrynEspresso,
                    onClick = {
                        if (virtualEmail.trim().isEmpty()) {
                            errorMessage = "Enter an email address or tap 'Use Virtual Relay Alias' to continue."
                            return@OrynPrimaryButton
                        }
                        val draft = buildValidatedDraft() ?: return@OrynPrimaryButton
                        errorMessage = null
                        onPrepareSignUpDraft(draft)
                        onEmailSignUpSuccess(draft)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_up_email_continue_button")
                )
            } else if (methodTab == 1) {
                OrynEditorialCard(
                    containerColor = OrynLinen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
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
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Your Google account securely creates your Oryn membership and syncs your profile across devices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OrynPrimaryButton(
                    text = "Create Account with Google",
                    isLoading = isLoadingGoogle,
                    containerColor = OrynEspresso,
                    onClick = {
                        val draft = buildValidatedDraft() ?: return@OrynPrimaryButton
                        onPrepareSignUpDraft(draft)
                        errorMessage = null
                        isLoadingGoogle = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoadingGoogle = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoadingGoogle = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoadingGoogle = false
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_up_google_button")
                )
            } else {
                OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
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

                        Spacer(modifier = Modifier.height(12.dp))

                        OrynInputField(
                            label = "Phone Number (Real or Test)",
                            value = phoneNumber,
                            onValueChange = {
                                phoneNumber = it
                                errorMessage = null
                            },
                            placeholder = "+1 650-555-3434 or 555-0199",
                            keyboardType = KeyboardType.Phone,
                            testTag = "sign_up_phone_input"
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
                                modifier = Modifier.testTag("sign_up_fake_mode_chip")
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
                                val draft = buildValidatedDraft() ?: return@OrynOutlinedButton
                                onPrepareSignUpDraft(draft)
                                val normalized = PhoneNumberFormatter.normalizeToE164(phoneNumber)
                                if (normalized == null) {
                                    errorMessage = "Enter a valid phone or fake number (e.g. +1 650-555-3434 or 555-0199)."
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
                                                errorMessage = err.localizedMessage ?: "Account creation failed."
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
                                .testTag("sign_up_send_otp_button")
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
                                            modifier = Modifier.testTag("sign_up_fill_sandbox_otp_chip")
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
                                testTag = "sign_up_otp_input"
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OrynPrimaryButton(
                                text = "Verify & Create Account",
                                isLoading = isVerifyingCode,
                                containerColor = OrynEspresso,
                                onClick = {
                                    val draft = buildValidatedDraft() ?: return@OrynPrimaryButton
                                    onPrepareSignUpDraft(draft)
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
                                                val updatedDraft = draft.copy(phoneNumber = verifiedPhone)
                                                sandboxOtpHint = null
                                                errorMessage = null
                                                onPrepareSignUpDraft(updatedDraft)
                                                onEmailSignUpSuccess(updatedDraft)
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
                                    .testTag("sign_up_verify_otp_button")
                            )
                        }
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
                        if (methodTab == 2) {
                            if (!allowFakeNumberMode) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OrynOutlinedButton(
                                    text = "Enable Fake/Test Number Mode",
                                    onClick = {
                                        allowFakeNumberMode = true
                                        errorMessage = null
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OrynOutlinedButton(
                                text = "Use Email Instead",
                                onClick = {
                                    methodTab = 0
                                    errorMessage = null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sign_up_switch_to_email_button")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(
                onClick = onNavigateBackToSignIn,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .minimumInteractiveComponentSize()
                    .testTag("already_have_account_button")
            ) {
                Text(
                    text = stringResource(id = R.string.already_have_account),
                    style = MaterialTheme.typography.labelLarge,
                    color = OrynEspresso,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
