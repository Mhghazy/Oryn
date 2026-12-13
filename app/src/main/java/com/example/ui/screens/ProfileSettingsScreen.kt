package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PhoneNumberFormatter
import com.example.data.findActivity
import com.example.data.signOutFromOryn
import com.example.domain.model.DemoPersona
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import com.example.ui.components.DatingPreferencesModalSheet
import com.example.ui.components.DatingPreferencesSummaryCard
import com.example.ui.components.OrynAvatarCircle
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynInputField
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.components.OrynVerifiedBadge
import com.example.ui.theme.OrynAmber
import com.example.ui.theme.OrynAmberSoft
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.OrynViewModel
import com.oryn.app.core.util.GeohashHelper
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    viewModel: OrynViewModel,
    account: UserAccount,
    profile: DiscoveryProfile,
    isLocalSession: Boolean = false,
    onOpenAppSettings: () -> Unit = {},
    onOpenAccountRecovery: () -> Unit = {},
    onOpenMatchChat: (String) -> Unit = {},
    onSignOutLocal: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val activePersona by viewModel.activePersona.collectAsStateWithLifecycle()
    val idTelemetry by viewModel.idTelemetry.collectAsStateWithLifecycle()
    val mapboxResults by viewModel.mapboxResults.collectAsStateWithLifecycle()
    val isSearchingPlaces by viewModel.isSearchingPlaces.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val otpState by viewModel.phoneOtpState.collectAsStateWithLifecycle()

    var showPreviewSheet by remember { mutableStateOf(false) }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showIdScannerSheet by remember { mutableStateOf(false) }
    var showMapboxSheet by remember { mutableStateOf(false) }
    var showDatingPrefsSheet by remember { mutableStateOf(false) }
    var showMarriageEligibilitySheet by remember { mutableStateOf(false) }
    var showPhoneVerifyDialog by remember { mutableStateOf(false) }

    var minAge by remember(account.minAge) { mutableFloatStateOf(account.minAge.toFloat()) }
    var maxAge by remember(account.maxAge) { mutableFloatStateOf(account.maxAge.toFloat()) }
    var discreetMode by remember(account.discreetMode) { mutableStateOf(account.discreetMode) }
    var readReceipts by remember(account.readReceiptsEnabled) { mutableStateOf(account.readReceiptsEnabled) }
    var quietHours by remember(account.quietHoursEnabled) { mutableStateOf(account.quietHoursEnabled) }
    var verifiedOnly by remember(account.verifiedMembersOnly) { mutableStateOf(account.verifiedMembersOnly) }
    var openToAllTraditions by remember(account.openToAllTraditions) { mutableStateOf(account.openToAllTraditions) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sanctuary & Profile",
                style = MaterialTheme.typography.headlineLarge,
                color = OrynEspresso
            )
            IconButton(
                onClick = onOpenAppSettings,
                modifier = Modifier
                    .size(48.dp)
                    .background(OrynLinen, RoundedCornerShape(16.dp))
                    .border(1.dp, OrynOutline, RoundedCornerShape(16.dp))
                    .testTag("open_app_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Open App Settings",
                    tint = OrynEspresso
                )
            }
        }

        // Demo Persona Perspective Switcher (in Local/Demo sessions)
        if (isLocalSession) {
            OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "DEMO PERSPECTIVE SWITCHER",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(DemoPersona.MAYA, DemoPersona.OMAR).forEach { p ->
                            OrynSelectableChip(
                                label = p.displayLabel,
                                selected = activePersona == p,
                                onClick = { viewModel.switchDemoPersona(p) },
                                modifier = Modifier.testTag("switch_persona_${p.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Profile Summary & Completion Card
        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrynAvatarCircle(name = profile.displayName, photoUrl = profile.photoUrl, sizeDp = 64)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${profile.displayName}, ${profile.age}", style = MaterialTheme.typography.headlineSmall, color = OrynEspresso)
                        Text(
                            text = "${account.cityName} • ${profile.faithHierarchyLabel()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (account.idVerified || profile.idVerified) {
                                OrynVerifiedBadge("Verified ID")
                            }
                            if (account.phoneVerified) {
                                OrynVerifiedBadge("Phone Verified")
                            } else {
                                Surface(shape = RoundedCornerShape(14.dp), color = OrynAmberSoft) {
                                    Text(
                                        text = if (isLocalSession) "Demo Session" else "Phone OTP Pending",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OrynAmber,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                val completion = profile.completionPercent()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Profile Depth", style = MaterialTheme.typography.labelMedium, color = OrynEspresso)
                    Text("$completion%", style = MaterialTheme.typography.labelMedium, color = OrynTerracotta)
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { completion / 100f },
                    color = OrynEspresso,
                    trackColor = OrynSand,
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OrynOutlinedButton(
                        text = "Preview Card",
                        leadingIcon = Icons.Filled.Visibility,
                        onClick = { showPreviewSheet = true },
                        modifier = Modifier.weight(1f).testTag("preview_profile_button")
                    )
                    OrynPrimaryButton(
                        text = "Edit Profile",
                        leadingIcon = Icons.Filled.Edit,
                        onClick = { showEditProfileSheet = true },
                        modifier = Modifier.weight(1f).testTag("edit_profile_button")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OrynOutlinedButton(
                        text = if (account.idVerified) "ID Vault Verified ✓" else "Verify Photo ID",
                        leadingIcon = Icons.Filled.Badge,
                        onClick = { showIdScannerSheet = true },
                        modifier = Modifier.weight(1f).testTag("open_id_vault_button")
                    )
                    if (!account.phoneVerified && !isLocalSession) {
                        OrynOutlinedButton(
                            text = "Verify Phone",
                            leadingIcon = Icons.Filled.Phone,
                            onClick = { showPhoneVerifyDialog = true },
                            modifier = Modifier.weight(1f).testTag("open_phone_verify_button")
                        )
                    }
                }
            }
        }

        // Privacy Halo & Geographic Reach Card
        OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("PRIVACY HALO & GEOGRAPHIC REACH", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${account.neighborhoodName}, ${account.cityName} • ${account.maxDistanceKm} km (${account.reachMode.replaceFirstChar { it.uppercase() }})",
                    style = MaterialTheme.typography.titleMedium,
                    color = OrynEspresso
                )
                val countriesSummary = if ("ALL" in account.targetCountries) {
                    "All Countries (Global)"
                } else {
                    account.targetCountries.joinToString(", ")
                }
                Text(
                    text = "Countries: $countriesSummary • Precision: ${account.locationPrecision.replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynUmber
                )
                Spacer(modifier = Modifier.height(12.dp))
                OrynOutlinedButton(
                    text = "Edit Privacy Halo & Worldwide Reach",
                    leadingIcon = Icons.Filled.EditLocationAlt,
                    onClick = { showMapboxSheet = true },
                    modifier = Modifier.fillMaxWidth().testTag("edit_mapbox_zone_button")
                )
            }
        }

        // Discovery & Sanctuary Privacy Controls
        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("DISCOVERY & PRIVACY CONTROLS", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                Spacer(modifier = Modifier.height(12.dp))

                DatingPreferencesSummaryCard(
                    preferences = account.datingPreferences,
                    onOpenPreferences = { showDatingPrefsSheet = true },
                    testTag = "profile_dating_preferences_button"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OrynOutlinedButton(
                    text = "Strict Marriage & Geo Criteria",
                    leadingIcon = Icons.Filled.Edit,
                    onClick = { showMarriageEligibilitySheet = true },
                    modifier = Modifier.fillMaxWidth().testTag("profile_marriage_eligibility_button")
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Preferred Age Window", style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                    Text("${minAge.roundToLong()} – ${maxAge.roundToLong()} yrs", style = MaterialTheme.typography.titleSmall, color = OrynTerracotta)
                }
                RangeSlider(
                    value = minAge..maxAge,
                    onValueChange = { range -> minAge = range.start; maxAge = range.endInclusive },
                    valueRange = 18f..70f,
                    colors = SliderDefaults.colors(thumbColor = OrynEspresso, activeTrackColor = OrynTerracotta, inactiveTrackColor = OrynSand)
                )

                Spacer(modifier = Modifier.height(8.dp))
                PrivacyToggleRow(
                    title = "Discreet Mode",
                    subtitle = "Pause visibility in Discover while keeping active chats.",
                    checked = discreetMode,
                    onCheckedChange = { discreetMode = it }
                )
                Spacer(modifier = Modifier.height(8.dp))
                PrivacyToggleRow(
                    title = "Verified Members Only",
                    subtitle = "Show only members with ID or Phone verification.",
                    checked = verifiedOnly,
                    onCheckedChange = { verifiedOnly = it }
                )
                Spacer(modifier = Modifier.height(8.dp))
                PrivacyToggleRow(
                    title = "Open to All Religions",
                    subtitle = "Score religious compatibility across traditions without strict exclusion.",
                    checked = openToAllTraditions,
                    onCheckedChange = { openToAllTraditions = it }
                )
                Spacer(modifier = Modifier.height(8.dp))
                PrivacyToggleRow(
                    title = "Read Receipts",
                    subtitle = "Let connected partners see when you read messages.",
                    checked = readReceipts,
                    onCheckedChange = { readReceipts = it }
                )
                Spacer(modifier = Modifier.height(8.dp))
                PrivacyToggleRow(
                    title = "Evening Quiet Hours",
                    subtitle = "Pause non-urgent alerts after 10:00 PM local time.",
                    checked = quietHours,
                    onCheckedChange = { quietHours = it }
                )

                Spacer(modifier = Modifier.height(14.dp))
                OrynPrimaryButton(
                    text = "Save Sanctuary Preferences",
                    isLoading = isSaving,
                    onClick = {
                        val updatedAcc = account.copy(
                            minAge = minAge.roundToLong(),
                            maxAge = maxAge.roundToLong(),
                            discreetMode = discreetMode,
                            verifiedMembersOnly = verifiedOnly,
                            openToAllTraditions = openToAllTraditions,
                            readReceiptsEnabled = readReceipts,
                            quietHoursEnabled = quietHours
                        )
                        viewModel.updateAccountAndProfile(updatedAcc, profile)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_preferences_button")
                )
            }
        }

        // Security, Recovery & Sign Out
        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Session: ${account.email.ifBlank { account.phoneNumber.ifBlank { "Active Sanctuary" } }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isLocalSession) OrynAmberSoft else OrynLinen,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier.testTag("profile_sync_status_badge")
                    ) {
                        Text(
                            text = if (isLocalSession) "Local Mode" else "Cloud Synced",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLocalSession) OrynAmber else OrynEspresso,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                OrynOutlinedButton(
                    text = "App Settings & Preferences",
                    leadingIcon = Icons.Outlined.Settings,
                    onClick = onOpenAppSettings,
                    modifier = Modifier.fillMaxWidth().testTag("profile_app_settings_card_button")
                )
                OrynOutlinedButton(
                    text = "Account Recovery & Passkey Security",
                    leadingIcon = Icons.Filled.LockReset,
                    onClick = onOpenAccountRecovery,
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_recovery_button")
                )
                OrynOutlinedButton(
                    text = "Sign Out of Oryn",
                    leadingIcon = Icons.AutoMirrored.Filled.Logout,
                    onClick = {
                        if (isLocalSession) onSignOutLocal()
                        else signOutFromOryn(credentialManager, scope)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showPreviewSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPreviewSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = OrynCream
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text("Profile Card Preview", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)
                Spacer(modifier = Modifier.height(12.dp))
                DiscoveryProfileCard(profile = profile, distanceKm = 1)
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showEditProfileSheet) {
        ProfileEditModalSheet(
            profile = profile,
            isSaving = isSaving,
            onDismiss = { showEditProfileSheet = false },
            onSaveProfile = { updatedProf -> viewModel.updateAccountAndProfile(account, updatedProf) }
        )
    }

    if (showIdScannerSheet) {
        ProfileIdScannerModalSheet(
            telemetry = idTelemetry,
            onSelectDocumentType = viewModel::selectIdDocumentType,
            onCaptureDocument = viewModel::captureIdScannerSide,
            onCaptureSelfie = viewModel::markSelfieVerified,
            onToggleLowLightIssue = viewModel::toggleLowLightSimulation,
            onDismiss = { showIdScannerSheet = false }
        )
    }

    if (showMapboxSheet) {
        ProfileMapboxZoneModalSheet(
            viewModel = viewModel,
            account = account,
            mapboxResults = mapboxResults,
            isSearching = isSearchingPlaces,
            isSaving = isSaving,
            onDismiss = { showMapboxSheet = false },
            onOpenMatchChat = onOpenMatchChat,
            onApplyZone = { updatedAcc ->
                val effectiveMapOptIn = updatedAcc.mapDiscoveryEnabled && !updatedAcc.discreetMode
                viewModel.updateAccountAndProfile(
                    updatedAcc,
                    profile.copy(
                        latitude = updatedAcc.latitude,
                        longitude = updatedAcc.longitude,
                        cityName = updatedAcc.cityName,
                        neighborhoodName = updatedAcc.neighborhoodName,
                        geohash = GeohashHelper.encode(updatedAcc.latitude, updatedAcc.longitude, 5),
                        locationPrecision = updatedAcc.locationPrecision,
                        mapDiscoveryEnabled = effectiveMapOptIn
                    ),
                    bannerFeedback = "Privacy Halo & Geographic Reach saved"
                )
            }
        )
    }

    if (showDatingPrefsSheet) {
        DatingPreferencesModalSheet(
            initialPreferences = account.datingPreferences,
            isSaving = isSaving,
            onDismiss = { showDatingPrefsSheet = false },
            onSavePreferences = { updatedPrefs ->
                viewModel.updateDatingPreferences(updatedPrefs)
            }
        )
    }

    if (showMarriageEligibilitySheet) {
        var draftMinAge by remember(account) { mutableFloatStateOf(account.minAge.toFloat()) }
        var draftMaxAge by remember(account) { mutableFloatStateOf(account.maxAge.toFloat()) }
        var draftOpenAll by remember(account) { mutableStateOf(account.openToAllTraditions) }
        var draftAcceptedTraditions by remember(account) { mutableStateOf(account.acceptedTraditions) }
        var draftVerifiedOnly by remember(account) { mutableStateOf(account.verifiedMembersOnly) }
        var draftDatingPrefs by remember(account) { mutableStateOf(account.datingPreferences) }
        var draftSameRel by remember(account) { mutableStateOf(account.requireSameReligion) }
        var draftSameBranch by remember(account) { mutableStateOf(account.requireSameBranch) }
        var draftSameSchool by remember(account) { mutableStateOf(account.requireSameSchool) }
        var draftAcceptUnknown by remember(account) { mutableStateOf(account.acceptUnknownReligiousDetails) }
        var draftPartialHierarchy by remember(account) { mutableStateOf(account.allowPartialReligiousHierarchyMatch) }
        var draftPrefHijab by remember(account) { mutableStateOf(account.preferredHijabStatus) }
        var draftHijabMandatory by remember(account) { mutableStateOf(account.hijabMandatory) }
        var draftPrefNats by remember(account) { mutableStateOf(account.preferredNationalities) }
        var draftNatMandatory by remember(account) { mutableStateOf(account.nationalityMandatory) }
        var draftPrefRes by remember(account) { mutableStateOf(account.preferredResidenceLocations) }
        var draftResMandatory by remember(account) { mutableStateOf(account.residenceLocationMandatory) }
        var draftPrefOrig by remember(account) { mutableStateOf(account.preferredOriginLocations) }
        var draftOrigMandatory by remember(account) { mutableStateOf(account.originLocationMandatory) }
        var draftCompound by remember(account) { mutableStateOf(account.preferredCompoundGeoQueries) }
        var draftCompoundMandatory by remember(account) { mutableStateOf(account.compoundGeoMandatory) }
        var draftPrefMarital by remember(account) { mutableStateOf(account.preferredMaritalStatuses) }
        var draftMaritalMandatory by remember(account) { mutableStateOf(account.maritalStatusMandatory) }
        var draftAccLang by remember(account) { mutableStateOf(account.acceptedLanguages) }
        var draftLangMandatory by remember(account) { mutableStateOf(account.languageMandatory) }
        var draftIntentionMandatory by remember(account) { mutableStateOf(account.marriageIntentionMandatory) }
        var draftChildrenMandatory by remember(account) { mutableStateOf(account.childrenMandatory) }

        ModalBottomSheet(
            onDismissRequest = { showMarriageEligibilitySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = OrynCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OnboardingPartnerPrefsStepView(
                    minAge = draftMinAge,
                    maxAge = draftMaxAge,
                    onAgeRangeChange = { a, b -> draftMinAge = a; draftMaxAge = b },
                    openToAllTraditions = draftOpenAll,
                    onOpenToAllChange = { draftOpenAll = it },
                    acceptedTraditions = draftAcceptedTraditions,
                    onToggleTradition = { t ->
                        draftAcceptedTraditions = if (t in draftAcceptedTraditions) draftAcceptedTraditions - t else draftAcceptedTraditions + t
                    },
                    verifiedOnly = draftVerifiedOnly,
                    onVerifiedOnlyChange = { draftVerifiedOnly = it },
                    datingPreferences = draftDatingPrefs,
                    onDatingPreferencesChange = { draftDatingPrefs = it },
                    requireSameReligion = draftSameRel,
                    onRequireSameReligionChange = { draftSameRel = it },
                    requireSameBranch = draftSameBranch,
                    onRequireSameBranchChange = { draftSameBranch = it },
                    requireSameSchool = draftSameSchool,
                    onRequireSameSchoolChange = { draftSameSchool = it },
                    acceptUnknownReligiousDetails = draftAcceptUnknown,
                    onAcceptUnknownReligiousDetailsChange = { draftAcceptUnknown = it },
                    allowPartialReligiousHierarchyMatch = draftPartialHierarchy,
                    onAllowPartialReligiousHierarchyMatchChange = { draftPartialHierarchy = it },
                    preferredHijabStatus = draftPrefHijab,
                    hijabMandatory = draftHijabMandatory,
                    onPreferredHijabChange = { draftPrefHijab = it },
                    onHijabMandatoryChange = { draftHijabMandatory = it },
                    preferredNationalities = draftPrefNats,
                    nationalityMandatory = draftNatMandatory,
                    onPreferredNationalitiesChange = { draftPrefNats = it },
                    onNationalityMandatoryChange = { draftNatMandatory = it },
                    preferredResidenceLocations = draftPrefRes,
                    residenceLocationMandatory = draftResMandatory,
                    onPreferredResidenceLocationsChange = { draftPrefRes = it },
                    onResidenceLocationMandatoryChange = { draftResMandatory = it },
                    preferredOriginLocations = draftPrefOrig,
                    originLocationMandatory = draftOrigMandatory,
                    onPreferredOriginLocationsChange = { draftPrefOrig = it },
                    onOriginLocationMandatoryChange = { draftOrigMandatory = it },
                    preferredCompoundGeoQueries = draftCompound,
                    compoundGeoMandatory = draftCompoundMandatory,
                    onPreferredCompoundGeoQueriesChange = { draftCompound = it },
                    onCompoundGeoMandatoryChange = { draftCompoundMandatory = it },
                    preferredMaritalStatuses = draftPrefMarital,
                    maritalStatusMandatory = draftMaritalMandatory,
                    onPreferredMaritalStatusesChange = { draftPrefMarital = it },
                    onMaritalStatusMandatoryChange = { draftMaritalMandatory = it },
                    acceptedLanguages = draftAccLang,
                    languageMandatory = draftLangMandatory,
                    onAcceptedLanguagesChange = { draftAccLang = it },
                    onLanguageMandatoryChange = { draftLangMandatory = it },
                    marriageIntentionMandatory = draftIntentionMandatory,
                    onMarriageIntentionMandatoryChange = { draftIntentionMandatory = it },
                    childrenMandatory = draftChildrenMandatory,
                    onChildrenMandatoryChange = { draftChildrenMandatory = it }
                )

                OrynPrimaryButton(
                    text = "Save Partner Eligibility Criteria",
                    isLoading = isSaving,
                    onClick = {
                        val updatedAccount = account.copy(
                            minAge = draftMinAge.roundToLong(),
                            maxAge = draftMaxAge.roundToLong(),
                            openToAllTraditions = draftOpenAll,
                            acceptedTraditions = draftAcceptedTraditions,
                            verifiedMembersOnly = draftVerifiedOnly,
                            datingPreferences = draftDatingPrefs,
                            requireSameReligion = draftSameRel,
                            requireSameBranch = draftSameBranch,
                            requireSameSchool = draftSameSchool,
                            acceptUnknownReligiousDetails = draftAcceptUnknown,
                            allowPartialReligiousHierarchyMatch = draftPartialHierarchy,
                            preferredHijabStatus = draftPrefHijab,
                            hijabMandatory = draftHijabMandatory,
                            preferredNationalities = draftPrefNats,
                            nationalityMandatory = draftNatMandatory,
                            preferredResidenceLocations = draftPrefRes.filter { it.hasAny() },
                            residenceLocationMandatory = draftResMandatory,
                            preferredOriginLocations = draftPrefOrig.filter { it.hasAny() },
                            originLocationMandatory = draftOrigMandatory,
                            preferredCompoundGeoQueries = draftCompound,
                            compoundGeoMandatory = draftCompoundMandatory,
                            preferredMaritalStatuses = draftPrefMarital,
                            maritalStatusMandatory = draftMaritalMandatory,
                            acceptedLanguages = draftAccLang,
                            languageMandatory = draftLangMandatory,
                            marriageIntentionMandatory = draftIntentionMandatory,
                            childrenMandatory = draftChildrenMandatory
                        )
                        viewModel.updateAccountAndProfile(updatedAccount, profile, bannerFeedback = "Marriage & geo eligibility criteria saved")
                        showMarriageEligibilitySheet = false
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_marriage_eligibility_button")
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showPhoneVerifyDialog) {
        val normalizedPreview = remember(otpState.phoneNumber) { PhoneNumberFormatter.normalizeToE164(otpState.phoneNumber) }
        AlertDialog(
            onDismissRequest = { showPhoneVerifyDialog = false },
            containerColor = OrynCream,
            title = { Text("Verify Phone Number", style = MaterialTheme.typography.headlineSmall, color = OrynEspresso) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OrynInputField(
                        label = "Phone Number",
                        value = otpState.phoneNumber,
                        onValueChange = viewModel::updatePhoneDraft,
                        placeholder = "+1 650-555-3434 or 555-0199",
                        keyboardType = KeyboardType.Phone
                    )
                    OrynOutlinedButton(
                        text = if (otpState.isSending) "Sending..." else "Send OTP Code",
                        enabled = !otpState.isSending && activity != null,
                        onClick = { if (activity != null) viewModel.sendPhoneOtp(activity) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (otpState.codeSent) {
                        otpState.sandboxOtpHint?.let { Text("Test OTP: $it", style = MaterialTheme.typography.labelMedium, color = OrynTerracotta) }
                        OrynInputField(label = "6-Digit OTP", value = otpState.otpCode, onValueChange = viewModel::updateOtpCode, placeholder = "123456", keyboardType = KeyboardType.Number)
                    } else if (normalizedPreview != null) {
                        TextButton(onClick = { viewModel.saveUnverifiedContactPhone { showPhoneVerifyDialog = false } }) {
                            Text("Save without OTP", color = OrynTerracotta)
                        }
                    }
                    if (!otpState.errorMessage.isNullOrBlank()) {
                        Text(otpState.errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = OrynCrimson)
                    }
                }
            },
            confirmButton = {
                if (otpState.codeSent) {
                    OrynPrimaryButton(text = "Verify", isLoading = otpState.isVerifying, onClick = { viewModel.verifyOtpCode() })
                }
            },
            dismissButton = { TextButton(onClick = { showPhoneVerifyDialog = false }) { Text("Close", color = OrynUmber) } }
        )
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OrynLinen,
        border = BorderStroke(1.dp, OrynOutline)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = OrynInk)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
            )
        }
    }
}
