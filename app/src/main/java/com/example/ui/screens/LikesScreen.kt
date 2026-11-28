package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.domain.model.ConnectionLike
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UiState
import com.example.ui.components.OrynAvatarCircle
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.components.OrynTagPill
import com.example.ui.components.OrynVerifiedBadge
import com.example.ui.components.resolveOrynImageModel
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.OrynViewModel

@Composable
fun LikesScreen(
    viewModel: OrynViewModel
) {
    val likesState by viewModel.likesState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Received, 1 = Sent Notes
    var isGridView by remember { mutableStateOf(false) }
    var interactionFilter by remember { mutableStateOf("all") } // all | prompt_reply | photo_comment

    val myProfile = (myProfileState as? UiState.Success)?.data
        ?: DiscoveryProfile(userId = viewModel.currentUserId, displayName = "Oryn Member")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Likes You",
                        style = MaterialTheme.typography.headlineLarge,
                        color = OrynEspresso
                    )
                    Text(
                        text = "People who read your prompts and reached out thoughtfully.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                }
                IconButton(
                    onClick = { isGridView = !isGridView },
                    modifier = Modifier.testTag("likes_toggle_view_button")
                ) {
                    Icon(
                        imageVector = if (isGridView) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                        contentDescription = if (isGridView) "Switch to Story Card view" else "Switch to Grid view",
                        tint = OrynEspresso
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MarkEmailUnread,
                        contentDescription = null,
                        tint = OrynTerracotta,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "MINDFUL PACING",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynTerracotta
                        )
                        Text(
                            text = "Take time to read each note or photo reply before connecting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynEspresso
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OrynSelectableChip(
                    label = "Received",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("likes_tab_received")
                )
                OrynSelectableChip(
                    label = "Sent Notes",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("likes_tab_sent")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "All", "prompt_reply" to "Prompt Replies", "photo_comment" to "Photo Notes").forEach { (k, label) ->
                    OrynSelectableChip(
                        label = label,
                        selected = interactionFilter == k,
                        onClick = { interactionFilter = k }
                    )
                }
            }
        }

        when (val state = likesState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OrynEspresso)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = OrynCrimson)
                }
            }

            is UiState.Success -> {
                val allLikes = state.data
                val baseItems = if (selectedTab == 0) {
                    allLikes.filter { it.toUid == viewModel.currentUserId && it.status == "pending" }
                } else {
                    allLikes.filter { it.fromUid == viewModel.currentUserId }
                }
                val items = if (interactionFilter == "all") {
                    baseItems
                } else {
                    baseItems.filter { it.interactionType == interactionFilter }
                }

                if (items.isEmpty()) {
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
                                    imageVector = Icons.Filled.FavoriteBorder,
                                    contentDescription = null,
                                    tint = OrynTerracotta,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (selectedTab == 0) "No pending invitations in this filter" else "No sent notes yet",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = OrynEspresso,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Visit Discover to explore aligned profiles and share a thoughtful opening note.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OrynUmber,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        gridItems(items, key = { it.id }) { like ->
                            GridLikeTile(
                                like = like,
                                isReceived = selectedTab == 0,
                                onAccept = { viewModel.respondToIncomingLike(like, true, myProfile) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items, key = { it.id }) { like ->
                            if (selectedTab == 0) {
                                ReceivedLikeCard(
                                    like = like,
                                    onAccept = { viewModel.respondToIncomingLike(like, true, myProfile) },
                                    onPass = { viewModel.respondToIncomingLike(like, false, myProfile) }
                                )
                            } else {
                                SentLikeCard(like = like)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GridLikeTile(
    like: ConnectionLike,
    isReceived: Boolean,
    onAccept: () -> Unit
) {
    val photoRef = if (isReceived) like.fromPhotoUrl else like.toPhotoUrl
    val model = remember(photoRef) { resolveOrynImageModel(photoRef) }
    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(OrynTerracottaSoft),
                contentAlignment = Alignment.Center
            ) {
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = like.fromDisplayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (like.fromVerified && isReceived) {
                    Box(modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                        OrynVerifiedBadge("Verified")
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = if (isReceived) "${like.fromDisplayName}, ${like.fromAge}" else like.toDisplayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = OrynInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (like.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "\"${like.note}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isReceived) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OrynPrimaryButton(
                        text = "Connect",
                        onClick = onAccept,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceivedLikeCard(
    like: ConnectionLike,
    onAccept: () -> Unit,
    onPass: () -> Unit
) {
    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OrynAvatarCircle(name = like.fromDisplayName, photoUrl = like.fromPhotoUrl, sizeDp = 56)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${like.fromDisplayName}, ${like.fromAge}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = OrynEspresso
                        )
                        if (like.fromVerified) OrynVerifiedBadge("Verified")
                    }
                    Text(
                        text = like.fromCity,
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                    if (like.fromFaithSummary.isNotBlank()) {
                        Text(
                            text = like.fromFaithSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynTerracotta
                        )
                    }
                }
            }

            if (like.note.isNotBlank() || like.promptQuestion.isNotBlank() || like.targetPhotoCaption.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = OrynLinen,
                    border = BorderStroke(1.dp, OrynOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        val badgeLabel = when (like.interactionType) {
                            "photo_comment" -> "COMMENTED ON PHOTO: ${like.targetPhotoCaption}"
                            "prompt_reply" -> like.promptQuestion.ifBlank { "PROMPT REPLY" }
                            else -> "OPENING NOTE"
                        }
                        Text(
                            text = badgeLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynTerracotta
                        )
                        if (like.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "\"${like.note}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrynEspresso
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OrynOutlinedButton(
                    text = "Pass",
                    leadingIcon = Icons.Filled.Close,
                    onClick = onPass,
                    modifier = Modifier.weight(0.38f)
                )
                OrynPrimaryButton(
                    text = "Accept & Connect",
                    leadingIcon = Icons.Filled.Check,
                    onClick = onAccept,
                    modifier = Modifier.weight(0.62f)
                )
            }
        }
    }
}

@Composable
private fun SentLikeCard(like: ConnectionLike) {
    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrynAvatarCircle(name = like.toDisplayName, photoUrl = like.toPhotoUrl, sizeDp = 46)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = like.toDisplayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = OrynEspresso
                    )
                }
                val statusColors = when (like.status) {
                    "accepted" -> OrynSageSoft to OrynSage
                    "passed" -> OrynLinen to OrynUmber
                    else -> OrynAlabaster to OrynTerracotta
                }
                OrynTagPill(
                    text = like.status.replaceFirstChar { it.uppercase() },
                    containerColor = statusColors.first,
                    contentColor = statusColors.second
                )
            }
            if (like.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Your note: \"${like.note}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynUmber
                )
            }
        }
    }
}
