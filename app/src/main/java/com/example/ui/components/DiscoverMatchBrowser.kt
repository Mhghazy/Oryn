package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.OrynFakePoolSeedData
import com.example.domain.CompatibilityEvaluation
import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.location.LocationPrivacyEngine
import com.example.domain.matching.MutualMatchStatus
import com.example.domain.model.DiscoverViewMode
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.displayGenderLabel
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynAmber
import com.example.ui.theme.OrynAmberSoft
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.DiscoverFeedBundle
import com.example.ui.viewmodel.VirtualDiscoverPerspective
import com.oryn.app.core.util.Haversine

@Composable
fun DiscoverVirtualMatchBar(
    bundle: DiscoverFeedBundle,
    viewMode: DiscoverViewMode,
    showDebugControls: Boolean,
    isSyncingFakePool: Boolean = false,
    syncProgress: Pair<Int, Int>? = null,
    onSelectViewMode: (DiscoverViewMode) -> Unit,
    onSelectPerspective: (VirtualDiscoverPerspective) -> Unit,
    onToggleSyntheticPool: (Boolean) -> Unit,
    onToggleWorldwide: (Boolean) -> Unit,
    onSyncFakePoolToFirestore: () -> Unit = {},
    onRegenerateRandomPoolToFirestore: () -> Unit = {},
    onRegenerateDemoRandomPool: () -> Unit = {}
) {
    Surface(
        color = OrynAlabaster,
        border = BorderStroke(1.dp, OrynOutline),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .testTag("discover_virtual_match_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val lookingFor = bundle.myProfile.interestedIn.ifEmpty { listOf("Compatible") }
                        .joinToString(", ") { displayGenderLabel(it) }
                    Text(
                        text = "Matching for ${bundle.myProfile.displayName}, ${bundle.myProfile.age} (${displayGenderLabel(bundle.myProfile.gender)} → $lookingFor)",
                        style = MaterialTheme.typography.titleSmall,
                        color = OrynInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            if (showDebugControls) {
                                if (bundle.isLiveFirestoreSession) {
                                    append("${bundle.candidates.size} matches (${bundle.syntheticMatchCount} pool) from ${bundle.totalPoolCount} • ${bundle.account.reachMode}")
                                    append(" • Firebase: ${bundle.firestoreSyntheticCount}/${bundle.totalSeedablePoolCount}")
                                } else {
                                    append("${bundle.candidates.size} matches (${bundle.syntheticMatchCount} random • ${bundle.demoMatchCount} demo) from ${bundle.totalPoolCount} pool • ${bundle.account.reachMode}")
                                }
                            } else {
                                append("${bundle.candidates.size} eligible marriage profile${if (bundle.candidates.size == 1) "" else "s"} • ${bundle.account.reachMode}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynUmber
                    )
                    if (showDebugControls && !bundle.lastFakePoolSyncError.isNullOrBlank()) {
                        Text(
                            text = "Sync error: ${bundle.lastFakePoolSyncError}",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynCrimson
                        )
                    }
                }
                if (showDebugControls && bundle.isLiveFirestoreSession) {
                    Spacer(modifier = Modifier.width(8.dp))
                    val progressText = syncProgress?.let { "${it.first}/${it.second}" }
                        ?: "${bundle.firestoreSyntheticCount}/${bundle.totalSeedablePoolCount}"
                    if (isSyncingFakePool || bundle.firestoreSyntheticCount < bundle.totalSeedablePoolCount) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OrynAmberSoft,
                            border = BorderStroke(1.dp, OrynAmber),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isSyncingFakePool, onClick = onSyncFakePoolToFirestore)
                                .testTag("discover_sync_fake_pool_firestore")
                        ) {
                            Text(
                                text = if (isSyncingFakePool) "Seeding $progressText..."
                                else "Generate 1000 (${bundle.firestoreSyntheticCount}/${bundle.totalSeedablePoolCount})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = OrynInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = OrynSageSoft,
                                modifier = Modifier.testTag("discover_firestore_synced_badge")
                            ) {
                                Text(
                                    text = "Firebase ${bundle.firestoreSyntheticCount}/${bundle.totalSeedablePoolCount} ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OrynSage,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = OrynLinen,
                                border = BorderStroke(1.dp, OrynOutline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isSyncingFakePool, onClick = onRegenerateRandomPoolToFirestore)
                                    .testTag("discover_regenerate_fake_pool_firestore")
                            ) {
                                Text(
                                    text = "Regen 1000",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OrynInk,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                } else if (showDebugControls) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = OrynLinen,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onRegenerateDemoRandomPool)
                            .testTag("discover_regenerate_demo_random_pool")
                    ) {
                        Text(
                            text = "Regen 1000",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OrynInk,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = viewMode == DiscoverViewMode.LIST,
                    onClick = { onSelectViewMode(DiscoverViewMode.LIST) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ViewList,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("All Matches (${bundle.candidates.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = OrynEspresso,
                        selectedLabelColor = OrynCream,
                        selectedLeadingIconColor = OrynCream
                    ),
                    modifier = Modifier.testTag("discover_mode_all_matches")
                )
                FilterChip(
                    selected = viewMode == DiscoverViewMode.DECK,
                    onClick = { onSelectViewMode(DiscoverViewMode.DECK) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.ViewAgenda,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Card Deck") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = OrynEspresso,
                        selectedLabelColor = OrynCream,
                        selectedLeadingIconColor = OrynCream
                    ),
                    modifier = Modifier.testTag("discover_mode_deck")
                )

                if (showDebugControls) {
                    if (!bundle.isLiveFirestoreSession) {
                        VirtualDiscoverPerspective.entries.forEach { perspective ->
                            FilterChip(
                                selected = bundle.perspective == perspective,
                                onClick = { onSelectPerspective(perspective) },
                                label = { Text(perspective.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OrynTerracotta,
                                    selectedLabelColor = OrynCream
                                ),
                                modifier = Modifier.testTag("discover_perspective_${perspective.name.lowercase()}")
                            )
                        }
                    }

                    FilterChip(
                        selected = bundle.includeSyntheticPool,
                        onClick = { onToggleSyntheticPool(!bundle.includeSyntheticPool) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Science,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                if (bundle.isLiveFirestoreSession) "1000 Firebase Pool"
                                else "1000 Random Pool"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrynAmberSoft,
                            selectedLabelColor = OrynInk,
                            selectedLeadingIconColor = OrynAmber
                        ),
                        modifier = Modifier.testTag("discover_toggle_fake_pool")
                    )

                    FilterChip(
                        selected = bundle.worldwideDiscoveryOverride,
                        onClick = { onToggleWorldwide(!bundle.worldwideDiscoveryOverride) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                if (bundle.worldwideDiscoveryOverride) "Worldwide"
                                else "Local ${bundle.account.maxDistanceKm}km"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrynSageSoft,
                            selectedLabelColor = OrynSage,
                            selectedLeadingIconColor = OrynSage
                        ),
                        modifier = Modifier.testTag("discover_toggle_worldwide")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverAllMatchRowCard(
    profile: DiscoveryProfile,
    distanceKm: Int,
    genderMatch: Int,
    evaluation: CompatibilityEvaluation,
    mutualStatus: MutualMatchStatus = evaluation.mutualStatus,
    likedYouFirst: Boolean,
    connectedMatchId: String? = null,
    connectActionLabel: String = if (likedYouFirst) "Accept & Connect" else "Connect",
    onOpenFullCard: () -> Unit,
    onOpenPhotos: () -> Unit,
    onQuickConnect: () -> Unit = {},
    onOpenConnectedChat: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val thumbPx = with(LocalDensity.current) { 72.dp.roundToPx().coerceAtLeast(1) }
    val isSynthetic = remember(profile.userId) { OrynFakePoolSeedData.isFakePoolUser(profile.userId) }
    val scenario = remember(profile.userId) { OrynFakePoolSeedData.scenarioFor(profile.userId) }
    val isDemoVirtual = remember(profile.userId) { profile.userId.startsWith("demo_") }
    val photoModel = remember(profile.photoUrl, profile.galleryPhotos) {
        val raw = profile.galleryPhotos.firstOrNull()?.url?.ifBlank { profile.photoUrl } ?: profile.photoUrl
        resolveOrynImageModel(raw)
    }
    val thumbRequest = remember(photoModel, context, thumbPx) {
        photoModel?.let {
            ImageRequest.Builder(context)
                .data(it)
                .size(thumbPx)
                .build()
        }
    }

    OrynEditorialCard(
        containerColor = OrynAlabaster,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenFullCard)
            .testTag("discover_match_row_${profile.userId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(OrynTerracottaSoft)
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = photoModel != null, onClick = onOpenPhotos)
                        .testTag("discover_match_photo_${profile.userId}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumbRequest != null) {
                        AsyncImage(
                            model = thumbRequest,
                            contentDescription = "Open ${profile.displayName} photos",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = profile.displayName.take(1).uppercase().ifEmpty { "O" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = OrynTerracotta
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = OrynInk.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInFull,
                            contentDescription = null,
                            tint = OrynCream,
                            modifier = Modifier
                                .padding(3.dp)
                                .size(11.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${profile.displayName}, ${profile.age}",
                            style = MaterialTheme.typography.titleMedium,
                            color = OrynEspresso,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = OrynSageSoft
                        ) {
                            Text(
                                text = "${evaluation.scorePercent}% Match",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynSage,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    val targetLabels = profile.interestedIn.ifEmpty { listOf("Compatible") }
                        .joinToString { displayGenderLabel(it) }
                    Text(
                        text = "${displayGenderLabel(profile.gender)} → $targetLabels • ${mutualStatusLabel(mutualStatus)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynUmber
                    )
                    val maskedPlace = LocationPrivacyEngine.displayNeighborhoodFor(profile)
                    val fuzzyDistance = Haversine.approximateDistanceLabel(
                        distanceKm.toDouble(),
                        profile.locationPrecision
                    )
                    val residenceSummary = profile.resolvedResidenceGeo().summaryLabel().ifBlank { maskedPlace }
                    Text(
                        text = "${profile.faithHierarchyLabel()} • $residenceSummary • $fuzzyDistance",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when {
                    isSynthetic -> {
                        Surface(shape = RoundedCornerShape(10.dp), color = OrynAmberSoft) {
                            Text(
                                text = "FAKE / SYNTHETIC",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynAmber,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (!scenario.isNullOrBlank()) {
                            OrynTagPill(
                                text = scenario.replace('_', ' '),
                                containerColor = OrynLinen,
                                contentColor = OrynUmber
                            )
                        }
                    }
                    isDemoVirtual -> {
                        Surface(shape = RoundedCornerShape(10.dp), color = OrynTerracottaSoft) {
                            Text(
                                text = "DEMO VIRTUAL PROFILE",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynEspresso,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    else -> {
                        OrynTagPill(
                            text = mutualStatusLabel(mutualStatus),
                            containerColor = when (mutualStatus) {
                                MutualMatchStatus.MUTUAL_MATCH -> OrynSageSoft
                                MutualMatchStatus.RECIPROCAL_COMPATIBLE -> OrynLinen
                                else -> OrynAlabaster
                            },
                            contentColor = when (mutualStatus) {
                                MutualMatchStatus.MUTUAL_MATCH -> OrynSage
                                else -> OrynEspresso
                            }
                        )
                    }
                }

                if (connectedMatchId != null) {
                    Surface(shape = RoundedCornerShape(10.dp), color = OrynSage) {
                        Text(
                            text = "Connected ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynCream,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (likedYouFirst) {
                    Surface(shape = RoundedCornerShape(10.dp), color = OrynEspresso) {
                        Text(
                            text = "Sent Intention",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynCream,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                val isFemale = profile.gender.equals("Woman", true) || profile.gender.equals("Female", true)
                if (isFemale && profile.hijabStatus.isNotBlank()) {
                    OrynTagPill(text = "Hijab: ${profile.hijabStatus}", containerColor = OrynLinen, contentColor = OrynEspresso)
                }

                val natNames = remember(
                    profile.userId,
                    profile.nationalities,
                    profile.primaryNationality,
                    profile.dualNationality
                ) {
                    profile.resolvedNationalities().take(2).mapNotNull { code ->
                        OrynCountriesCatalog.findByIsoOrName(code)?.let { "${it.flag} ${it.name}" } ?: code
                    }
                }
                if (natNames.isNotEmpty()) {
                    OrynTagPill(text = natNames.joinToString(" / "), containerColor = OrynAlabaster, contentColor = OrynInk)
                }

                evaluation.reasons.firstOrNull()?.let { reason ->
                    OrynTagPill(text = reason, containerColor = OrynSageSoft, contentColor = OrynSage)
                }

                val intent = profile.marriageIntention.ifBlank { profile.datingIntentions }
                if (intent.isNotBlank()) {
                    OrynTagPill(text = intent, containerColor = OrynLinen, contentColor = OrynInk)
                }
                val prefsCount = profile.datingPreferences.configuredCount()
                if (prefsCount > 0) {
                    OrynTagPill(
                        text = "$prefsCount partner prefs",
                        containerColor = OrynTerracottaSoft,
                        contentColor = OrynEspresso
                    )
                }
            }

            if (profile.bio.isNotBlank()) {
                Text(
                    text = profile.bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynUmber,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isSynthetic) "ID: ${profile.userId}" else profile.occupation.ifBlank { "Oryn Member" },
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynMutedTaupe,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = OrynLinen,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenFullCard)
                            .testTag("discover_row_profile_${profile.userId}")
                    ) {
                        Text(
                            text = "Profile",
                            style = MaterialTheme.typography.labelMedium,
                            color = OrynEspresso,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    if (connectedMatchId != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OrynSage,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenConnectedChat(connectedMatchId) }
                                .testTag("discover_row_open_chat_${profile.userId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = OrynCream,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Open Chat",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OrynCream,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OrynEspresso,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onQuickConnect)
                                .testTag("discover_row_connect_${profile.userId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = OrynCream,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = connectActionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OrynCream,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun mutualStatusLabel(status: MutualMatchStatus): String = status.badgeLabel
