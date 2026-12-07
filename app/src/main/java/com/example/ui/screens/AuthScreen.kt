package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.PhoneNumberFormatter
import com.example.data.onGoogleSignInClicked
import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.model.DemoPersona
import com.example.ui.components.OrynCountryPickerSheet
import com.example.ui.components.OrynRibbonEmblem
import com.example.ui.components.OrynSelectableChip
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSurfacePure
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.oryn.app.core.util.OrynValidators

@Composable
fun AuthScreen(
    onBackToWelcome: () -> Unit,
    onAuthSuccess: () -> Unit,
    onEnterInteractiveDemo: (DemoPersona) -> Unit,
    onNavigateToSignUp: () -> Unit,
    onNavigateToRecovery: () -> Unit,
    onEmailContinue: (String) -> Unit,
    onPhoneContinue: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authTab by remember { mutableIntStateOf(0) } // 0 = Phone, 1 = Email
    var selectedCountry by remember {
        mutableStateOf(OrynCountriesCatalog.findByIsoOrName("USA") ?: OrynCountriesCatalog.allCountries.first())
    }
    var localPhoneInput by remember { mutableStateOf("") }
    var emailAddress by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var showCountryPicker by remember { mutableStateOf(false) }
    var isLoadingGoogle by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBackToWelcome)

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
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top App Bar: Back + Emblem + "Welcome Back" on left, Espresso profile badge on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBackToWelcome,
                        modifier = Modifier.testTag("auth_back_to_welcome_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to welcome",
                            tint = OrynInk
                        )
                    }
                    OrynRibbonEmblem(sizeDp = 28)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Welcome Back",
                        style = MaterialTheme.typography.titleLarge,
                        color = OrynInk
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = OrynEspresso,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { onEnterInteractiveDemo(DemoPersona.MAYA) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Quick Maya Demo",
                            tint = OrynCream,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Centered Emblem Badge + Oryn + Welcome back.
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = OrynAlabaster,
                border = BorderStroke(1.dp, OrynOutline),
                shadowElevation = 2.dp,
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
                color = OrynTerracotta,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Welcome back.",
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
                color = OrynInk,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Sign in with the email or phone number\nlinked to your account.",
                style = MaterialTheme.typography.bodyMedium,
                color = OrynUmber,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Phone / Email Pill Segmented Switcher
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    val isPhone = authTab == 0
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (isPhone) OrynSurfacePure else OrynLinen,
                        shadowElevation = if (isPhone) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { authTab = 0; errorMessage = null }
                            .minimumInteractiveComponentSize()
                            .testTag("auth_tab_phone")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Smartphone,
                                contentDescription = null,
                                tint = if (isPhone) OrynEspresso else OrynUmber,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Phone",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isPhone) OrynInk else OrynUmber
                            )
                        }
                    }

                    val isEmail = authTab == 1
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (isEmail) OrynSurfacePure else OrynLinen,
                        shadowElevation = if (isEmail) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { authTab = 1; errorMessage = null }
                            .minimumInteractiveComponentSize()
                            .testTag("auth_tab_email")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                tint = if (isEmail) OrynEspresso else OrynUmber,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Email",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isEmail) OrynInk else OrynUmber
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (authTab == 0) {
                // Phone number header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Phone number",
                        style = MaterialTheme.typography.titleSmall,
                        color = OrynInk
                    )
                    Text(
                        text = "SMS VERIFIED",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynMutedTaupe
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                // Unified Country Dial Code + Phone Number Field
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = OrynSurfacePure,
                    border = BorderStroke(1.dp, OrynOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showCountryPicker = true }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("auth_country_dial_picker")
                        ) {
                            Text(
                                text = selectedCountry.flag,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = selectedCountry.dialCode,
                                style = MaterialTheme.typography.titleSmall,
                                color = OrynInk,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Select country dial code",
                                tint = OrynUmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .width(1.dp)
                                .height(24.dp)
                                .background(OrynOutline)
                        )

                        BasicTextField(
                            value = localPhoneInput,
                            onValueChange = { localPhoneInput = it.take(24); errorMessage = null },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = OrynInk),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            cursorBrush = SolidColor(OrynEspresso),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (localPhoneInput.isEmpty()) {
                                        Text(
                                            text = "(555) 000-0000",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = OrynMutedTaupe
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("welcome_phone_input")
                        )
                    }
                }
            } else {
                // Email header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Email address",
                        style = MaterialTheme.typography.titleSmall,
                        color = OrynInk
                    )
                    Text(
                        text = "PRIVATE RELAY SUPPORTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynMutedTaupe
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = emailAddress,
                    onValueChange = { emailAddress = it.take(120); errorMessage = null },
                    placeholder = {
                        Text(
                            text = "maya.relay@privaterelay.oryn.app",
                            style = MaterialTheme.typography.bodyLarge,
                            color = OrynMutedTaupe
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = null,
                            tint = OrynUmber
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OrynEspresso,
                        unfocusedBorderColor = OrynOutline,
                        focusedContainerColor = OrynSurfacePure,
                        unfocusedContainerColor = OrynSurfacePure,
                        focusedTextColor = OrynInk,
                        unfocusedTextColor = OrynInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("welcome_email_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    OrynSelectableChip(
                        label = "Fill Relay: maya.relay@privaterelay.oryn.app",
                        selected = emailAddress == "maya.relay@privaterelay.oryn.app",
                        onClick = { emailAddress = "maya.relay@privaterelay.oryn.app"; errorMessage = null },
                        modifier = Modifier.testTag("welcome_demo_email_chip")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Password row with Forgot password? link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Password",
                    style = MaterialTheme.typography.titleSmall,
                    color = OrynInk
                )
                Text(
                    text = "Forgot password?",
                    style = MaterialTheme.typography.titleSmall,
                    color = OrynTerracotta,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateToRecovery() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("open_account_recovery_button")
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it.take(80); errorMessage = null },
                placeholder = {
                    Text(
                        text = "Enter your password",
                        style = MaterialTheme.typography.bodyLarge,
                        color = OrynMutedTaupe
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = OrynUmber
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = OrynUmber
                        )
                    }
                },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrynEspresso,
                    unfocusedBorderColor = OrynOutline,
                    focusedContainerColor = OrynSurfacePure,
                    unfocusedContainerColor = OrynSurfacePure,
                    focusedTextColor = OrynInk,
                    unfocusedTextColor = OrynInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_password_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Protected Intentional Space reassurance card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = OrynTerracottaSoft,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = OrynEspresso,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Protected Intentional Space",
                            style = MaterialTheme.typography.titleSmall,
                            color = OrynInk,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Your profile remains confidential and is shared only with prospective partners you intentionally approve.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = OrynCrimsonSoft,
                    border = BorderStroke(1.dp, OrynCrimson.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynCrimson,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Primary CTA: Sign In to Oryn
            Button(
                onClick = {
                    if (authTab == 0) {
                        val combined = if (localPhoneInput.trim().startsWith("+")) {
                            localPhoneInput.trim()
                        } else {
                            "${selectedCountry.dialCode}${localPhoneInput.filter(Char::isDigit)}"
                        }
                        val normalized = PhoneNumberFormatter.normalizeToE164(combined)
                        if (normalized == null || localPhoneInput.filter(Char::isDigit).length < 6) {
                            errorMessage = "Enter a valid phone number linked to your account."
                            return@Button
                        }
                        if (password.length < 6) {
                            errorMessage = "Enter your account password (at least 6 characters)."
                            return@Button
                        }
                        onPhoneContinue(normalized)
                    } else {
                        val cleanEmail = emailAddress.trim()
                        if (!OrynValidators.isValidEmail(cleanEmail)) {
                            errorMessage = "Enter a valid email address."
                            return@Button
                        }
                        if (password.length < 6) {
                            errorMessage = "Enter your account password (at least 6 characters)."
                            return@Button
                        }
                        onEmailContinue(cleanEmail)
                    }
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
                    .testTag("auth_sign_in_submit_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sign In to Oryn",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary Button: Identity Verified (Credential Manager / Google)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .clickable(enabled = !isLoadingGoogle) {
                        isLoadingGoogle = true
                        errorMessage = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoadingGoogle = false
                                onAuthSuccess()
                            },
                            onAuthError = {
                                isLoadingGoogle = false
                                errorMessage = it
                            },
                            scope = scope,
                            onAuthCancelled = { isLoadingGoogle = false }
                        )
                    }
                    .minimumInteractiveComponentSize()
                    .testTag("google_sign_in_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLoadingGoogle) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = OrynEspresso,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = null,
                            tint = OrynTerracotta,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Continue with Google • Cloud Sync",
                            style = MaterialTheme.typography.labelLarge,
                            color = OrynInk
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // New to Oryn? Create an account
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "New to Oryn? ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynUmber
                )
                Text(
                    text = "Create an account",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    color = OrynTerracotta,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateToSignUp() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("open_sign_up_button")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "“Built for meaningful connections, shared values,\nand deliberate beginnings.”",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontStyle = FontStyle.Italic,
                    fontFamily = MaterialTheme.typography.headlineSmall.fontFamily
                ),
                color = OrynMutedTaupe,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrynSelectableChip(
                    label = "Demo as Maya",
                    selected = false,
                    onClick = { onEnterInteractiveDemo(DemoPersona.MAYA) },
                    modifier = Modifier.testTag("demo_enter_maya_button")
                )
                OrynSelectableChip(
                    label = "Demo as Omar",
                    selected = false,
                    onClick = { onEnterInteractiveDemo(DemoPersona.OMAR) },
                    modifier = Modifier.testTag("demo_enter_omar_button")
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCountryPicker) {
        OrynCountryPickerSheet(
            title = "Select Country Code",
            selectedIsoCodes = setOf(selectedCountry.iso3),
            onDismiss = { showCountryPicker = false },
            onSelectCountry = { country -> selectedCountry = country }
        )
    }
}
