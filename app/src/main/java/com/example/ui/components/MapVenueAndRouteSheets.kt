package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.location.LocationPrivacyEngine
import com.example.domain.model.DateVenue
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MapDiscoveryFilters
import com.example.domain.model.MapMarkerSelection
import com.example.domain.model.MatchThread
import com.example.domain.model.RoutePreviewResult
import com.example.domain.model.TravelMode
import com.example.domain.model.UserAccount
import com.example.domain.model.VenueCategory
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.oryn.app.core.util.Haversine
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapSelectionBottomSheet(
    selection: MapMarkerSelection,
    account: UserAccount,
    myProfile: DiscoveryProfile,
    venues: List<DateVenue>,
    activeRoute: RoutePreviewResult?,
    selectedTravelMode: TravelMode,
    connectedMatchIdByPartner: Map<String, String>,
    onDismiss: () -> Unit,
    onOpenProfile: (DiscoveryProfile) -> Unit,
    onConnectProfile: (DiscoveryProfile) -> Unit,
    onOpenChat: (String) -> Unit,
    onReportAndBlock: (String, String) -> Unit,
    onToggleFavoriteVenue: (DateVenue) -> Unit,
    onPreviewRoute: (DateVenue, TravelMode) -> Unit,
    onPlanDateWithMatch: (DateVenue, DiscoveryProfile?) -> Unit,
    onSelectVenueFromCluster: (DateVenue) -> Unit,
    onSelectProfileFromCluster: (DiscoveryProfile) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        MapSelectionDetailCard(
            selection = selection,
            account = account,
            myProfile = myProfile,
            venues = venues,
            activeRoute = activeRoute,
            selectedTravelMode = selectedTravelMode,
            connectedMatchIdByPartner = connectedMatchIdByPartner,
            onDismiss = onDismiss,
            onOpenProfile = onOpenProfile,
            onConnectProfile = onConnectProfile,
            onOpenChat = onOpenChat,
            onReportAndBlock = onReportAndBlock,
            onToggleFavoriteVenue = onToggleFavoriteVenue,
            onPreviewRoute = onPreviewRoute,
            onPlanDateWithMatch = onPlanDateWithMatch,
            onSelectVenueFromCluster = onSelectVenueFromCluster,
            onSelectProfileFromCluster = onSelectProfileFromCluster
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapSelectionDetailCard(
    selection: MapMarkerSelection,
    account: UserAccount,
    myProfile: DiscoveryProfile,
    venues: List<DateVenue>,
    activeRoute: RoutePreviewResult?,
    selectedTravelMode: TravelMode,
    connectedMatchIdByPartner: Map<String, String>,
    onDismiss: () -> Unit,
    onOpenProfile: (DiscoveryProfile) -> Unit,
    onConnectProfile: (DiscoveryProfile) -> Unit,
    onOpenChat: (String) -> Unit,
    onReportAndBlock: (String, String) -> Unit,
    onToggleFavoriteVenue: (DateVenue) -> Unit,
    onPreviewRoute: (DateVenue, TravelMode) -> Unit,
    onPlanDateWithMatch: (DateVenue, DiscoveryProfile?) -> Unit,
    onSelectVenueFromCluster: (DateVenue) -> Unit,
    onSelectProfileFromCluster: (DiscoveryProfile) -> Unit
) {
    val context = LocalContext.current
    var showReportDialog by remember { mutableStateOf<DiscoveryProfile?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (selection) {
            is MapMarkerSelection.ProfileSelection -> {
                val profile = selection.profile
                val eval = remember(profile.userId, account, myProfile) {
                    OrynCompatibilityEngine.evaluate(account, myProfile, profile)
                }
                val fuzzyDist = LocationPrivacyEngine.displayDistanceFor(account.latitude, account.longitude, profile)
                val maskedArea = LocationPrivacyEngine.displayNeighborhoodFor(profile)
                val connectedMatchId = connectedMatchIdByPartner[profile.userId]
                val midpoint = Haversine.publicMidpoint(account.latitude, account.longitude, profile.latitude, profile.longitude)
                val suggestedMidVenue = remember(profile.userId, venues) {
                    venues.minByOrNull { v ->
                        Haversine.distanceKm(midpoint.first, midpoint.second, v.latitude, v.longitude)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OrynAvatarCircle(name = profile.displayName, photoUrl = profile.photoUrl, sizeDp = 56)
                        Column {
                            Text("${profile.displayName}, ${profile.age}", style = MaterialTheme.typography.headlineSmall, color = OrynEspresso)
                            Text(
                                text = "$maskedArea • $fuzzyDist",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynTerracotta
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = OrynUmber)
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OrynTagPill("${eval.scorePercent}% Alignment", containerColor = OrynSageSoft, contentColor = OrynSage)
                    OrynTagPill(profile.faithHierarchyLabel(), containerColor = OrynLinen, contentColor = OrynEspresso)
                    eval.reasons.take(2).forEach { reason ->
                        OrynTagPill(reason, containerColor = OrynTerracottaSoft, contentColor = OrynEspresso)
                    }
                }

                if (profile.bio.isNotBlank()) {
                    Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = OrynInk)
                }

                if (suggestedMidVenue != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = OrynLinen,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("MIDPOINT PUBLIC DATE SPOT", style = MaterialTheme.typography.labelSmall, color = OrynSage)
                                Text(suggestedMidVenue.name, style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                                Text(suggestedMidVenue.address, style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                            }
                            TextButton(onClick = { onPlanDateWithMatch(suggestedMidVenue, profile) }) {
                                Text("Suggest", color = OrynEspresso)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OrynOutlinedButton(
                        text = "Full Profile",
                        onClick = {
                            onDismiss()
                            onOpenProfile(profile)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (connectedMatchId != null) {
                        OrynPrimaryButton(
                            text = "Open Chat",
                            leadingIcon = Icons.Outlined.ChatBubbleOutline,
                            containerColor = OrynSage,
                            onClick = {
                                onDismiss()
                                onOpenChat(connectedMatchId)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        OrynPrimaryButton(
                            text = "Connect",
                            leadingIcon = Icons.Filled.Favorite,
                            onClick = {
                                onDismiss()
                                onConnectProfile(profile)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                TextButton(
                    onClick = { showReportDialog = profile },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Filled.Flag, contentDescription = null, tint = OrynCrimson, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Report or Block Profile", color = OrynCrimson)
                }
            }

            is MapMarkerSelection.VenueSelection -> {
                val venue = selection.venue
                val isSaved = account.favoriteVenues.any { it.venueId == venue.id }
                val distKm = Haversine.distanceKm(account.latitude, account.longitude, venue.latitude, venue.longitude)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(venue.category.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                        Text(venue.name, style = MaterialTheme.typography.headlineSmall, color = OrynEspresso)
                        Text("${venue.address} • ${String.format(java.util.Locale.US, "%.1f km", distKm)} away", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                    }
                    Row {
                        IconButton(
                            onClick = { onToggleFavoriteVenue(venue) },
                            modifier = Modifier.testTag("venue_favorite_toggle")
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove from favorite places" else "Save favorite place",
                                tint = OrynEspresso
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close venue details", tint = OrynUmber)
                        }
                    }
                }

                if (venue.description.isNotBlank()) {
                    Text(venue.description, style = MaterialTheme.typography.bodyMedium, color = OrynInk)
                }

                // Travel Mode + Route Preview Controls
                Text("ROUTE PREVIEW (FROM YOUR ZONE HALO)", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TravelMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedTravelMode == mode,
                            onClick = { onPreviewRoute(venue, mode) },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (mode) {
                                        TravelMode.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
                                        TravelMode.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike
                                        TravelMode.DRIVING -> Icons.Filled.DirectionsCar
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OrynEspresso,
                                selectedLabelColor = OrynCream,
                                selectedLeadingIconColor = OrynCream
                            ),
                            modifier = Modifier.testTag("route_mode_${mode.profileSlug}")
                        )
                    }
                }

                if (activeRoute != null && activeRoute.destinationName == venue.name) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = OrynLinen,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${activeRoute.etaMinutes} min ${activeRoute.travelMode.label.lowercase()} • ${activeRoute.distanceLabel}" +
                                    if (activeRoute.isEstimatedFallback) " (Estimated offline)" else " (Mapbox Directions)",
                                style = MaterialTheme.typography.titleSmall,
                                color = OrynEspresso
                            )
                            if (activeRoute.alternatives.isNotEmpty()) {
                                Text(
                                    text = "Alternatives: ${activeRoute.alternatives.joinToString(" • ") { it.summary }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynUmber
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OrynOutlinedButton(
                        text = "Preview Route",
                        leadingIcon = Icons.Filled.Directions,
                        onClick = { onPreviewRoute(venue, selectedTravelMode) },
                        modifier = Modifier.weight(1f).testTag("venue_preview_route_button")
                    )
                    OrynOutlinedButton(
                        text = "Open in Maps",
                        leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                        onClick = {
                            val uri = Uri.parse("geo:${venue.latitude},${venue.longitude}?q=${Uri.encode(venue.name + ", " + venue.address)}")
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                        },
                        modifier = Modifier.weight(1f).testTag("venue_open_external_maps")
                    )
                }

                OrynPrimaryButton(
                    text = "Propose Date Here",
                    leadingIcon = Icons.Filled.Place,
                    onClick = { onPlanDateWithMatch(venue, null) },
                    modifier = Modifier.fillMaxWidth().testTag("venue_propose_date_button")
                )
            }

            is MapMarkerSelection.ClusterSelection -> {
                val cluster = selection.cluster
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${cluster.totalCount} Highlights in Area", style = MaterialTheme.typography.headlineSmall, color = OrynEspresso)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close cluster list", tint = OrynUmber)
                    }
                }
                cluster.profiles.forEach { prof ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = OrynAlabaster,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectProfileFromCluster(prof) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrynAvatarCircle(name = prof.displayName, photoUrl = prof.photoUrl, sizeDp = 42)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${prof.displayName}, ${prof.age}", style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                                Text(LocationPrivacyEngine.displayDistanceFor(account.latitude, account.longitude, prof), style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                            }
                            Text("View", style = MaterialTheme.typography.labelMedium, color = OrynTerracotta)
                        }
                    }
                }
                cluster.venues.forEach { venue ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = OrynLinen,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectVenueFromCluster(venue) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = OrynTerracotta)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(venue.name, style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                                Text(venue.address, style = MaterialTheme.typography.bodySmall, color = OrynUmber, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(venue.category.label, style = MaterialTheme.typography.labelSmall, color = OrynSage)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

    val reportTarget = showReportDialog
    if (reportTarget != null) {
        AlertDialog(
            onDismissRequest = { showReportDialog = null },
            containerColor = OrynCream,
            title = { Text("Safety Report & Block", color = OrynEspresso) },
            text = {
                Text(
                    text = "Hide ${reportTarget.displayName} immediately from your map, Discover feed, and connections?",
                    color = OrynUmber
                )
            },
            confirmButton = {
                OrynPrimaryButton(
                    text = "Report & Block",
                    containerColor = OrynCrimson,
                    onClick = {
                        onReportAndBlock(reportTarget.userId, "Map safety report")
                        showReportDialog = null
                        onDismiss()
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = null }) {
                    Text("Cancel", color = OrynUmber)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MapDiscoveryFilterSheet(
    filters: MapDiscoveryFilters,
    mapDiscoveryEnabled: Boolean,
    onToggleMapOptIn: (Boolean) -> Unit,
    onApply: (MapDiscoveryFilters) -> Unit,
    onDismiss: () -> Unit
) {
    var radius by remember(filters.radiusKm) { mutableFloatStateOf(filters.radiusKm.toFloat().coerceIn(5f, 300f)) }
    var minAge by remember(filters.minAge) { mutableFloatStateOf(filters.minAge.toFloat().coerceIn(18f, 65f)) }
    var maxAge by remember(filters.maxAge) { mutableFloatStateOf(filters.maxAge.toFloat().coerceIn(minAge, 75f)) }
    var minCompat by remember(filters.minCompatibilityPercent) { mutableIntStateOf(filters.minCompatibilityPercent) }
    var selectedTraditions by remember(filters.selectedTraditions) { mutableStateOf(filters.selectedTraditions) }
    var selectedInterests by remember(filters.selectedInterests) { mutableStateOf(filters.selectedInterests) }
    var verifiedOnly by remember(filters.verifiedOnly) { mutableStateOf(filters.verifiedOnly) }
    var venueCategory by remember(filters.selectedVenueCategory) { mutableStateOf(filters.selectedVenueCategory) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text("Map Discovery & Privacy Filters", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)

            Surface(shape = RoundedCornerShape(14.dp), color = OrynLinen, border = BorderStroke(1.dp, OrynOutline)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Appear on Discovery Map", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Text("Shows only your ~2.4km privacy halo, never live GPS", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                    }
                    Switch(
                        checked = mapDiscoveryEnabled,
                        onCheckedChange = onToggleMapOptIn,
                        colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Search Distance", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                Text("${radius.roundToInt()} km", style = MaterialTheme.typography.titleSmall, color = OrynTerracotta)
            }
            Slider(
                value = radius,
                onValueChange = { radius = it },
                valueRange = 5f..300f,
                colors = SliderDefaults.colors(thumbColor = OrynEspresso, activeTrackColor = OrynTerracotta, inactiveTrackColor = OrynSand)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Age Window", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                Text("${minAge.roundToInt()} – ${maxAge.roundToInt()} yrs", style = MaterialTheme.typography.titleSmall, color = OrynTerracotta)
            }
            RangeSlider(
                value = minAge..maxAge,
                onValueChange = { minAge = it.start; maxAge = it.endInclusive },
                valueRange = 18f..75f,
                colors = SliderDefaults.colors(thumbColor = OrynEspresso, activeTrackColor = OrynTerracotta, inactiveTrackColor = OrynSand)
            )

            Text("MINIMUM COMPATIBILITY", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 60, 75, 85).forEach { pct ->
                    OrynSelectableChip(
                        label = if (pct == 0) "Any" else "$pct%+",
                        selected = minCompat == pct,
                        onClick = { minCompat = pct }
                    )
                }
            }

            Text("VENUE TYPE", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynSelectableChip(label = "All Venues", selected = venueCategory == null, onClick = { venueCategory = null })
                VenueCategory.entries.forEach { cat ->
                    OrynSelectableChip(
                        label = cat.label,
                        selected = venueCategory == cat,
                        onClick = { venueCategory = cat }
                    )
                }
            }

            Text("TRADITIONS", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynFaithCatalog.tier1Traditions.filter { it != "Other" }.forEach { trad ->
                    OrynSelectableChip(
                        label = trad,
                        selected = trad in selectedTraditions,
                        onClick = {
                            selectedTraditions = if (trad in selectedTraditions) selectedTraditions - trad else selectedTraditions + trad
                        }
                    )
                }
            }

            Text("INTERESTS", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tea Rituals", "Architecture", "Bookshops", "Nature Walks", "Community Service", "Travel").forEach { tag ->
                    OrynSelectableChip(
                        label = tag,
                        selected = tag in selectedInterests,
                        onClick = {
                            selectedInterests = if (tag in selectedInterests) selectedInterests - tag else selectedInterests + tag
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Verified members only", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                Switch(
                    checked = verifiedOnly,
                    onCheckedChange = { verifiedOnly = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                )
            }

            OrynPrimaryButton(
                text = "Apply Map Filters",
                onClick = {
                    onApply(
                        filters.copy(
                            radiusKm = radius.roundToInt(),
                            minAge = minAge.roundToInt(),
                            maxAge = maxAge.roundToInt(),
                            minCompatibilityPercent = minCompat,
                            selectedTraditions = selectedTraditions,
                            selectedInterests = selectedInterests,
                            verifiedOnly = verifiedOnly,
                            selectedVenueCategory = venueCategory
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("map_apply_filters_button")
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DatePlanProposalSheet(
    venue: DateVenue,
    preselectedPartner: DiscoveryProfile?,
    myUid: String,
    matches: List<MatchThread>,
    onDismiss: () -> Unit,
    onSendDatePlan: (MatchThread, timeLabel: String, note: String) -> Unit,
    onConnectFirst: (DiscoveryProfile) -> Unit
) {
    val activeMatches = remember(matches) { matches.filter { !it.closedWithKindness } }
    var selectedMatch by remember(activeMatches) { mutableStateOf(activeMatches.firstOrNull()) }
    var timeWindow by remember { mutableStateOf("Sat 4:00 PM") }
    var noteDraft by remember { mutableStateOf("Would you like to meet for a calm coffee or walk at ${venue.name}?") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text("Plan Safe Public Date", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)
            Surface(shape = RoundedCornerShape(14.dp), color = OrynLinen, border = BorderStroke(1.dp, OrynOutline)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(venue.name, style = MaterialTheme.typography.titleMedium, color = OrynEspresso)
                    Text("${venue.category.label} • ${venue.address}", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                }
            }

            if (activeMatches.isEmpty()) {
                Text(
                    text = if (preselectedPartner != null) {
                        "Connect with ${preselectedPartner.displayName} first to send a date invitation directly in chat."
                    } else {
                        "Connect with a match in Discover first, then propose public venues inside your chat thread."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynUmber
                )
                if (preselectedPartner != null) {
                    OrynPrimaryButton(
                        text = "Connect with ${preselectedPartner.displayName}",
                        onClick = { onConnectFirst(preselectedPartner) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Text("CHOOSE MATCH", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeMatches.forEach { match ->
                        OrynSelectableChip(
                            label = match.partnerName(myUid),
                            selected = selectedMatch?.id == match.id,
                            onClick = { selectedMatch = match }
                        )
                    }
                }

                Text("SUGGESTED TIME", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Sat 4:00 PM", "Sun 11:00 AM", "Thu 6:30 PM", "Flexible Weekend").forEach { slot ->
                        OrynSelectableChip(
                            label = slot,
                            selected = timeWindow == slot,
                            onClick = { timeWindow = slot }
                        )
                    }
                }

                OrynInputField(
                    label = "Thoughtful Invitation Note",
                    value = noteDraft,
                    onValueChange = { noteDraft = it.take(300) },
                    placeholder = "Share what sounds lovely about meeting here...",
                    singleLine = false
                )

                val chosen = selectedMatch
                OrynPrimaryButton(
                    text = "Send Date Invitation",
                    enabled = chosen != null,
                    onClick = {
                        if (chosen != null) onSendDatePlan(chosen, timeWindow, noteDraft)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("confirm_send_date_plan_button")
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
