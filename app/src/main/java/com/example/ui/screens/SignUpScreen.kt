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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.PhoneNumberFormatter
import com.example.data.onGoogleSignInClicked
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import com.example.domain.catalog.GeoAddressTier
import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.model.DatingPreferences
import com.example.domain.model.SignUpDraft
import com.example.domain.model.displayGenderLabel
import com.example.ui.components.DatingPreferencesModalSheet
import com.example.ui.components.DatingPreferencesSummaryCard
import com.example.ui.components.FemaleHijabStatusSelector
import com.example.ui.components.MultiNationalitySelector
import com.example.ui.components.OrynCountryPickerSheet
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynOutlinedButton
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
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynSurfacePure
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.oryn.app.core.util.OrynValidators
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SignUpScreen(
    onNavigateBackToSignIn: () -> Unit,
    onPrepareSignUpDraft: (SignUpDraft) -> Unit,
    onEmailSignUpSuccess: (SignUpDraft) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val defaultDobMillis = remember {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(1998, Calendar.MARCH, 28, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    var displayName by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Woman") }
    var hijabStatus by remember { mutableStateOf(OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED) }
    var birthDateMillis by remember { mutableLongStateOf(defaultDobMillis) }
    var relationshipStatus by remember { mutableStateOf("Single") }
    var lifeChapterMenuExpanded by remember { mutableStateOf(false) }

    var selectedCountry by remember {
        mutableStateOf(OrynCountriesCatalog.findByIsoOrName("GBR") ?: OrynCountriesCatalog.allCountries.first())
    }
    var nationalities by remember { mutableStateOf(listOf("GBR")) }
    var nativeLanguage by remember { mutableStateOf("English") }
    var marriageIntention by remember { mutableStateOf(OrynFaithCatalog.marriageIntentionOptions.first()) }
    var hasChildren by remember { mutableStateOf(false) }
    var willingWithChildren by remember { mutableStateOf("Open") }
    var localPhone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var useVirtualRelayAlias by remember { mutableStateOf(false) }

    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var acceptedPledge by remember { mutableStateOf(true) }

    var showCountryModal by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDatingPreferencesSheet by remember { mutableStateOf(false) }
    var minPrefAge by remember { mutableStateOf(25L) }
    var maxPrefAge by remember { mutableStateOf(38L) }
    var datingPreferences by remember { mutableStateOf(DatingPreferences()) }
    var isLoadingGoogle by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onNavigateBackToSignIn)

    val formattedDob = remember(birthDateMillis) {
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(birthDateMillis))
    }
    val dobIso = remember(birthDateMillis) {
        SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(birthDateMillis))
    }
    val computedAge = remember(birthDateMillis) {
        val dobCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = birthDateMillis }
        val nowCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        var years = nowCal.get(Calendar.YEAR) - dobCal.get(Calendar.YEAR)
        if (nowCal.get(Calendar.DAY_OF_YEAR) < dobCal.get(Calendar.DAY_OF_YEAR)) years -= 1
        years.toLong()
    }

    val meetsPasswordCriteria = remember(password) {
        password.length >= 8 && password.any(Char::isDigit)
    }
    val passwordsMatch = remember(password, confirmPassword) {
        confirmPassword.isNotEmpty() && password == confirmPassword
    }

    fun generateAlias(name: String): String {
        val clean = name.trim().lowercase().replace(Regex("[^a-z0-9]"), "").ifEmpty { "oryn" }.take(12)
        return "$clean.${Random.nextInt(1000, 9999)}@privaterelay.oryn.app"
    }

    fun defaultCityForCountry(iso3: String): String = when (iso3) {
        "USA" -> "New York"
        "ARE" -> "Dubai"
        "CAN" -> "Toronto"
        "TUR" -> "Istanbul"
        else -> "London"
    }

    fun validateAndBuildDraft(requirePassword: Boolean): SignUpDraft? {
        if (displayName.trim().isEmpty()) {
            errorMessage = "Enter your preferred first name."
            return null
        }
        if (computedAge !in 18L..99L) {
            errorMessage = "You must be 18 or older to join Oryn."
            return null
        }
        val normalizedPhone = if (localPhone.filter(Char::isDigit).isNotEmpty()) {
            val rawCombined = if (localPhone.trim().startsWith("+")) {
                localPhone.trim()
            } else {
                "${selectedCountry.dialCode}${localPhone.filter(Char::isDigit).trimStart('0')}"
            }
            PhoneNumberFormatter.normalizeToE164(rawCombined) ?: run {
                errorMessage = "Enter a valid phone number."
                return null
            }
        } else {
            ""
        }
        val cleanEmail = email.trim()
        if (requirePassword && !OrynValidators.isValidEmail(cleanEmail)) {
            errorMessage = "Enter a valid email or generate a private relay alias."
            return null
        }
        if (requirePassword && !meetsPasswordCriteria) {
            errorMessage = "Password must be at least 8 characters and include at least 1 number."
            return null
        }
        if (requirePassword && password != confirmPassword) {
            errorMessage = "Confirm password does not match."
            return null
        }
        if (!acceptedPledge) {
            errorMessage = "Please confirm the 18+ community covenant before continuing."
            return null
        }
        return SignUpDraft(
            displayName = displayName.trim(),
            dateOfBirthIso = dobIso,
            age = computedAge,
            gender = gender,
            relationshipStatus = relationshipStatus,
            hijabStatus = if (gender.equals("Woman", ignoreCase = true)) hijabStatus else "",
            nationalities = nationalities.ifEmpty { listOf(selectedCountry.iso3) },
            originGeo = GeoAddressTier(
                region = selectedCountry.region,
                countryIso3 = selectedCountry.iso3,
                countryName = selectedCountry.name
            ),
            residenceGeo = GeoAddressTier(
                region = selectedCountry.region,
                countryIso3 = selectedCountry.iso3,
                countryName = selectedCountry.name,
                city = defaultCityForCountry(selectedCountry.iso3)
            ),
            nativeLanguage = nativeLanguage,
            marriageIntention = marriageIntention,
            hasChildren = hasChildren,
            childrenCount = if (hasChildren) 1 else 0,
            willingToMarryWithChildren = willingWithChildren,
            countryIso3 = selectedCountry.iso3,
            countryName = selectedCountry.name,
            dialCode = selectedCountry.dialCode,
            cityName = defaultCityForCountry(selectedCountry.iso3),
            email = cleanEmail,
            phoneNumber = normalizedPhone,
            isVirtualEmailAlias = useVirtualRelayAlias && cleanEmail.isNotBlank(),
            acceptedPledge = true,
            minAge = minPrefAge,
            maxAge = maxPrefAge,
            datingPreferences = datingPreferences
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
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            // Top bar: Back + Emblem left, "1 of 4 • The essentials" right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateBackToSignIn,
                        modifier = Modifier.testTag("sign_up_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = OrynInk
                        )
                    }
                    OrynRibbonEmblem(sizeDp = 30)
                }

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = OrynInk, fontWeight = FontWeight.SemiBold)) {
                            append("1 of 4")
                        }
                        withStyle(SpanStyle(color = OrynMutedTaupe)) {
                            append("  •  ")
                        }
                        withStyle(SpanStyle(color = OrynUmber)) {
                            append("The essentials")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(id = R.string.sign_up_title),
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
                color = OrynInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "A few details to begin your story.",
                style = MaterialTheme.typography.bodyMedium,
                color = OrynUmber
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Demo Pre-fill
            OrynOutlinedButton(
                text = "Auto-Fill Sample Basics & Relay Alias (Demo)",
                leadingIcon = Icons.Filled.AutoAwesome,
                onClick = {
                    if (displayName.isBlank()) {
                        displayName = if (gender.equals("Man", ignoreCase = true)) "Omar" else "Maya"
                    }
                    birthDateMillis = defaultDobMillis
                    localPhone = "7700 900123"
                    email = generateAlias(displayName)
                    useVirtualRelayAlias = true
                    password = "Secret123"
                    confirmPassword = "Secret123"
                    acceptedPledge = true
                    errorMessage = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_up_virtual_email_demo_button")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Section 1: Identity & Details
            OrynEditorialCard(
                containerColor = OrynAlabaster,
                borderColor = OrynOutline,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Identity & Details",
                        style = MaterialTheme.typography.titleMedium,
                        color = OrynInk,
                        fontWeight = FontWeight.SemiBold
                    )
                    HorizontalDivider(color = OrynOutline.copy(alpha = 0.7f))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Name", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(60); errorMessage = null },
                            placeholder = { Text("Maya", color = OrynMutedTaupe) },
                            singleLine = true,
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
                                .testTag("sign_up_name_input")
                        )
                    }

                    // Gender segmented Woman / Man pill selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Gender", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = OrynLinen,
                            border = BorderStroke(1.dp, OrynOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Woman", "Man").forEach { option ->
                                    val selected = gender == option
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (selected) OrynEspresso else OrynSurfacePure.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, if (selected) OrynEspresso else OrynOutline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { gender = option; errorMessage = null }
                                            .minimumInteractiveComponentSize()
                                            .testTag("sign_up_gender_${option.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 11.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = OrynCream,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = displayGenderLabel(option),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) OrynCream else OrynInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Male users discover female marriage candidates; female users discover male candidates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }

                    AnimatedVisibility(visible = gender == "Woman") {
                        FemaleHijabStatusSelector(
                            selectedHijabStatus = hijabStatus,
                            onHijabStatusChange = { hijabStatus = it }
                        )
                    }

                    // Date of birth interactive picker trigger
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Date of birth", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                            Text(
                                text = "$computedAge yrs",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (computedAge >= 18) OrynTerracotta else OrynCrimson
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = OrynSurfacePure,
                            border = BorderStroke(1.dp, OrynOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showDatePicker = true }
                                .testTag("sign_up_dob_picker")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 15.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formattedDob,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = OrynInk
                                )
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = "Select date of birth",
                                    tint = OrynUmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Marital Status Dropdown
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Marital status", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = OrynSurfacePure,
                                border = BorderStroke(1.dp, if (lifeChapterMenuExpanded) OrynEspresso else OrynOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { lifeChapterMenuExpanded = true }
                                    .testTag("sign_up_life_chapter_dropdown")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = relationshipStatus,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = OrynInk
                                    )
                                    Icon(
                                        imageVector = if (lifeChapterMenuExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Choose marital status",
                                        tint = OrynUmber
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = lifeChapterMenuExpanded,
                                onDismissRequest = { lifeChapterMenuExpanded = false },
                                modifier = Modifier.background(OrynSurfacePure)
                            ) {
                                OrynFaithCatalog.maritalStatusOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = OrynInk,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (relationshipStatus == option) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = null,
                                                        tint = OrynEspresso,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            relationshipStatus = option
                                            lifeChapterMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Helps tailor serious marriage introductions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }

                    MultiNationalitySelector(
                        title = "Nationality (independent from residence)",
                        subtitle = "Select one or more current nationalities.",
                        selectedNationalities = nationalities,
                        onNationalitiesChange = { nationalities = it },
                        testTagPrefix = "sign_up_nat"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Native language", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OrynFaithCatalog.supportedLanguages.take(6).forEach { lang ->
                                FilterChip(
                                    selected = nativeLanguage == lang,
                                    onClick = { nativeLanguage = lang },
                                    label = { Text(lang) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Marriage intention", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OrynFaithCatalog.marriageIntentionOptions.forEach { option ->
                                FilterChip(
                                    selected = marriageIntention == option,
                                    onClick = { marriageIntention = option },
                                    label = { Text(option) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Have children?", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !hasChildren, onClick = { hasChildren = false }, label = { Text("No") })
                            FilterChip(selected = hasChildren, onClick = { hasChildren = true }, label = { Text("Yes") })
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Willing to marry someone with children?", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OrynFaithCatalog.willingWithChildrenOptions.forEach { option ->
                                FilterChip(
                                    selected = willingWithChildren == option,
                                    onClick = { willingWithChildren = option },
                                    label = { Text(option) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 2: Private Contact
            OrynEditorialCard(
                containerColor = OrynAlabaster,
                borderColor = OrynOutline,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Private Contact",
                        style = MaterialTheme.typography.titleMedium,
                        color = OrynInk,
                        fontWeight = FontWeight.SemiBold
                    )
                    HorizontalDivider(color = OrynOutline.copy(alpha = 0.7f))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Phone number", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = OrynSurfacePure,
                                border = BorderStroke(1.dp, OrynOutline),
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { showCountryModal = true }
                                    .testTag("sign_up_country_picker_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(selectedCountry.flag, style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = selectedCountry.dialCode,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OrynInk,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Select country",
                                        tint = OrynUmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = localPhone,
                                onValueChange = { localPhone = it.take(24); errorMessage = null },
                                placeholder = { Text("7700 900123", color = OrynMutedTaupe) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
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
                                    .weight(1f)
                                    .testTag("sign_up_phone_input")
                            )
                        }
                        Text(
                            text = "Your phone number stays private and can be used to sign in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Email address", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it.take(120); errorMessage = null },
                            placeholder = { Text("maya.patel@example.com", color = OrynMutedTaupe) },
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
                                .testTag("sign_up_email_input")
                        )
                        OrynSelectableChip(
                            label = "Generate Private Relay Alias",
                            selected = useVirtualRelayAlias && email.contains("privaterelay.oryn.app"),
                            onClick = {
                                email = generateAlias(displayName)
                                useVirtualRelayAlias = true
                                errorMessage = null
                            },
                            modifier = Modifier.testTag("sign_up_generate_virtual_email_button")
                        )
                        Text(
                            text = "Your email is never shown on your profile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 3: Account Security
            OrynEditorialCard(
                containerColor = OrynAlabaster,
                borderColor = OrynOutline,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Account Security",
                        style = MaterialTheme.typography.titleMedium,
                        color = OrynInk,
                        fontWeight = FontWeight.SemiBold
                    )
                    HorizontalDivider(color = OrynOutline.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Password", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Text(
                            text = "Min 8 chars, 1 number",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(80); errorMessage = null },
                        placeholder = { Text("Create a strong password", color = OrynMutedTaupe) },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = OrynUmber
                                )
                            }
                        },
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
                            .testTag("sign_up_password_input")
                    )

                    if (password.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = {
                                    when {
                                        meetsPasswordCriteria -> 1f
                                        password.length >= 6 -> 0.55f
                                        else -> 0.25f
                                    }
                                },
                                color = if (meetsPasswordCriteria) OrynSage else OrynTerracotta,
                                trackColor = OrynSand,
                                modifier = Modifier
                                    .width(52.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = if (meetsPasswordCriteria) {
                                    "Password meets security criteria"
                                } else {
                                    "Add at least 8 characters and 1 number"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (meetsPasswordCriteria) OrynSage else OrynTerracotta
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Confirm password", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        if (passwordsMatch) {
                            Text(
                                text = "Passwords match",
                                style = MaterialTheme.typography.labelMedium,
                                color = OrynSage
                            )
                        }
                    }

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it.take(80); errorMessage = null },
                        placeholder = { Text("Re-enter password", color = OrynMutedTaupe) },
                        singleLine = true,
                        visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                Icon(
                                    imageVector = if (confirmPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Toggle confirm password visibility",
                                    tint = OrynUmber
                                )
                            }
                        },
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
                            .testTag("sign_up_confirm_password_input")
                    )
                    Text(
                        text = "Re-enter your password to confirm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 4: Dating Preferences
            OrynEditorialCard(
                containerColor = OrynAlabaster,
                borderColor = OrynOutline,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Partner Marriage Preferences",
                        style = MaterialTheme.typography.titleMedium,
                        color = OrynInk,
                        fontWeight = FontWeight.SemiBold
                    )
                    HorizontalDivider(color = OrynOutline.copy(alpha = 0.7f))
                    DatingPreferencesSummaryCard(
                        preferences = datingPreferences,
                        onOpenPreferences = { showDatingPreferencesSheet = true },
                        testTag = "sign_up_dating_preferences_button",
                        minAge = minPrefAge,
                        maxAge = maxPrefAge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Compact 18+ Community Covenant Pledge
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { acceptedPledge = !acceptedPledge; errorMessage = null }
                    .minimumInteractiveComponentSize()
                    .testTag("sign_up_pledge_row")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = acceptedPledge,
                        onCheckedChange = { acceptedPledge = it; errorMessage = null },
                        colors = CheckboxDefaults.colors(
                            checkedColor = OrynEspresso,
                            uncheckedColor = OrynUmber,
                            checkmarkColor = OrynCream
                        ),
                        modifier = Modifier.testTag("sign_up_pledge_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sign_up_pledge),
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynInk
                    )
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

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val draft = validateAndBuildDraft(requirePassword = true) ?: return@Button
                    onPrepareSignUpDraft(draft)
                    onEmailSignUpSuccess(draft)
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
                    .testTag("sign_up_email_continue_button")
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                enabled = !isLoadingGoogle,
                onClick = {
                    if (computedAge !in 18L..99L) {
                        errorMessage = "You must be 18 or older to join Oryn."
                        return@TextButton
                    }
                    if (!acceptedPledge) {
                        errorMessage = "Please confirm the 18+ community covenant before continuing."
                        return@TextButton
                    }
                    val draft = validateAndBuildDraft(requirePassword = false) ?: SignUpDraft(
                        displayName = displayName.trim(),
                        dateOfBirthIso = dobIso,
                        age = computedAge,
                        gender = gender,
                        relationshipStatus = relationshipStatus,
                        hijabStatus = if (gender.equals("Woman", ignoreCase = true)) hijabStatus else "",
                        nationalities = nationalities.ifEmpty { listOf(selectedCountry.iso3) },
                        originGeo = GeoAddressTier(
                            region = selectedCountry.region,
                            countryIso3 = selectedCountry.iso3,
                            countryName = selectedCountry.name
                        ),
                        residenceGeo = GeoAddressTier(
                            region = selectedCountry.region,
                            countryIso3 = selectedCountry.iso3,
                            countryName = selectedCountry.name,
                            city = defaultCityForCountry(selectedCountry.iso3)
                        ),
                        nativeLanguage = nativeLanguage,
                        marriageIntention = marriageIntention,
                        hasChildren = hasChildren,
                        childrenCount = if (hasChildren) 1 else 0,
                        willingToMarryWithChildren = willingWithChildren,
                        countryIso3 = selectedCountry.iso3,
                        countryName = selectedCountry.name,
                        dialCode = selectedCountry.dialCode,
                        cityName = defaultCityForCountry(selectedCountry.iso3),
                        email = email.trim(),
                        phoneNumber = "",
                        isVirtualEmailAlias = useVirtualRelayAlias && email.trim().isNotBlank(),
                        acceptedPledge = acceptedPledge,
                        minAge = minPrefAge,
                        maxAge = maxPrefAge,
                        datingPreferences = datingPreferences
                    )
                    errorMessage = null
                    onPrepareSignUpDraft(draft)
                    isLoadingGoogle = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { isLoadingGoogle = false; onAuthSuccess() },
                        onAuthError = { isLoadingGoogle = false; errorMessage = it },
                        scope = scope,
                        onAuthCancelled = { isLoadingGoogle = false }
                    )
                },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("sign_up_google_button")
            ) {
                Text(
                    text = if (isLoadingGoogle) "Connecting Google..." else "Continue with Google • Cloud Sync",
                    style = MaterialTheme.typography.labelLarge,
                    color = OrynTerracotta
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showCountryModal) {
        OrynCountryPickerSheet(
            title = "Select Country & Dial Code",
            selectedIsoCodes = setOf(selectedCountry.iso3),
            onDismiss = { showCountryModal = false },
            onSelectCountry = { country -> selectedCountry = country }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = birthDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { birthDateMillis = it }
                        errorMessage = null
                        showDatePicker = false
                    }
                ) {
                    Text("Apply", color = OrynEspresso, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = OrynUmber)
                }
            },
            colors = DatePickerDefaults.colors(containerColor = OrynCream)
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = OrynCream,
                    selectedDayContainerColor = OrynEspresso,
                    selectedDayContentColor = OrynCream,
                    todayDateBorderColor = OrynTerracotta,
                    todayContentColor = OrynEspresso
                )
            )
        }
    }

    if (showDatingPreferencesSheet) {
        DatingPreferencesModalSheet(
            initialPreferences = datingPreferences,
            onDismiss = { showDatingPreferencesSheet = false },
            initialMinAge = minPrefAge,
            initialMaxAge = maxPrefAge,
            onSavePreferencesWithAge = { updated, newMinAge, newMaxAge ->
                minPrefAge = newMinAge
                maxPrefAge = newMaxAge
                datingPreferences = updated
            }
        )
    }
}
