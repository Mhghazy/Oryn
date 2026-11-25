package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ChatMessage
import com.example.domain.model.MatchThread
import com.example.domain.model.UiState
import com.example.ui.components.OrynAvatarCircle
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynSelectableChip
import com.example.ui.components.OrynVerifiedBadge
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.OrynViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MatchesAndChatScreen(
    viewModel: OrynViewModel
) {
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val activeMatchId by viewModel.activeMatchId.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    var filterMode by remember { mutableStateOf("all") }

    val matches = (matchesState as? UiState.Success)?.data.orEmpty()
    val activeMatch = matches.firstOrNull { it.id == activeMatchId }

    if (activeMatch != null) {
        BackHandler {
            viewModel.openMatchChat(null)
        }
        ChatDetailScreen(
            match = activeMatch,
            myUid = viewModel.currentUserId,
            messagesState = messagesState,
            onBack = { viewModel.openMatchChat(null) },
            onSend = { text, clear ->
                viewModel.sendChatMessage(activeMatch, text, clear)
            }
        )
        return
    }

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
                text = "Mindful Connections",
                style = MaterialTheme.typography.headlineLarge,
                color = OrynEspresso
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Real-time conversations grounded in shared values and mutual intent.",
                style = MaterialTheme.typography.bodyMedium,
                color = OrynUmber
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "All (${matches.size})", "active" to "Active Chats").forEach { (key, label) ->
                    OrynSelectableChip(
                        label = label,
                        selected = filterMode == key,
                        onClick = { filterMode = key }
                    )
                }
            }
        }

        when (val state = matchesState) {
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
                val filteredMatches = if (filterMode == "active") {
                    matches.filter { it.lastSenderUid.isNotBlank() }
                } else {
                    matches
                }

                if (filteredMatches.isEmpty()) {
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
                                    imageVector = Icons.Outlined.Forum,
                                    contentDescription = null,
                                    tint = OrynTerracotta,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No conversations yet",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = OrynEspresso,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Mutual connections from Discover or Likes You appear here for real-time chat.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OrynUmber,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    // Active Connections Horizontal Rail
                    Text(
                        text = "ACTIVE CONNECTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(filteredMatches, key = { "rail_${it.id}" }) { match ->
                            val partnerName = match.partnerName(viewModel.currentUserId)
                            val partnerPhoto = match.partnerPhoto(viewModel.currentUserId)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(68.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.openMatchChat(match.id) }
                                    .padding(vertical = 4.dp)
                            ) {
                                OrynAvatarCircle(name = partnerName, photoUrl = partnerPhoto, sizeDp = 56)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = partnerName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OrynEspresso,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredMatches, key = { it.id }) { match ->
                            MatchRowCard(
                                match = match,
                                myUid = viewModel.currentUserId,
                                onClick = { viewModel.openMatchChat(match.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchRowCard(
    match: MatchThread,
    myUid: String,
    onClick: () -> Unit
) {
    val partnerName = match.partnerName(myUid)
    val partnerPhoto = match.partnerPhoto(myUid)
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeLabel = match.lastMessageAt?.toDate()?.let { timeFormatter.format(it) } ?: ""

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("match_row_${match.id}"),
        shape = RoundedCornerShape(18.dp),
        color = OrynAlabaster,
        border = BorderStroke(1.dp, OrynOutline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OrynAvatarCircle(name = partnerName, photoUrl = partnerPhoto, sizeDp = 54)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = partnerName,
                        style = MaterialTheme.typography.titleLarge,
                        color = OrynEspresso,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (timeLabel.isNotBlank()) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynMutedTaupe
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = match.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynUmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ChatDetailScreen(
    match: MatchThread,
    myUid: String,
    messagesState: UiState<List<ChatMessage>>,
    onBack: () -> Unit,
    onSend: (String, () -> Unit) -> Unit
) {
    val partnerName = match.partnerName(myUid)
    val partnerPhoto = match.partnerPhoto(myUid)
    var messageDraft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
            .imePadding()
    ) {
        // Chat Top Bar
        Surface(
            color = OrynCream,
            border = BorderStroke(1.dp, OrynOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to matches",
                        tint = OrynEspresso
                    )
                }
                OrynAvatarCircle(name = partnerName, photoUrl = partnerPhoto, sizeDp = 42)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = partnerName,
                        style = MaterialTheme.typography.titleLarge,
                        color = OrynEspresso
                    )
                    Text(
                        text = "Intentional Courtship",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta
                    )
                }
                OrynVerifiedBadge("Encrypted")
            }
        }

        // Icebreaker Prompt Banner
        if (match.icebreakerNote.isNotBlank() || match.icebreakerPrompt.isNotBlank()) {
            OrynEditorialCard(
                containerColor = OrynLinen,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = OrynTerracotta,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        if (match.icebreakerPrompt.isNotBlank()) {
                            Text(
                                text = match.icebreakerPrompt.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynTerracotta
                            )
                        }
                        if (match.icebreakerNote.isNotBlank()) {
                            Text(
                                text = "\"${match.icebreakerNote}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynEspresso
                            )
                        }
                    }
                }
            }
        }

        // Message Stream
        Box(modifier = Modifier.weight(1f)) {
            when (messagesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = OrynEspresso)
                    }
                }

                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        Text(messagesState.message, color = OrynCrimson)
                    }
                }

                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Begin your dialogue thoughtfully. Messages synchronize in real time.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrynUmber,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                ChatBubble(message = msg, isMine = msg.senderUid == myUid)
                            }
                        }
                    }
                }
            }
        }

        // Message Composer
        Surface(
            color = OrynCream,
            border = BorderStroke(1.dp, OrynOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = messageDraft,
                    onValueChange = { messageDraft = it.take(1000) },
                    placeholder = { Text("Write a thoughtful reply...", style = MaterialTheme.typography.bodyMedium) },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OrynEspresso,
                        unfocusedBorderColor = OrynOutline,
                        focusedContainerColor = OrynAlabaster,
                        unfocusedContainerColor = OrynAlabaster
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                val canSend = messageDraft.trim().isNotEmpty()
                IconButton(
                    onClick = {
                        val toSend = messageDraft.trim()
                        if (toSend.isNotEmpty()) {
                            onSend(toSend) { messageDraft = "" }
                        }
                    },
                    enabled = canSend,
                    modifier = Modifier
                        .testTag("chat_send_button")
                        .minimumInteractiveComponentSize()
                        .background(
                            color = if (canSend) OrynEspresso else OrynOutline,
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = OrynCream
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isMine: Boolean
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeText = message.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: "Sending"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            color = if (isMine) OrynEspresso else OrynAlabaster,
            border = if (isMine) null else BorderStroke(1.dp, OrynOutline),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isMine) OrynCream else OrynEspresso
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) OrynCream.copy(alpha = 0.7f) else OrynMutedTaupe
                )
            }
        }
    }
}
