package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.PhoneNumberFormatter
import com.example.data.findActivity
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import com.example.ui.components.MapboxRadiusPickerCard
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.components.OrynVerifiedBadge
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.OrynViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingFlowScreen(
    viewModel: OrynViewModel,
    existingAccount: UserAccount,
    existingProfile: DiscoveryProfile
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val otpState by viewModel.phoneOtpState.collectAsStateWithLifecycle()
    val mapboxResults by viewModel.mapboxResults.collectAsStateWithLifecycle()
    val isSearchingPlaces by viewModel.isSearchingPlaces.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var currentStep by remember { mutableIntStateOf(1) }

    // Draft profile & account fields
    var displayName by remember { mutableStateOf(existingProfile.displayName.ifBlank { "" }) }
    var ageText by remember { mutableStateOf(existingProfile.age.toString()) }
    var gender by remember { mutableStateOf(existingProfile.gender.ifBlank { "Woman" }) }
    var maritalStatus by remember { mutableStateOf(existingProfile.maritalStatus.ifBlank { "Never Married" }) }
    var occupation by remember { mutableStateOf(existingProfile.occupation) }
    var education by remember { mutableStateOf(existingProfile.education) }
    var heritage by remember { mutableStateOf(existingProfile.heritage) }

    var photoUriString by remember { mutableStateOf(existingProfile.photoUrl) }
    var bio by remember { mutableStateOf(existingProfile.bio) }
    var promptQuestion by remember {
        mutableStateOf(existingProfile.promptQuestion.ifBlank { "Together, we could..." })
    }
    var promptAnswer by remember { mutableStateOf(existingProfile.promptAnswer) }

    var faith by remember { mutableStateOf(existingProfile.faith.ifBlank { "Muslim" }) }
    var practiceLevel by remember {
        mutableStateOf(existingProfile.practiceLevel.ifBlank { "Practicing Regularly" })
    }
    var selectedTags by remember {
        mutableStateOf(existingProfile.lifestyleTags.ifEmpty { listOf("Quiet Mornings", "Culinary Arts") })
    }

    var latitude by remember { mutableStateOf(existingAccount.latitude) }
    var longitude by remember { mutableStateOf(existingAccount.longitude) }
    var cityName by remember { mutableStateOf(existingAccount.cityName.ifBlank { "London" }) }
    var neighborhoodName by remember { mutableStateOf(existingAccount.neighborhoodName.ifBlank { "Marylebone" }) }
    var maxDistanceKm by remember { mutableLongStateOf(existingAccount.maxDistanceKm) }
    var locationPrecision by remember { mutableStateOf(existingAccount.locationPrecision) }
    var reachMode by remember { mutableStateOf(existingAccount.reachMode) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUriString = uri.toString()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.resolveDeviceGpsLocation(context) { place ->
                latitude = place.latitude
                longitude = place.longitude
                cityName = place.cityName
                neighborhoodName = place.neighborhoodName
            }
        }
    }

    BackHandler(enabled = currentStep > 1) {
        currentStep -= 1
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            // Top Progress Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (currentStep > 1) {
                        IconButton(
                            onClick = { currentStep -= 1 },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous step",
                                tint = OrynEspresso
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    Text(
                        text = "STEP $currentStep OF 5",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta
                    )

                    Spacer(modifier = Modifier.size(48.dp))
                }

                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { currentStep / 5f },
                    color = OrynEspresso,
                    trackColor = OrynSand,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                when (currentStep) {
                    1 -> {
                        Text(
                            text = "Let's start with you.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = OrynEspresso
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Share the foundational details that shape your story.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OrynUmber
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        OrynInputField(
                            label = "Preferred First Name",
                            value = displayName,
                            onValueChange = { displayName = it },
                            placeholder = "e.g. Maya",
                            testTag = "onboarding_name_input"
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        OrynInputField(
                            label = "Age (18+)",
                            value = ageText,
                            onValueChange = { ageText = it.filter(Char::isDigit).take(2) },
                            placeholder = "28",
                            keyboardType = KeyboardType.Number,
                            testTag = "onboarding_age_input"
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Text("Identity", style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Woman", "Man", "Non-binary").forEach { option ->
                                OrynSelectableChip(
                                    label = option,
                                    selected = gender == option,
                                    onClick = { gender = option }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Marital Status", style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Never Married", "Divorced", "Widowed").forEach { status ->
                                OrynSelectableChip(
                                    label = status,
                                    selected = maritalStatus == status,
                                    onClick = { maritalStatus = status }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        OrynInputField(
                            label = "Career / Occupation",
                            value = occupation,
                            onValueChange = { occupation = it },
                            placeholder = "e.g. Architectural Designer"
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OrynInputField(
                            label = "Education",
                            value = education,
                            onValueChange = { education = it },
                            placeholder = "e.g. Master's Degree"
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OrynInputField(
                            label = "Cultural Roots & Heritage",
                            value = heritage,
                            onValueChange = { heritage = it },
                            placeholder = "e.g. British South Asian"
                        )
                    }

                    2 -> {
                        Text(
                            text = "Secure Phone Verification",
                            style = MaterialTheme.typography.headlineLarge,
                            color = OrynEspresso
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Oryn uses Firebase Phone OTP checks to keep our sanctuary authentic. Your number stays private.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OrynUmber
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        if (otpState.verified || existingAccount.phoneVerified) {
                            OrynVerifiedBadge(label = "Phone Number Verified")
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Delivery Channel",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OrynEspresso
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("sms" to "SMS", "whatsapp" to "WhatsApp", "voice" to "Voice Call").forEach { (key, label) ->
                                        OrynSelectableChip(
                                            label = label,
                                            selected = otpState.channel == key,
                                            onClick = { viewModel.updatePhoneChannel(key) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                OrynInputField(
                                    label = "Private Phone Number (Real or Test)",
                                    value = otpState.phoneNumber,
                                    onValueChange = viewModel::updatePhoneDraft,
                                    placeholder = "+1 650-555-3434 or 555-0199",
                                    keyboardType = KeyboardType.Phone,
                                    testTag = "phone_number_input"
                                )

                                val normalizedPreview = remember(otpState.phoneNumber) {
                                    PhoneNumberFormatter.normalizeToE164(otpState.phoneNumber)
                                }
                                if (normalizedPreview != null && normalizedPreview != otpState.phoneNumber.trim()) {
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
                                            selected = otpState.phoneNumber == sample,
                                            onClick = { viewModel.updatePhoneDraft(sample) }
                                        )
                                    }
                                    OrynSelectableChip(
                                        label = if (otpState.allowFakeNumberTesting) "Fake/Test Mode: ON" else "Fake/Test Mode: OFF",
                                        selected = otpState.allowFakeNumberTesting,
                                        onClick = { viewModel.setFakeNumberTestingMode(!otpState.allowFakeNumberTesting) },
                                        modifier = Modifier.testTag("onboarding_fake_mode_chip")
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                OrynOutlinedButton(
                                    text = when {
                                        otpState.isSending -> "Sending Code..."
                                        otpState.countdownSeconds > 0 -> "Resend in ${otpState.countdownSeconds}s"
                                        otpState.codeSent -> "Resend Verification Code"
                                        else -> "Send Verification Code"
                                    },
                                    enabled = !otpState.isSending && otpState.countdownSeconds == 0 && activity != null,
                                    leadingIcon = if (otpState.channel == "voice") Icons.Filled.Phone else Icons.Filled.Sms,
                                    onClick = {
                                        if (activity != null) viewModel.sendPhoneOtp(activity)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("send_otp_button")
                                )

                                if (otpState.codeSent) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    val sandboxHint = otpState.sandboxOtpHint
                                    if (!sandboxHint.isNullOrBlank()) {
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
                                                    text = "Test OTP (Sandbox): $sandboxHint",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = OrynEspresso,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OrynSelectableChip(
                                                    label = "Fill $sandboxHint",
                                                    selected = otpState.otpCode == sandboxHint,
                                                    onClick = { viewModel.updateOtpCode(sandboxHint) },
                                                    modifier = Modifier.testTag("onboarding_fill_sandbox_otp_chip")
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                    }
                                    OrynInputField(
                                        label = "6-Digit Verification Code",
                                        value = otpState.otpCode,
                                        onValueChange = viewModel::updateOtpCode,
                                        placeholder = sandboxHint ?: "123456",
                                        keyboardType = KeyboardType.Number,
                                        testTag = "otp_code_input"
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OrynPrimaryButton(
                                        text = "Verify & Confirm Phone",
                                        isLoading = otpState.isVerifying,
                                        onClick = { viewModel.verifyOtpCode() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("verify_otp_button")
                                    )
                                } else if (!otpState.verified && !existingAccount.phoneVerified && normalizedPreview != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(
                                        onClick = {
                                            viewModel.saveUnverifiedContactPhone { currentStep = 3 }
                                        },
                                        enabled = !otpState.isSavingContact,
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .testTag("save_unverified_phone_button")
                                    ) {
                                        Text(
                                            text = "Save number without OTP & continue",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = OrynTerracotta
                                        )
                                    }
                                }

                                if (!otpState.errorMessage.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = OrynCrimsonSoft,
                                        border = BorderStroke(1.dp, OrynCrimson.copy(alpha = 0.2f))
                                    ) {
                                        Text(
                                            text = otpState.errorMessage ?: "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OrynCrimson,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (!otpState.verified && !existingAccount.phoneVerified) {
                            Spacer(modifier = Modifier.height(10.dp))
                            TextButton(
                                onClick = { currentStep = 3 },
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .testTag("skip_otp_for_now")
                            ) {
                                Text(
                                    text = "Complete phone verification later in Settings",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OrynUmber
                                )
                            }
                        }
                    }

                    3 -> {
                        Text(
                            text = "Your Photo & Voice",
                            style = MaterialTheme.typography.headlineLarge,
                            color = OrynEspresso
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Choose a clear, warm portrait and share a prompt that invites meaningful conversation.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OrynUmber
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(144.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(OrynLinen)
                                        .border(1.dp, OrynOutline, RoundedCornerShape(24.dp))
                                        .clickable {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .testTag("pick_profile_photo_box"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (photoUriString.isNotBlank()) {
                                        AsyncImage(
                                            model = photoUriString,
                                            contentDescription = "Selected profile portrait",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Filled.AddAPhoto,
                                                contentDescription = "Select photo",
                                                tint = OrynTerracotta,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Tap to choose photo",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = OrynEspresso
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Natural daylight, clear face framing, zero heavy filters.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynUmber
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        OrynInputField(
                            label = "About You",
                            value = bio,
                            onValueChange = { bio = it.take(450) },
                            placeholder = "What brings you peace and purpose right now?",
                            singleLine = false
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Prompt Question", style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Together, we could...",
                                "My non-negotiable in faith & life...",
                                "On Sunday mornings, you'll find me..."
                            ).forEach { q ->
                                OrynSelectableChip(
                                    label = q,
                                    selected = promptQuestion == q,
                                    onClick = { promptQuestion = q }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OrynInputField(
                            label = "Your Prompt Answer",
                            value = promptAnswer,
                            onValueChange = { promptAnswer = it.take(350) },
                            placeholder = "Finding stillness between design deadlines and quiet morning tea.",
                            singleLine = false
                        )
                    }

                    4 -> {
                        Text(
                            text = "Faith & Worldview",
                            style = MaterialTheme.typography.headlineLarge,
                            color = OrynEspresso
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Aligning on core values makes every introduction more intentional.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OrynUmber
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        Text("Primary Faith / Worldview", style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Muslim", "Christian", "Jewish", "Hindu", "Sikh", "Spiritual", "Agnostic", "Other").forEach { f ->
                                OrynSelectableChip(
                                    label = f,
                                    selected = faith == f,
                                    onClick = { faith = f }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Text("Observance & Rhythm", style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Practicing Regularly", "Moderate & Growing", "Spiritual & Values-Focused").forEach { level ->
                                OrynSelectableChip(
                                    label = level,
                                    selected = practiceLevel == level,
                                    onClick = { practiceLevel = level }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Text("Values & Daily Rhythm (Pick up to 5)", style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                        Spacer(modifier = Modifier.height(8.dp))
                        val tagOptions = listOf(
                            "Quiet Mornings", "Culinary Arts", "Architecture", "Bookshops",
                            "Family-Centered", "Tea Rituals", "Nature Walks", "Community Service", "Travel"
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tagOptions.forEach { tag ->
                                val isSelected = tag in selectedTags
                                OrynSelectableChip(
                                    label = tag,
                                    selected = isSelected,
                                    onClick = {
                                        selectedTags = if (isSelected) {
                                            selectedTags - tag
                                        } else if (selectedTags.size < 5) {
                                            selectedTags + tag
                                        } else {
                                            selectedTags
                                        }
                                    }
                                )
                            }
                        }
                    }

                    5 -> {
                        Text(
                            text = "Where are you rooted?",
                            style = MaterialTheme.typography.headlineLarge,
                            color = OrynEspresso
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Set your Mapbox discovery radius and neighborhood privacy preferences.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OrynUmber
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        MapboxRadiusPickerCard(
                            latitude = latitude,
                            longitude = longitude,
                            cityName = cityName,
                            neighborhoodName = neighborhoodName,
                            radiusKm = maxDistanceKm,
                            locationPrecision = locationPrecision,
                            reachMode = reachMode,
                            hasLiveMapboxToken = viewModel.mapboxRepository.hasLiveToken(),
                            staticMapUrl = viewModel.mapboxRepository.buildStaticMapUrl(latitude, longitude, maxDistanceKm),
                            searchResults = mapboxResults,
                            isSearching = isSearchingPlaces,
                            onSearchQuery = viewModel::searchMapboxPlaces,
                            onSelectPlace = { place ->
                                latitude = place.latitude
                                longitude = place.longitude
                                cityName = place.cityName
                                neighborhoodName = place.neighborhoodName
                            },
                            onRequestGps = {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            onRadiusChanged = { maxDistanceKm = it },
                            onCoordinatesPan = { lat, lon ->
                                latitude = lat
                                longitude = lon
                            },
                            onPrecisionChanged = { locationPrecision = it },
                            onReachModeChanged = { reachMode = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Sticky Bottom CTA
            Surface(
                color = OrynCream,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    val parsedAge = ageText.toLongOrNull()?.coerceIn(18L, 99L) ?: 28L
                    if (currentStep < 5) {
                        val canContinue = when (currentStep) {
                            1 -> displayName.trim().isNotEmpty()
                            else -> true
                        }
                        OrynPrimaryButton(
                            text = "Continue",
                            enabled = canContinue,
                            onClick = { currentStep += 1 },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_continue_button")
                        )
                    } else {
                        OrynPrimaryButton(
                            text = "Complete My Profile",
                            isLoading = isSaving,
                            onClick = {
                                val normalizedDraftPhone = PhoneNumberFormatter.normalizeToE164(otpState.phoneNumber).orEmpty()
                                val updatedAccount = existingAccount.copy(
                                    phoneNumber = normalizedDraftPhone.ifBlank { existingAccount.phoneNumber },
                                    phoneVerified = otpState.verified || existingAccount.phoneVerified,
                                    phoneChannel = otpState.channel,
                                    maxDistanceKm = maxDistanceKm,
                                    locationPrecision = locationPrecision,
                                    reachMode = reachMode,
                                    latitude = latitude,
                                    longitude = longitude,
                                    cityName = cityName,
                                    neighborhoodName = neighborhoodName,
                                    onboardingComplete = true
                                )
                                val updatedProfile = existingProfile.copy(
                                    displayName = displayName.trim().ifBlank { "Oryn Member" },
                                    age = parsedAge,
                                    gender = gender,
                                    maritalStatus = maritalStatus,
                                    bio = bio.trim(),
                                    faith = faith,
                                    practiceLevel = practiceLevel,
                                    heritage = heritage.trim(),
                                    occupation = occupation.trim(),
                                    education = education.trim(),
                                    cityName = cityName,
                                    neighborhoodName = neighborhoodName,
                                    latitude = latitude,
                                    longitude = longitude,
                                    lifestyleTags = selectedTags,
                                    promptQuestion = promptQuestion,
                                    promptAnswer = promptAnswer.trim(),
                                    photoUrl = photoUriString,
                                    phoneVerified = otpState.verified || existingAccount.phoneVerified,
                                    photoVerified = photoUriString.isNotBlank(),
                                    discoverable = !existingAccount.discreetMode
                                )
                                viewModel.completeOnboarding(updatedAccount, updatedProfile)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("complete_profile_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrynInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = OrynEspresso
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = OrynMutedTaupe) },
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = OrynEspresso,
                unfocusedBorderColor = OrynOutline,
                focusedContainerColor = OrynAlabaster,
                unfocusedContainerColor = OrynAlabaster
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
    }
}
