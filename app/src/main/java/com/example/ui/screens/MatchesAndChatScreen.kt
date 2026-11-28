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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.game.ChessGameState
import com.example.domain.model.ChatMessage
import com.example.domain.model.MatchThread
import com.example.domain.model.UiState
import com.example.ui.components.ChessBoardModalSheet
import com.example.ui.components.KindClosureModalSheet
import com.example.ui.components.MindfulPongModalSheet
import com.example.ui.components.OrynAvatarCircle
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.components.ValuesAlignmentQuizSheet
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
import com.example.ui.viewmodel.OrynViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MatchesAndChatScreen(
    viewModel: OrynViewModel
) {
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val activeMatchId by viewModel.activeMatchId.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val chessByMatch by viewModel.chessByMatch.collectAsStateWithLifecycle()
    val quizByMatch by viewModel.quizAnswersByMatch.collectAsStateWithLifecycle()

    var filterMode by remember { mutableStateOf("all") }
    var showChessSheet by remember { mutableStateOf(false) }
    var showPongSheet by remember { mutableStateOf(false) }
    var showQuizSheet by remember { mutableStateOf(false) }
    var showClosureSheet by remember { mutableStateOf(false) }

    val matches = (matchesState as? UiState.Success)?.data.orEmpty()
    val activeMatch = matches.firstOrNull { it.id == activeMatchId }

    if (activeMatch != null) {
        val partnerName = activeMatch.partnerName(viewModel.currentUserId)
        BackHandler {
            viewModel.openMatchChat(null)
        }
        ChatDetailScreen(
            match = activeMatch,
            myUid = viewModel.currentUserId,
            messagesState = messagesState,
            onBack = { viewModel.openMatchChat(null) },
            onOpenChess = { showChessSheet = true },
            onOpenPong = { showPongSheet = true },
            onOpenQuiz = { showQuizSheet = true },
            onOpenKindClosure = { showClosureSheet = true },
            onProposeCall = {
                viewModel.sendChatMessage(
                    match = activeMatch,
                    text = "Would you like a calm 15-minute Mindful Voice Call this week?",
                    messageType = "call_invite"
                )
            },
            onSendText = { text, clear ->
                viewModel.sendChatMessage(match = activeMatch, text = text, messageType = "text", onSent = clear)
            },
            onSendVoiceNote = { seconds ->
                viewModel.sendChatMessage(
                    match = activeMatch,
                    text = "Voice note (0:${seconds.toString().padStart(2, '0')}) — warm greeting",
                    messageType = "voice_note",
                    audioDurationSeconds = seconds
                )
            }
        )

        if (showChessSheet) {
            ChessBoardModalSheet(
                partnerName = partnerName,
                gameState = chessByMatch[activeMatch.id] ?: ChessGameState(),
                onMakeMove = { from, to -> viewModel.makeChessMove(activeMatch, from, to) },
                onResetBoard = { viewModel.resetChessMatch(activeMatch.id) },
                onDismiss = { showChessSheet = false }
            )
        }
        if (showPongSheet) {
            MindfulPongModalSheet(
                partnerName = partnerName,
                onDismiss = { showPongSheet = false }
            )
        }
        if (showQuizSheet) {
            ValuesAlignmentQuizSheet(
                partnerName = partnerName,
                myAnswers = quizByMatch[activeMatch.id].orEmpty(),
                onAnswerQuestion = { qId, optIdx -> viewModel.answerValuesQuiz(activeMatch.id, qId, optIdx) },
                onDismiss = { showQuizSheet = false }
            )
        }
        if (showClosureSheet) {
            KindClosureModalSheet(
                partnerName = partnerName,
                onConfirmClosure = { reason -> viewModel.closeMatchWithKindness(activeMatch, reason) },
                onDismiss = { showClosureSheet = false }
            )
        }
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
                text = "Unhurried conversations with voice notes, mindful calls, Chess, and Values Quiz.",
                style = MaterialTheme.typography.bodyMedium,
                color = OrynUmber
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "all" to "All (${matches.size})",
                    "active" to "Active",
                    "games" to "With Games"
                ).forEach { (key, label) ->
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
                val filteredMatches = when (filterMode) {
                    "active" -> matches.filter { !it.closedWithKindness && it.lastSenderUid.isNotBlank() }
                    "games" -> matches.filter { !it.activeGameType.isNullOrBlank() }
                    else -> matches
                }

                if (filteredMatches.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Outlined.Forum, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("No conversations in this filter", style = MaterialTheme.typography.headlineSmall, color = OrynEspresso, textAlign = TextAlign.Center)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Mutual introductions from Discover or Likes You appear here.", style = MaterialTheme.typography.bodyMedium, color = OrynUmber, textAlign = TextAlign.Center)
                            }
                        }
                    }
                } else {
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
                                    .width(70.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewModel.openMatchChat(match.id) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Box {
                                    OrynAvatarCircle(name = partnerName, photoUrl = partnerPhoto, sizeDp = 56)
                                    if (match.unreadCount > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = OrynEspresso,
                                            modifier = Modifier.align(Alignment.TopEnd).size(18.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("${match.unreadCount}", style = MaterialTheme.typography.labelSmall, color = OrynCream)
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(partnerName, style = MaterialTheme.typography.labelMedium, color = OrynEspresso, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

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
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("match_row_${match.id}"),
        shape = RoundedCornerShape(16.dp),
        color = OrynAlabaster,
        border = BorderStroke(1.dp, OrynOutline)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            OrynAvatarCircle(name = partnerName, photoUrl = partnerPhoto, sizeDp = 54)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(partnerName, style = MaterialTheme.typography.titleLarge, color = OrynEspresso, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (!match.activeGameType.isNullOrBlank()) {
                            Surface(shape = RoundedCornerShape(10.dp), color = OrynTerracottaSoft) {
                                Text(
                                    text = if (match.activeGameType == "chess") "♟ Chess" else "Quiz",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynEspresso,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (timeLabel.isNotBlank()) {
                        Text(timeLabel, style = MaterialTheme.typography.labelSmall, color = OrynMutedTaupe)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (match.closedWithKindness) "Closed thoughtfully with kindness" else match.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (match.closedWithKindness) OrynMutedTaupe else OrynUmber,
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
    onOpenChess: () -> Unit,
    onOpenPong: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenKindClosure: () -> Unit,
    onProposeCall: () -> Unit,
    onSendText: (String, () -> Unit) -> Unit,
    onSendVoiceNote: (Int) -> Unit
) {
    val partnerName = match.partnerName(myUid)
    val partnerPhoto = match.partnerPhoto(myUid)
    var messageDraft by remember { mutableStateOf("") }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordedSeconds by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordedSeconds = 1
            while (isRecordingVoice && recordedSeconds < 60) {
                delay(1000L)
                recordedSeconds += 1
            }
        }
    }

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
        // Chat Header with Call, Games & Kind Closure
        Surface(
            color = OrynCream,
            border = BorderStroke(1.dp, OrynOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to matches", tint = OrynEspresso)
                    }
                    OrynAvatarCircle(name = partnerName, photoUrl = partnerPhoto, sizeDp = 40)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(partnerName, style = MaterialTheme.typography.titleLarge, color = OrynEspresso)
                        Text(
                            text = if (match.closedWithKindness) "Closed with Kindness" else "Intentional Dialogue",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynTerracotta
                        )
                    }
                    IconButton(onClick = onProposeCall, modifier = Modifier.testTag("chat_call_button")) {
                        Icon(Icons.Filled.Call, contentDescription = "Propose Mindful Call", tint = OrynEspresso)
                    }
                    IconButton(onClick = onOpenChess, modifier = Modifier.testTag("chat_chess_button")) {
                        Icon(Icons.Filled.Extension, contentDescription = "Play Correspondence Chess", tint = OrynTerracotta)
                    }
                    if (!match.closedWithKindness) {
                        IconButton(onClick = onOpenKindClosure, modifier = Modifier.testTag("chat_kind_closure_button")) {
                            Icon(Icons.Filled.Favorite, contentDescription = "Kind Closure", tint = OrynUmber)
                        }
                    }
                }

                // Quick Activity Strip
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrynSelectableChip(label = "♟ Chess", selected = false, onClick = onOpenChess)
                    OrynSelectableChip(label = "Mindful Pong", selected = false, onClick = onOpenPong)
                    OrynSelectableChip(label = "Values Quiz", selected = false, onClick = onOpenQuiz)
                }
            }
        }

        if (match.icebreakerNote.isNotBlank() || match.icebreakerPrompt.isNotBlank()) {
            OrynEditorialCard(
                containerColor = OrynLinen,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        if (match.icebreakerPrompt.isNotBlank()) {
                            Text(match.icebreakerPrompt.uppercase(), style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                        }
                        if (match.icebreakerNote.isNotBlank()) {
                            Text("\"${match.icebreakerNote}\"", style = MaterialTheme.typography.bodySmall, color = OrynEspresso)
                        }
                    }
                }
            }
        }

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
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("Begin your dialogue thoughtfully.", style = MaterialTheme.typography.bodyMedium, color = OrynUmber)
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                ChatBubble(
                                    message = msg,
                                    isMine = msg.senderUid == myUid,
                                    onOpenChess = onOpenChess
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!match.closedWithKindness) {
            Surface(
                color = OrynCream,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (isRecordingVoice) {
                                isRecordingVoice = false
                                onSendVoiceNote(recordedSeconds.coerceAtLeast(3))
                                recordedSeconds = 0
                            } else {
                                isRecordingVoice = true
                            }
                        },
                        modifier = Modifier
                            .testTag("chat_voice_record_button")
                            .minimumInteractiveComponentSize()
                            .background(if (isRecordingVoice) OrynCrimson else OrynLinen, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (isRecordingVoice) "Stop & Send Voice Note" else "Record Voice Note",
                            tint = if (isRecordingVoice) OrynCream else OrynEspresso
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (isRecordingVoice) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = OrynTerracottaSoft,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = OrynEspresso)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Recording warm memo… 0:${recordedSeconds.toString().padStart(2, '0')} (Tap ■ to send)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynEspresso
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = messageDraft,
                            onValueChange = { messageDraft = it.take(1000) },
                            placeholder = { Text("Write a thoughtful reply...", style = MaterialTheme.typography.bodyMedium) },
                            maxLines = 4,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = OrynEspresso,
                                unfocusedBorderColor = OrynOutline,
                                focusedContainerColor = OrynAlabaster,
                                unfocusedContainerColor = OrynAlabaster
                            ),
                            modifier = Modifier.weight(1f).testTag("chat_message_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val canSend = messageDraft.trim().isNotEmpty()
                        IconButton(
                            onClick = {
                                val toSend = messageDraft.trim()
                                if (toSend.isNotEmpty()) {
                                    onSendText(toSend) { messageDraft = "" }
                                }
                            },
                            enabled = canSend,
                            modifier = Modifier
                                .testTag("chat_send_button")
                                .minimumInteractiveComponentSize()
                                .background(if (canSend) OrynEspresso else OrynOutline, CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = OrynCream)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isMine: Boolean,
    onOpenChess: () -> Unit
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeText = message.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: "Sending"
    var isPlayingMemo by remember(message.id) { mutableStateOf(false) }
    var callConfirmed by remember(message.id) { mutableStateOf(message.callAccepted) }

    if (message.messageType == "kind_closure") {
        OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("KIND CLOSURE", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                Spacer(modifier = Modifier.height(4.dp))
                Text(message.text, style = MaterialTheme.typography.bodyMedium, color = OrynInk, textAlign = TextAlign.Center)
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            color = if (isMine) OrynEspresso else OrynAlabaster,
            border = if (isMine) null else BorderStroke(1.dp, OrynOutline),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                when (message.messageType) {
                    "voice_note" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { isPlayingMemo = !isPlayingMemo },
                                modifier = Modifier.size(34.dp).background(if (isMine) OrynTerracotta else OrynTerracottaSoft, CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingMemo) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Play voice note",
                                    tint = if (isMine) OrynCream else OrynEspresso,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isPlayingMemo) "Playing warm voice note…" else message.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) OrynCream else OrynInk
                                )
                                Text(
                                    text = "0:${message.audioDurationSeconds.coerceAtLeast(5).toString().padStart(2, '0')} audio",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) OrynCream.copy(alpha = 0.75f) else OrynTerracotta
                                )
                            }
                        }
                    }

                    "call_invite" -> {
                        Text(message.text, style = MaterialTheme.typography.bodyMedium, color = if (isMine) OrynCream else OrynInk)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (!isMine && !callConfirmed) {
                            OrynPrimaryButton(
                                text = "Accept 15-Min Mindful Call",
                                leadingIcon = Icons.Filled.Call,
                                onClick = { callConfirmed = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (callConfirmed) {
                            Surface(shape = RoundedCornerShape(10.dp), color = OrynSageSoft) {
                                Text(
                                    text = "✓ Mindful Call Confirmed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynSage,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    "game_invite" -> {
                        Text(message.text, style = MaterialTheme.typography.bodyMedium, color = if (isMine) OrynCream else OrynInk)
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMine) OrynCream else OrynTerracottaSoft,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpenChess)
                        ) {
                            Text(
                                text = "♟ Open Interactive Chess Board",
                                style = MaterialTheme.typography.labelMedium,
                                color = OrynEspresso,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    else -> {
                        Text(message.text, style = MaterialTheme.typography.bodyLarge, color = if (isMine) OrynCream else OrynInk)
                    }
                }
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
