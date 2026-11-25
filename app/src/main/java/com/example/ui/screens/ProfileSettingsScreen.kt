package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UiState
import com.example.domain.model.UserAccount
import com.example.ui.components.MapboxRadiusPickerCard
import com.example.ui.components.OrynAvatarCircle
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.components.OrynVerifiedBadge
import com.example.ui.theme.OrynAmber
import com.example.ui.theme.OrynAmberSoft
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.OrynViewModel
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    viewModel: OrynViewModel,
    account: UserAccount,
    profile: DiscoveryProfile,
    isLocalSession: Boolean = false,
    onSignOutLocal: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mapboxResults by viewModel.mapboxResults.collectAsStateWithLifecycle()
    val isSearchingPlaces by viewModel.isSearchingPlaces.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val otpState by viewModel.phoneOtpState.collectAsStateWithLifecycle()

    var showPreviewSheet by remember { mutableStateOf(false) }
    var showMapboxSheet by remember { mutableStateOf(false) }
    var showPhoneVerifyDialog by remember { mutableStateOf(false) }

    var minAge by remember(account.minAge) { mutableStateOf(account.minAge.toFloat()) }
    var maxAge by remember(account.maxAge) { mutableStateOf(account.maxAge.toFloat()) }
    var discreetMode by remember(account.discreetMode) { mutableStateOf(account.discreetMode) }

    var draftLat by remember(account.latitude) { mutableStateOf(account.latitude) }
    var draftLon by remember(account.longitude) { mutableStateOf(account.longitude) }
    var draftCity by remember(account.cityName) { mutableStateOf(account.cityName) }
    var draftHood by remember(account.neighborhoodName) { mutableStateOf(account.neighborhoodName) }
    var draftRadius by remember(account.maxDistanceKm) { mutableStateOf(account.maxDistanceKm) }
    var draftPrecision by remember(account.locationPrecision) { mutableStateOf(account.locationPrecision) }
    var draftReach by remember(account.reachMode) { mutableStateOf(account.reachMode) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.resolveDeviceGpsLocation(context) { place ->
                draftLat = place.latitude
                draftLon = place.longitude
                draftCity = place.cityName
                draftHood = place.neighborhoodName
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "My Profile & Settings",
            style = MaterialTheme.typography.headlineLarge,
            color = OrynEspresso
        )

        // Profile Summary & Completion Card
        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrynAvatarCircle(
                        name = profile.displayName,
                        photoUrl = profile.photoUrl,
                        sizeDp = 64
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${profile.displayName}, ${profile.age}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = OrynEspresso
                        )
                        Text(
                            text = "${account.cityName} • ${profile.faith}",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (account.phoneVerified) {
                            OrynVerifiedBadge("Phone & Google Verified")
                        } else if (isLocalSession) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = OrynAmberSoft
                            ) {
                                Text(
                                    text = "Email Session • Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynAmber,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = OrynAmberSoft
                            ) {
                                Text(
                                    text = "Phone OTP Pending",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynAmber,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                val completion = profile.completionPercent()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Profile Depth",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrynEspresso
                    )
                    Text(
                        text = "$completion%",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrynTerracotta
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { completion / 100f },
                    color = OrynEspresso,
                    trackColor = OrynSand,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OrynOutlinedButton(
                        text = "Preview Card",
                        leadingIcon = Icons.Filled.Visibility,
                        onClick = { showPreviewSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preview_profile_button")
                    )
                    if (!account.phoneVerified && !isLocalSession) {
                        OrynPrimaryButton(
                            text = "Verify Phone",
                            leadingIcon = Icons.Filled.Phone,
                            onClick = { showPhoneVerifyDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_phone_verify_button")
                        )
                    }
                }
            }
        }

        // Mapbox Location & Discovery Zone Card
        OrynEditorialCard(
            containerColor = OrynLinen,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "LOCATION & MAPBOX ZONE",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynTerracotta
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${account.cityName} • ${account.maxDistanceKm} km (${account.reachMode.replaceFirstChar { it.uppercase() }})",
                    style = MaterialTheme.typography.titleMedium,
                    color = OrynEspresso
                )
                Text(
                    text = "Precision: ${account.locationPrecision.replaceFirstChar { it.uppercase() }} only",
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynUmber
                )
                Spacer(modifier = Modifier.height(12.dp))
                OrynOutlinedButton(
                    text = "Edit Mapbox Zone & Radius",
                    leadingIcon = Icons.Filled.EditLocationAlt,
                    onClick = { showMapboxSheet = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_mapbox_zone_button")
                )
            }
        }

        // Discovery & Privacy Settings Card
        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "DISCOVERY & PRIVACY",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynTerracotta
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Preferred Age Range",
                        style = MaterialTheme.typography.titleSmall,
                        color = OrynEspresso
                    )
                    Text(
                        text = "${minAge.roundToLong()} – ${maxAge.roundToLong()} yrs",
                        style = MaterialTheme.typography.titleSmall,
                        color = OrynTerracotta
                    )
                }
                RangeSlider(
                    value = minAge..maxAge,
                    onValueChange = { range ->
                        minAge = range.start
                        maxAge = range.endInclusive
                    },
                    valueRange = 18f..70f,
                    colors = SliderDefaults.colors(
                        thumbColor = OrynEspresso,
                        activeTrackColor = OrynTerracotta,
                        inactiveTrackColor = OrynSand
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OrynLinen,
                    border = BorderStroke(1.dp, OrynOutline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = OrynTerracotta,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Discreet Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OrynEspresso
                                )
                                Text(
                                    text = "Pause visibility in Discover while keeping active chats.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynUmber
                                )
                            }
                        }
                        Switch(
                            checked = discreetMode,
                            onCheckedChange = { discreetMode = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OrynCream,
                                checkedTrackColor = OrynEspresso
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                OrynPrimaryButton(
                    text = "Save Preferences",
                    isLoading = isSaving,
                    onClick = {
                        viewModel.updatePreferencesAndZone(
                            latitude = draftLat,
                            longitude = draftLon,
                            cityName = draftCity,
                            neighborhoodName = draftHood,
                            maxDistanceKm = draftRadius,
                            locationPrecision = draftPrecision,
                            reachMode = draftReach,
                            minAge = minAge.roundToLong(),
                            maxAge = maxAge.roundToLong(),
                            discreetMode = discreetMode
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_preferences_button")
                )
            }
        }

        // Security & Sign-Out Card
        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = OrynTerracotta,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isLocalSession) {
                            "Signed in with email: ${account.email.ifBlank { "Email Session" }}"
                        } else {
                            "Signed in as ${account.email.ifBlank { account.phoneNumber.ifBlank { "Verified Account" } }}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OrynOutlinedButton(
                    text = "Sign Out of Oryn",
                    leadingIcon = Icons.AutoMirrored.Filled.Logout,
                    onClick = {
                        if (isLocalSession) {
                            onSignOutLocal()
                        } else {
                            signOutFromOryn(credentialManager, scope)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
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
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Profile Preview",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OrynEspresso
                )
                Spacer(modifier = Modifier.height(12.dp))
                DiscoveryProfileCard(profile = profile, distanceKm = 1)
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showMapboxSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMapboxSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = OrynCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                MapboxRadiusPickerCard(
                    latitude = draftLat,
                    longitude = draftLon,
                    cityName = draftCity,
                    neighborhoodName = draftHood,
                    radiusKm = draftRadius,
                    locationPrecision = draftPrecision,
                    reachMode = draftReach,
                    hasLiveMapboxToken = viewModel.mapboxRepository.hasLiveToken(),
                    staticMapUrl = viewModel.mapboxRepository.buildStaticMapUrl(draftLat, draftLon, draftRadius),
                    searchResults = mapboxResults,
                    isSearching = isSearchingPlaces,
                    onSearchQuery = viewModel::searchMapboxPlaces,
                    onSelectPlace = { place ->
                        draftLat = place.latitude
                        draftLon = place.longitude
                        draftCity = place.cityName
                        draftHood = place.neighborhoodName
                    },
                    onRequestGps = {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onRadiusChanged = { draftRadius = it },
                    onCoordinatesPan = { lat, lon ->
                        draftLat = lat
                        draftLon = lon
                    },
                    onPrecisionChanged = { draftPrecision = it },
                    onReachModeChanged = { draftReach = it }
                )
                Spacer(modifier = Modifier.height(14.dp))
                OrynPrimaryButton(
                    text = "Apply Zone & Radius",
                    isLoading = isSaving,
                    onClick = {
                        viewModel.updatePreferencesAndZone(
                            latitude = draftLat,
                            longitude = draftLon,
                            cityName = draftCity,
                            neighborhoodName = draftHood,
                            maxDistanceKm = draftRadius,
                            locationPrecision = draftPrecision,
                            reachMode = draftReach,
                            minAge = minAge.roundToLong(),
                            maxAge = maxAge.roundToLong(),
                            discreetMode = discreetMode
                        )
                        showMapboxSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showPhoneVerifyDialog) {
        val normalizedPreview = remember(otpState.phoneNumber) {
            PhoneNumberFormatter.normalizeToE164(otpState.phoneNumber)
        }
        AlertDialog(
            onDismissRequest = { showPhoneVerifyDialog = false },
            containerColor = OrynCream,
            title = {
                Text("Verify Phone Number", style = MaterialTheme.typography.headlineSmall, color = OrynEspresso)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OrynInputField(
                        label = "Phone Number (Real or Test)",
                        value = otpState.phoneNumber,
                        onValueChange = viewModel::updatePhoneDraft,
                        placeholder = "+1 650-555-3434 or 555-0199",
                        keyboardType = KeyboardType.Phone
                    )
                    if (normalizedPreview != null && normalizedPreview != otpState.phoneNumber.trim()) {
                        Text(
                            text = "E.164 format: $normalizedPreview",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynTerracotta
                        )
                    }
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
                            onClick = { viewModel.setFakeNumberTestingMode(!otpState.allowFakeNumberTesting) }
                        )
                    }
                    OrynOutlinedButton(
                        text = if (otpState.isSending) "Sending..." else "Send OTP Code",
                        enabled = !otpState.isSending && activity != null,
                        onClick = { if (activity != null) viewModel.sendPhoneOtp(activity) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (otpState.codeSent) {
                        val sandboxHint = otpState.sandboxOtpHint
                        if (!sandboxHint.isNullOrBlank()) {
                            Text(
                                text = "Test OTP (Sandbox): $sandboxHint",
                                style = MaterialTheme.typography.labelMedium,
                                color = OrynTerracotta
                            )
                        }
                        OrynInputField(
                            label = "6-Digit OTP",
                            value = otpState.otpCode,
                            onValueChange = viewModel::updateOtpCode,
                            placeholder = sandboxHint ?: "123456",
                            keyboardType = KeyboardType.Number
                        )
                    } else if (normalizedPreview != null) {
                        TextButton(
                            onClick = {
                                viewModel.saveUnverifiedContactPhone { showPhoneVerifyDialog = false }
                            },
                            enabled = !otpState.isSavingContact,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Save without OTP (keep unverified)", color = OrynTerracotta)
                        }
                    }
                    if (!otpState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = otpState.errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynCrimson
                        )
                    }
                }
            },
            confirmButton = {
                if (otpState.codeSent) {
                    OrynPrimaryButton(
                        text = "Verify",
                        isLoading = otpState.isVerifying,
                        onClick = {
                            viewModel.verifyOtpCode()
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhoneVerifyDialog = false }) {
                    Text("Close", color = OrynUmber)
                }
            }
        )
    }
}
