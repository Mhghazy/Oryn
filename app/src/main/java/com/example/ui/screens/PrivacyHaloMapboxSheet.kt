package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MapClusterNode
import com.example.domain.model.MapboxPlace
import com.example.domain.model.UiState
import com.example.domain.model.UserAccount
import com.example.ui.components.OrynCountryPickerSheet
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynSurfacePure
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.OrynViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrivacyHaloMapboxSheet(
    viewModel: OrynViewModel,
    account: UserAccount,
    mapboxResults: List<MapboxPlace>,
    isSearching: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onApplyZone: (UserAccount) -> Unit,
    onOpenMatchChat: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val mapVisibleProfiles by viewModel.mapVisibleProfiles.collectAsStateWithLifecycle()
    val discoverState by viewModel.discoverBundleState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()

    var draftLat by remember(account.latitude) { mutableStateOf(account.latitude) }
    var draftLon by remember(account.longitude) { mutableStateOf(account.longitude) }
    var draftCity by remember(account.cityName) { mutableStateOf(account.cityName) }
    var draftHood by remember(account.neighborhoodName) { mutableStateOf(account.neighborhoodName) }
    var draftRadiusKm by remember(account.maxDistanceKm) {
        mutableLongStateOf(account.maxDistanceKm.coerceIn(5L, 500L))
    }
    var draftPrecision by remember(account.locationPrecision) { mutableStateOf(account.locationPrecision) }
    var draftReach by remember(account.reachMode) { mutableStateOf(account.reachMode) }
    var draftPriority by remember(account.priorityOrder) { mutableStateOf(account.priorityOrder) }
    var draftCountries by remember(account.targetCountries) { mutableStateOf(account.targetCountries) }
    var draftSubregions by remember(account.targetSubregions) { mutableStateOf(account.targetSubregions) }

    var searchText by remember { mutableStateOf("") }
    var showCountryPicker by remember { mutableStateOf(false) }
    var inspectedProfile by remember { mutableStateOf<DiscoveryProfile?>(null) }
    var selectedCluster by remember { mutableStateOf<MapClusterNode?>(null) }
    var connectDialogTarget by remember { mutableStateOf<DiscoveryProfile?>(null) }
    var connectNoteDraft by remember { mutableStateOf("") }

    val displayMiles = remember(draftRadiusKm) {
        if (draftRadiusKm <= 5L) 2 else (draftRadiusKm / 1.60934).roundToInt().coerceIn(2, 120)
    }

    val presetCities = remember {
        listOf(
            MapboxPlace("Marylebone, London, United Kingdom", "London", "Clerkenwell", 51.5229, -0.1048),
            MapboxPlace("SoHo, New York, United States", "New York", "SoHo", 40.7233, -74.0030),
            MapboxPlace("DIFC, Dubai, United Arab Emirates", "Dubai", "DIFC", 25.2116, 55.2816),
            MapboxPlace("Yorkville, Toronto, Canada", "Toronto", "Yorkville", 43.6709, -79.3933)
        )
    }
    val subRegions = remember {
        listOf("London & South East", "Oxford & Cambridge", "New York Metro", "Ontario", "Dubai")
    }
    val milestones = remember {
        listOf(5L to "2m", 24L to "15m", 48L to "30m", 80L to "50m", 160L to "100m+")
    }
    val activeMilestoneKm = remember(draftRadiusKm, milestones) {
        val candidate = milestones.minByOrNull { abs(it.first - draftRadiusKm) }
        if (candidate != null && abs(candidate.first - draftRadiusKm) <= 6L) candidate.first else -1L
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        viewModel.refreshLocationPermissionState(context)
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.resolveDeviceGpsLocation(context) { place ->
                draftLat = place.latitude
                draftLon = place.longitude
                draftCity = place.cityName
                draftHood = place.neighborhoodName
                viewModel.refreshViewportProfiles(place.latitude, place.longitude, draftRadiusKm.toInt())
            }
        }
    }

    val draftAccount = remember(
        account, draftLat, draftLon, draftCity, draftHood, draftRadiusKm, displayMiles,
        draftPrecision, draftReach, draftPriority, draftCountries, draftSubregions
    ) {
        account.copy(
            latitude = draftLat,
            longitude = draftLon,
            cityName = draftCity,
            neighborhoodName = draftHood,
            maxDistanceKm = draftRadiusKm,
            distanceMiles = displayMiles.coerceIn(3, 315),
            locationPrecision = draftPrecision,
            reachMode = draftReach,
            priorityOrder = draftPriority,
            targetCountries = draftCountries,
            targetSubregions = draftSubregions
        )
    }

    val effectiveMyProfile = remember(myProfileState, draftAccount) {
        ((myProfileState as? UiState.Success)?.data ?: DiscoveryProfile(userId = draftAccount.userId))
            .copy(latitude = draftLat, longitude = draftLon, cityName = draftCity, neighborhoodName = draftHood)
    }

    val discoverBundle = (discoverState as? UiState.Success)?.data
    val connectedMap = discoverBundle?.connectedMatchIdByPartner.orEmpty()
    val incomingMap = discoverBundle?.incomingLikesByUid.orEmpty()

    val triggerPartnerConnect: (DiscoveryProfile) -> Unit = { target ->
        val existingMatch = connectedMap[target.userId]
        val incoming = incomingMap[target.userId]
        when {
            existingMatch != null -> {
                viewModel.openMatchChat(existingMatch)
                onDismiss()
                onOpenMatchChat(existingMatch)
            }
            incoming != null -> {
                viewModel.connectWithIntention(
                    myProfile = effectiveMyProfile,
                    targetProfile = target,
                    note = "",
                    incomingLike = incoming
                )
            }
            else -> {
                connectNoteDraft = ""
                connectDialogTarget = target
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        BackHandler { onDismiss() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .testTag("privacy_halo_mapbox_sheet")
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = OrynAlabaster,
                    border = BorderStroke(1.dp, OrynOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Header matching screenshot
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PRIVACY HALO & GEOGRAPHIC REACH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynTerracotta
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = when (draftPrecision) {
                                        "city" -> draftCity.ifBlank { "Select Location" }
                                        "regional" -> "${draftHood.ifBlank { draftCity }} + Commute, $draftCity"
                                        else -> if (draftHood.isNotBlank()) "$draftHood, $draftCity" else draftCity
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = OrynInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    locationPermissionLauncher.launch(
                                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .background(OrynLinen, CircleShape)
                                    .testTag("halo_reach_gps_button")
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = "Center GPS privacy halo", tint = OrynEspresso)
                            }
                        }

                        // Neighborhood / City Search Field
                        OutlinedTextField(
                            value = searchText,
                            onValueChange = {
                                searchText = it
                                viewModel.searchMapboxPlaces(it)
                            },
                            placeholder = { Text("Search neighborhood or city...", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search locations", tint = OrynUmber) },
                            trailingIcon = {
                                if (searchText.isNotEmpty()) {
                                    IconButton(onClick = { searchText = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = OrynUmber, modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = OrynEspresso,
                                unfocusedBorderColor = OrynOutline,
                                focusedContainerColor = OrynSurfacePure,
                                unfocusedContainerColor = OrynSurfacePure
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("halo_mapbox_city_search")
                        )

                        if (isSearching) {
                            Text("Searching Mapbox places...", style = MaterialTheme.typography.bodySmall, color = OrynMutedTaupe)
                        }

                        if (searchText.isNotBlank() && mapboxResults.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = OrynSurfacePure,
                                border = BorderStroke(1.dp, OrynOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    mapboxResults.take(4).forEachIndexed { index, place ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    searchText = ""
                                                    draftLat = place.latitude
                                                    draftLon = place.longitude
                                                    draftCity = place.cityName
                                                    draftHood = place.neighborhoodName
                                                    viewModel.refreshViewportProfiles(place.latitude, place.longitude, draftRadiusKm.toInt())
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = place.placeName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = OrynInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (index < minOf(3, mapboxResults.lastIndex)) {
                                            HorizontalDivider(color = OrynOutline.copy(alpha = 0.5f))
                                        }
                                    }
                                }
                            }
                        }

                        // Embedded Mapbox Privacy Halo + Partner Matching Map
                        PrivacyHaloPartnerMapBox(
                            centerLat = draftLat,
                            centerLon = draftLon,
                            radiusKm = draftRadiusKm,
                            distanceMiles = displayMiles,
                            profiles = mapVisibleProfiles,
                            mapboxRepository = viewModel.mapboxRepository,
                            onCameraSettled = { lat, lon ->
                                viewModel.refreshViewportProfiles(lat, lon, draftRadiusKm.toInt())
                            },
                            onSelectPartner = { partner -> inspectedProfile = partner },
                            onSelectCluster = { cluster -> selectedCluster = cluster }
                        )

                        // Quick City Preset Pills (London | New York | Dubai | Toronto)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presetCities.forEach { place ->
                                val isCurrent = place.cityName.equals(draftCity, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCurrent) OrynTerracottaSoft else OrynSurfacePure,
                                    border = BorderStroke(1.dp, if (isCurrent) OrynTerracotta else OrynOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            draftLat = place.latitude
                                            draftLon = place.longitude
                                            draftCity = place.cityName
                                            draftHood = place.neighborhoodName
                                            viewModel.refreshViewportProfiles(place.latitude, place.longitude, draftRadiusKm.toInt())
                                        }
                                ) {
                                    Text(
                                        text = place.cityName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isCurrent) OrynTerracotta else OrynInk,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }

                        // Distance Milestones Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Distance Milestones", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                            Text(
                                text = if (displayMiles >= 100) "100+ mi ($draftRadiusKm km)" else "$displayMiles mi ($draftRadiusKm km)",
                                style = MaterialTheme.typography.titleSmall,
                                color = OrynTerracotta,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // 5 Milestone Pill Chips (2m | 15m | 30m | 50m | 100m+)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            milestones.forEach { (km, label) ->
                                val isSelected = km == activeMilestoneKm
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) OrynEspresso else OrynSurfacePure,
                                    border = BorderStroke(1.dp, if (isSelected) OrynEspresso else OrynOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            draftRadiusKm = km
                                            viewModel.refreshViewportProfiles(draftLat, draftLon, km.toInt())
                                        }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                        color = if (isSelected) OrynCream else OrynInk,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        // Thick Rounded Bar Slider + Vertical Bar Thumb matching screenshot
                        ThickHaloDistanceSlider(
                            radiusKm = draftRadiusKm,
                            onRadiusKmChanged = { nextKm ->
                                draftRadiusKm = nextKm
                                viewModel.refreshViewportProfiles(draftLat, draftLon, nextKm.toInt())
                            }
                        )

                        // Geographic Reach & Sub-Regions
                        Text("Geographic Reach & Sub-Regions", style = MaterialTheme.typography.titleSmall, color = OrynInk)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("local" to "Local", "regional" to "Regional", "worldwide" to "Worldwide").forEach { (key, label) ->
                                HaloPillButton(
                                    label = label,
                                    selected = draftReach == key,
                                    onClick = { draftReach = key },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            subRegions.forEach { sub ->
                                HaloPillButton(
                                    label = sub,
                                    selected = sub in draftSubregions,
                                    onClick = {
                                        draftSubregions = if (sub in draftSubregions) {
                                            draftSubregions - sub
                                        } else {
                                            draftSubregions + sub
                                        }
                                    }
                                )
                            }
                        }

                        // Full-Width Worldwide Countries Button
                        val countriesLabel = if ("ALL" in draftCountries) {
                            "Worldwide Countries (All Countries)"
                        } else {
                            "Worldwide Countries (${draftCountries.size} selected)"
                        }
                        OutlinedButton(
                            onClick = { showCountryPicker = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, OrynUmber.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("halo_worldwide_countries_button")
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = OrynEspresso, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(countriesLabel, style = MaterialTheme.typography.labelLarge, color = OrynInk)
                        }

                        // Local First Priority | Global First Priority
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HaloPillButton(
                                label = "Local First Priority",
                                selected = draftPriority == "local_first",
                                onClick = { draftPriority = "local_first" },
                                modifier = Modifier.weight(1f)
                            )
                            HaloPillButton(
                                label = "Global First Priority",
                                selected = draftPriority == "global_first",
                                onClick = { draftPriority = "global_first" },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Neighborhood-Level Masking Toggle Card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = OrynSurfacePure,
                            border = BorderStroke(1.dp, OrynOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = OrynUmber, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Neighborhood-Level Masking", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                                        Text(
                                            text = "Displays masked ~2.4km geohash halo; raw GPS stays private.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OrynUmber
                                        )
                                    }
                                }
                                Switch(
                                    checked = draftPrecision == "neighborhood",
                                    onCheckedChange = { checked ->
                                        draftPrecision = if (checked) "neighborhood" else "city"
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = OrynCream,
                                        checkedTrackColor = OrynEspresso,
                                        uncheckedThumbColor = OrynUmber,
                                        uncheckedTrackColor = OrynSand
                                    ),
                                    modifier = Modifier.testTag("halo_neighborhood_masking_switch")
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Bottom Primary Action Button matching screenshot ("Apply Zone & Radius")
            Surface(color = OrynCream, modifier = Modifier.fillMaxWidth()) {
                OrynPrimaryButton(
                    text = "Apply Zone & Radius",
                    isLoading = isSaving,
                    onClick = {
                        onApplyZone(draftAccount)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("apply_privacy_halo_button")
                )
            }
        }
    }

    if (showCountryPicker) {
        val openToAll = "ALL" in draftCountries
        OrynCountryPickerSheet(
            title = "Worldwide Reach Countries",
            selectedIsoCodes = draftCountries.filter { it != "ALL" }.toSet(),
            multiSelect = true,
            openToAllCountries = openToAll,
            onToggleOpenToAll = {
                draftCountries = if (openToAll) listOf("GBR", "CAN", "USA") else listOf("ALL")
            },
            onSelectAllVisible = { visible ->
                draftCountries = (draftCountries.filter { it != "ALL" } + visible.map { it.iso3 }).distinct().take(25)
            },
            onClearAll = { draftCountries = emptyList() },
            onDismiss = { showCountryPicker = false },
            onSelectCountry = { country ->
                val base = draftCountries.filter { it != "ALL" }
                draftCountries = if (country.iso3 in base) base - country.iso3 else (base + country.iso3).take(25)
            }
        )
    }

    PrivacyHaloPartnerMatchOverlays(
        draftAccount = draftAccount,
        effectiveMyProfile = effectiveMyProfile,
        connectedMap = connectedMap,
        incomingMap = incomingMap,
        inspectedProfile = inspectedProfile,
        selectedCluster = selectedCluster,
        connectDialogTarget = connectDialogTarget,
        connectNoteDraft = connectNoteDraft,
        onDismissPreview = { inspectedProfile = null },
        onDismissCluster = { selectedCluster = null },
        onPickFromCluster = { partner ->
            selectedCluster = null
            inspectedProfile = partner
        },
        onConnectNoteChange = { connectNoteDraft = it },
        onDismissConnectDialog = { connectDialogTarget = null },
        onConfirmConnect = { target, note ->
            viewModel.connectWithIntention(
                myProfile = effectiveMyProfile,
                targetProfile = target,
                note = note,
                interactionType = "card_like",
                promptQuestion = target.promptQuestion,
                incomingLike = incomingMap[target.userId]
            )
            connectDialogTarget = null
        },
        onTriggerPartnerConnect = triggerPartnerConnect,
        onOpenChat = { matchId ->
            viewModel.openMatchChat(matchId)
            onDismiss()
            onOpenMatchChat(matchId)
        }
    )
}
