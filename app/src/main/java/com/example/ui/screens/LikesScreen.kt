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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ConnectionLike
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UiState
import com.example.ui.components.OrynAvatarCircle
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.components.OrynTagPill
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.OrynViewModel

@Composable
fun LikesScreen(
    viewModel: OrynViewModel
) {
    val likesState by viewModel.likesState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Received, 1 = Sent Notes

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
            Text(
                text = "Likes You",
                style = MaterialTheme.typography.headlineLarge,
                color = OrynEspresso
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "People who read your prompts and reached out with sincerity.",
                style = MaterialTheme.typography.bodyMedium,
                color = OrynUmber
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Mindful Pacing Callout
            OrynEditorialCard(
                containerColor = OrynLinen,
                modifier = Modifier.fillMaxWidth()
            ) {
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
                            text = "Take time to read each note thoughtfully before connecting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynEspresso
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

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
        }

        when (val state = likesState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OrynEspresso)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrynCrimson
                    )
                }
            }

            is UiState.Success -> {
                val allLikes = state.data
                val received = allLikes.filter {
                    it.toUid == viewModel.currentUserId && it.status == "pending"
                }
                val sent = allLikes.filter { it.fromUid == viewModel.currentUserId }
                val items = if (selectedTab == 0) received else sent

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
                                    text = if (selectedTab == 0) "No pending invitations yet" else "No sent notes yet",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = OrynEspresso,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (selectedTab == 0) {
                                        "When someone connects with your profile, their thoughtful note will appear here."
                                    } else {
                                        "Visit Discover to send a thoughtful opening note to someone aligned with your values."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OrynUmber,
                                    textAlign = TextAlign.Center
                                )
                            }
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
private fun ReceivedLikeCard(
    like: ConnectionLike,
    onAccept: () -> Unit,
    onPass: () -> Unit
) {
    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OrynAvatarCircle(name = like.fromDisplayName, photoUrl = like.fromPhotoUrl, sizeDp = 54)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${like.fromDisplayName}, ${like.fromAge}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = OrynEspresso
                    )
                    Text(
                        text = like.fromCity,
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                }
            }

            if (like.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OrynLinen,
                    border = BorderStroke(1.dp, OrynOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (like.promptQuestion.isNotBlank()) {
                            Text(
                                text = like.promptQuestion.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynTerracotta
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = "\"${like.note}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OrynEspresso
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OrynOutlinedButton(
                    text = "Pass",
                    leadingIcon = Icons.Filled.Close,
                    onClick = onPass,
                    modifier = Modifier.weight(0.4f)
                )
                OrynPrimaryButton(
                    text = "Accept & Connect",
                    leadingIcon = Icons.Filled.Check,
                    onClick = onAccept,
                    modifier = Modifier.weight(0.6f)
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
