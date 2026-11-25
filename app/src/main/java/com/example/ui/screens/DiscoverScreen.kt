package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UiState
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynTagPill
import com.example.ui.components.OrynVerifiedBadge
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.DiscoverFeedBundle
import com.example.ui.viewmodel.OrynViewModel

@Composable
fun DiscoverScreen(
    viewModel: OrynViewModel,
    onOpenPreferences: () -> Unit
) {
    val state by viewModel.discoverBundleState.collectAsStateWithLifecycle()
    var showNoteDialogFor by remember { mutableStateOf<DiscoveryProfile?>(null) }
    var noteDraft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
    ) {
        // Editorial Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Oryn",
                    style = MaterialTheme.typography.headlineLarge,
                    color = OrynEspresso
                )
                Text(
                    text = "DAILY DISCOVER • INTENTIONAL PROFILES",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynTerracotta
                )
            }
            IconButton(
                onClick = onOpenPreferences,
                modifier = Modifier
                    .testTag("discover_preferences_button")
                    .background(OrynLinen, RoundedCornerShape(14.dp))
                    .border(1.dp, OrynOutline, RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Discovery and Mapbox radius filters",
                    tint = OrynEspresso
                )
            }
        }

        when (val current = state) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OrynEspresso)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OrynEditorialCard {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Unable to load profiles",
                                style = MaterialTheme.typography.headlineSmall,
                                color = OrynCrimson
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = current.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrynUmber,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            is UiState.Success -> {
                val bundle: DiscoverFeedBundle = current.data
                val candidate = bundle.candidates.firstOrNull()

                if (candidate == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Explore,
                                    contentDescription = null,
                                    tint = OrynTerracotta,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "You're caught up in ${bundle.account.cityName}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = OrynEspresso,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No new discoverable members match your ${bundle.account.maxDistanceKm} km ${bundle.account.reachMode} zone right now. Expand your Mapbox radius or switch to Worldwide.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OrynUmber,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                OrynPrimaryButton(
                                    text = "Adjust Mapbox Zone & Filters",
                                    onClick = onOpenPreferences,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    val distanceKm = candidate.distanceKmFrom(
                        bundle.account.latitude,
                        bundle.account.longitude
                    )
                    val incomingLike = bundle.incomingLikesByUid[candidate.userId]

                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                        ) {
                            DiscoveryProfileCard(
                                profile = candidate,
                                distanceKm = distanceKm,
                                likedYouFirst = incomingLike != null
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        // Sticky Intentional Action Bar
                        Surface(
                            color = OrynCream,
                            border = BorderStroke(1.dp, OrynOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OrynOutlinedButton(
                                    text = "Pass",
                                    leadingIcon = Icons.Filled.Close,
                                    onClick = {
                                        viewModel.passCandidate(
                                            candidate.userId,
                                            bundle.account.passedUids
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(0.38f)
                                        .testTag("discover_pass_button")
                                )
                                OrynPrimaryButton(
                                    text = if (incomingLike != null) "Accept Match" else "Connect with Intention",
                                    leadingIcon = Icons.Filled.Favorite,
                                    containerColor = OrynEspresso,
                                    onClick = {
                                        if (incomingLike != null) {
                                            viewModel.connectWithIntention(
                                                myProfile = bundle.myProfile,
                                                targetProfile = candidate,
                                                note = "",
                                                incomingLike = incomingLike
                                            )
                                        } else {
                                            noteDraft = ""
                                            showNoteDialogFor = candidate
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(0.62f)
                                        .testTag("discover_connect_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val targetForDialog = showNoteDialogFor
    val successData = (state as? UiState.Success)?.data
    if (targetForDialog != null && successData != null) {
        AlertDialog(
            onDismissRequest = { showNoteDialogFor = null },
            containerColor = OrynCream,
            title = {
                Text(
                    text = "Connect with ${targetForDialog.displayName}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OrynEspresso
                )
            },
            text = {
                Column {
                    if (targetForDialog.promptQuestion.isNotBlank()) {
                        Text(
                            text = targetForDialog.promptQuestion,
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynTerracotta
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = "Add a thoughtful opening note (optional) to introduce yourself with sincerity.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it.take(300) },
                        placeholder = { Text("Share what resonated with you...") },
                        minLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OrynEspresso,
                            unfocusedBorderColor = OrynOutline,
                            focusedContainerColor = OrynAlabaster,
                            unfocusedContainerColor = OrynAlabaster
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("connect_note_input")
                    )
                }
            },
            confirmButton = {
                OrynPrimaryButton(
                    text = "Send Invitation",
                    onClick = {
                        viewModel.connectWithIntention(
                            myProfile = successData.myProfile,
                            targetProfile = targetForDialog,
                            note = noteDraft,
                            incomingLike = successData.incomingLikesByUid[targetForDialog.userId]
                        )
                        showNoteDialogFor = null
                    },
                    modifier = Modifier.testTag("confirm_send_invitation_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialogFor = null }) {
                    Text("Cancel", color = OrynUmber)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoveryProfileCard(
    profile: DiscoveryProfile,
    distanceKm: Int,
    likedYouFirst: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Portrait Hero Card
        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .background(OrynTerracottaSoft),
                    contentAlignment = Alignment.Center
                ) {
                    if (profile.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = profile.photoUrl,
                            contentDescription = "${profile.displayName} portrait",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = profile.displayName.take(1).uppercase().ifEmpty { "O" },
                                style = MaterialTheme.typography.displayLarge,
                                color = OrynTerracotta
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${profile.cityName} • ${profile.faith}",
                                style = MaterialTheme.typography.labelMedium,
                                color = OrynUmber
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (profile.phoneVerified) {
                            OrynVerifiedBadge("Verified")
                        }
                        if (likedYouFirst) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = OrynEspresso
                            ) {
                                Text(
                                    text = "Sent you an intention",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynCream,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "${profile.displayName}, ${profile.age}",
                        style = MaterialTheme.typography.displayMedium,
                        color = OrynEspresso
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = OrynTerracotta,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val locationText = buildString {
                            if (profile.neighborhoodName.isNotBlank()) {
                                append("${profile.neighborhoodName}, ")
                            }
                            append("${profile.cityName} • $distanceKm km away")
                        }
                        Text(
                            text = locationText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OrynUmber
                        )
                    }

                    if (profile.occupation.isNotBlank() || profile.education.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.WorkOutline,
                                contentDescription = null,
                                tint = OrynMutedTaupe,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = listOf(profile.occupation, profile.education)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrynUmber
                            )
                        }
                    }

                    if (profile.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyLarge,
                            color = OrynEspresso
                        )
                    }
                }
            }
        }

        // Faith & Worldview Card
        OrynEditorialCard(
            containerColor = OrynLinen,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "A FEW THINGS ABOUT ME",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynTerracotta
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrynTagPill(text = profile.faith, containerColor = OrynAlabaster)
                    if (profile.practiceLevel.isNotBlank()) {
                        OrynTagPill(text = profile.practiceLevel, containerColor = OrynAlabaster)
                    }
                    if (profile.heritage.isNotBlank()) {
                        OrynTagPill(text = profile.heritage, containerColor = OrynAlabaster)
                    }
                    if (profile.maritalStatus.isNotBlank()) {
                        OrynTagPill(text = profile.maritalStatus, containerColor = OrynAlabaster)
                    }
                    profile.lifestyleTags.forEach { tag ->
                        OrynTagPill(text = tag, containerColor = OrynAlabaster)
                    }
                }
            }
        }

        // Personal Prompt Card
        if (profile.promptAnswer.isNotBlank()) {
            OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = OrynTerracotta,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = profile.promptQuestion.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynTerracotta
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "\"${profile.promptAnswer}\"",
                        style = MaterialTheme.typography.headlineSmall,
                        color = OrynEspresso
                    )
                }
            }
        }
    }
}
