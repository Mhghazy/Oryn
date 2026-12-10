package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.game.ChessGameState
import com.example.domain.model.ChatMessage
import com.example.domain.model.DateVenue
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MatchThread
import com.example.domain.model.UiState
import com.example.domain.model.VenueCategory
import com.example.ui.components.ChessBoardModalSheet
import com.example.ui.components.KindClosureModalSheet
import com.example.ui.components.MindfulPongModalSheet
import com.example.ui.components.OrynAvatarCircle
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynInputField
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.components.OrynTagPill
import com.example.ui.components.ValuesAlignmentQuizSheet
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
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val mapVenues by viewModel.mapVenues.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val activeMatchId by viewModel.activeMatchId.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val chessByMatch by viewModel.chessByMatch.collectAsStateWithLifecycle()
    val quizByMatch by viewModel.quizAnswersByMatch.collectAsStateWithLifecycle()
    val acceptedCallIds by viewModel.acceptedCallMessageIds.collectAsStateWithLifecycle()

    var filterMode by remember { mutableStateOf("all") }
    var showChessSheet by remember { mutableStateOf(false) }
    var showPongSheet by remember { mutableStateOf(false) }
    var showQuizSheet by remember { mutableStateOf(false) }
    var showClosureSheet by remember { mutableStateOf(false) }
    var showDatePlanSheet by remember { mutableStateOf(false) }
    var showPartnerProfileSheet by remember { mutableStateOf(false) }

    val account = (accountState as? UiState.Success)?.data
    val matches = (matchesState as? UiState.Success)?.data.orEmpty()
    val activeMatch = matches.firstOrNull { it.id == activeMatchId }

    if (activeMatchId != null && activeMatch == null) {
        if (matchesState is UiState.Loading) {
            BackHandler { viewModel.openMatchChat(null) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OrynCream)
            ) {
                Surface(
                    color = OrynCream,
                    border = BorderStroke(1.dp, OrynOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.openMatchChat(null) }, modifier = Modifier.testTag("chat_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to matches", tint = OrynEspresso)
                        }
                        Text("Loading dialogue...", style = MaterialTheme.typography.titleLarge, color = OrynEspresso)
                    }
                }
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OrynEspresso)
                }
            }
            return
        } else {
            LaunchedEffect(activeMatchId) {
                viewModel.openMatchChat(null)
            }
        }
    }

    if (activeMatch != null) {
        val partnerName = activeMatch.partnerName(viewModel.currentUserId)
        val partnerUid = activeMatch.partnerUid(viewModel.currentUserId)
        val partnerProfile = remember(partnerUid) { viewModel.partnerProfileFor(partnerUid) }

        BackHandler {
            viewModel.openMatchChat(null)
        }
        ChatDetailScreen(
            match = activeMatch,
            myUid = viewModel.currentUserId,
            messagesState = messagesState,
            acceptedCallIds = acceptedCallIds,
            onBack = { viewModel.openMatchChat(null) },
            onOpenPartnerProfile = { showPartnerProfileSheet = true },
            onOpenChess = { showChessSheet = true },
            onOpenPong = { showPongSheet = true },
            onOpenQuiz = { showQuizSheet = true },
            onOpenPlanDate = {
                val lat = account?.latitude ?: 51.5074
                val lon = account?.longitude ?: -0.1278
                val city = account?.cityName?.ifBlank { "London" } ?: "London"
                viewModel.loadDateVenuesForViewport(lat, lon, city, force = true)
                showDatePlanSheet = true
            },
            onOpenKindClosure = { showClosureSheet = true },
            onProposeCall = {
                viewModel.sendChatMessage(
                    match = activeMatch,
                    text = "Would you like a calm 15-minute Mindful Voice Call this week?",
                    messageType = "call_invite"
                )
            },
            onAcceptCall = { msg ->
                viewModel.acceptCallInvite(activeMatch, msg)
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
            },
            onAcceptDatePlan = { msg ->
                val city = account?.cityName?.ifBlank { "London" } ?: "London"
                val venue = DateVenue(
                    id = msg.datePlanVenueId.ifBlank { "venue_${msg.id}" },
                    name = msg.datePlanVenueName.ifBlank { "Public Date Spot" },
                    category = VenueCategory.fromKey(msg.datePlanVenueCategory),
                    address = msg.datePlanAddress,
                    neighborhood = msg.datePlanAddress.substringAfter(",").trim().ifBlank { city },
                    cityName = city,
                    latitude = msg.datePlanLat,
                    longitude = msg.datePlanLon
                )
                viewModel.proposeDateVenueInChat(
                    match = activeMatch,
                    venue = venue,
                    proposedTimeLabel = msg.datePlanTimeLabel.ifBlank { "Confirmed Time" },
                    note = "Confirmed! Looking forward to meeting at ${venue.name}.",
                    planStatus = "accepted"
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
        if (showDatePlanSheet) {
            InChatDatePlanSheet(
                partnerName = partnerName,
                venues = mapVenues,
                onProposeVenue = { venue, timeSlot, note ->
                    viewModel.proposeDateVenueInChat(
                        match = activeMatch,
                        venue = venue,
                        proposedTimeLabel = timeSlot,
                        note = note
                    )
                    showDatePlanSheet = false
                },
                onDismiss = { showDatePlanSheet = false }
            )
        }
        if (showPartnerProfileSheet) {
            PartnerProfilePreviewSheet(
                partnerName = partnerName,
                partnerPhoto = activeMatch.partnerPhoto(viewModel.currentUserId),
                profile = partnerProfile,
                icebreakerPrompt = activeMatch.icebreakerPrompt,
                onDismiss = { showPartnerProfileSheet = false }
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

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                    "active" -> matches.filter { !it.closedWithKindness }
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
                                Text(
                                    text = if (matches.isEmpty()) "No mindful connections yet" else "No conversations in this filter",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = OrynEspresso,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Mutual introductions from Discover or Likes You appear here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OrynUmber,
                                    textAlign = TextAlign.Center
                                )
                                if (matches.isNotEmpty() && filterMode != "all") {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    OrynSelectableChip(
                                        label = "Show All (${matches.size})",
                                        selected = false,
                                        onClick = { filterMode = "all" }
                                    )
                                }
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
                            val hasUnread = match.unreadCount > 0 &&
                                match.lastSenderUid != viewModel.currentUserId &&
                                !match.closedWithKindness
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewModel.openMatchChat(match.id) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Box {
                                    OrynAvatarCircle(name = partnerName, photoUrl = partnerPhoto, sizeDp = 56)
                                    if (hasUnread) {
                                        Surface(
                                            shape = CircleShape,
                                            color = OrynEspresso,
                                            modifier = Modifier.align(Alignment.TopEnd).size(20.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = match.unreadCount.coerceAtMost(9).toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = OrynCream
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = partnerName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Medium,
                                    color = OrynEspresso,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
    val timeLabel = (match.lastMessageAt ?: match.createdAt)?.toDate()?.let { timeFormatter.format(it) } ?: ""
    val hasUnread = match.unreadCount > 0 && match.lastSenderUid != myUid && !match.closedWithKindness

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("match_row_${match.id}"),
        shape = RoundedCornerShape(16.dp),
        color = OrynAlabaster,
        border = BorderStroke(1.dp, if (hasUnread) OrynEspresso.copy(alpha = 0.35f) else OrynOutline)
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
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = partnerName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold,
                            color = OrynEspresso,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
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
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (timeLabel.isNotBlank()) {
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasUnread) OrynEspresso else OrynMutedTaupe
                            )
                        }
                        if (hasUnread) {
                            Surface(
                                shape = CircleShape,
                                color = OrynEspresso,
                                modifier = Modifier.size(18.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = match.unreadCount.coerceAtMost(9).toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OrynCream
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                val preview = when {
                    match.closedWithKindness -> "Closed thoughtfully with kindness"
                    match.lastMessage.isNotBlank() -> match.lastMessage
                    else -> "Say hello to begin your dialogue"
                }
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal,
                    color = if (match.closedWithKindness) OrynMutedTaupe else if (hasUnread) OrynInk else OrynUmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatDetailScreen(
    match: MatchThread,
    myUid: String,
    messagesState: UiState<List<ChatMessage>>,
    acceptedCallIds: Set<String>,
    onBack: () -> Unit,
    onOpenPartnerProfile: () -> Unit,
    onOpenChess: () -> Unit,
    onOpenPong: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenPlanDate: () -> Unit,
    onOpenKindClosure: () -> Unit,
    onProposeCall: () -> Unit,
    onAcceptCall: (ChatMessage) -> Unit,
    onSendText: (String, () -> Unit) -> Unit,
    onSendVoiceNote: (Int) -> Unit,
    onAcceptDatePlan: (ChatMessage) -> Unit
) {
    val partnerName = match.partnerName(myUid)
    val partnerPhoto = match.partnerPhoto(myUid)
    var messageDraft by remember(match.id) { mutableStateOf("") }
    var isRecordingVoice by remember(match.id) { mutableStateOf(false) }
    var recordedSeconds by remember(match.id) { mutableIntStateOf(0) }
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
    ) {
        // Chat Header with Partner Profile Preview, Call, Games & Kind Closure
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
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenPartnerProfile)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("chat_partner_header"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrynAvatarCircle(name = partnerName, photoUrl = partnerPhoto, sizeDp = 40)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = partnerName,
                                style = MaterialTheme.typography.titleLarge,
                                color = OrynEspresso,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (match.closedWithKindness) "Closed with Kindness" else "Intentional Dialogue • Tap profile",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynTerracotta,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!match.closedWithKindness) {
                        IconButton(onClick = onProposeCall, modifier = Modifier.testTag("chat_call_button")) {
                            Icon(Icons.Filled.Call, contentDescription = "Propose Mindful Call", tint = OrynEspresso)
                        }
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!match.closedWithKindness) {
                        OrynSelectableChip(
                            label = "Plan Date",
                            selected = false,
                            onClick = onOpenPlanDate,
                            modifier = Modifier.testTag("chat_plan_date_chip")
                        )
                    }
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
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Outlined.Forum, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Begin your dialogue thoughtfully with $partnerName.",
                                style = MaterialTheme.typography.titleMedium,
                                color = OrynEspresso,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap a gentle opener below to start:",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber,
                                textAlign = TextAlign.Center
                            )
                            if (!match.closedWithKindness) {
                                Spacer(modifier = Modifier.height(14.dp))
                                val starters = listOfNotNull(
                                    match.icebreakerPrompt.takeIf { it.isNotBlank() }?.let {
                                        "Hi $partnerName — I loved your note on \"$it\"."
                                    },
                                    "Hi $partnerName! How has your week been unfolding?",
                                    "What's a quiet weekend ritual you never rush?",
                                    "Shall we open a slow game of Correspondence Chess?"
                                ).distinct()
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    starters.forEach { opener ->
                                        OrynSelectableChip(
                                            label = opener.take(36) + if (opener.length > 36) "…" else "",
                                            selected = false,
                                            onClick = { messageDraft = opener }
                                        )
                                    }
                                }
                            }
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
                                    isChatClosed = match.closedWithKindness,
                                    isCallAccepted = msg.callAccepted || msg.id in acceptedCallIds,
                                    onOpenChess = onOpenChess,
                                    onAcceptCall = { onAcceptCall(msg) },
                                    onAcceptDatePlan = { onAcceptDatePlan(msg) },
                                    onSuggestAnotherSpot = onOpenPlanDate
                                )
                            }
                        }
                    }
                }
            }
        }

        if (match.closedWithKindness) {
            Surface(
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier.fillMaxWidth().testTag("chat_closed_footer")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Closed thoughtfully with kindness",
                            style = MaterialTheme.typography.labelMedium,
                            color = OrynEspresso
                        )
                        if (match.closureReason.isNotBlank()) {
                            Text(
                                text = match.closureReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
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
                        val submitMessage = {
                            val toSend = messageDraft.trim()
                            if (toSend.isNotEmpty()) {
                                onSendText(toSend) { messageDraft = "" }
                            }
                        }
                        OutlinedTextField(
                            value = messageDraft,
                            onValueChange = { messageDraft = it.take(1000) },
                            placeholder = { Text("Write a thoughtful reply...", style = MaterialTheme.typography.bodyMedium) },
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Send
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = { submitMessage() }
                            ),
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
                            onClick = submitMessage,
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
    isChatClosed: Boolean,
    isCallAccepted: Boolean,
    onOpenChess: () -> Unit,
    onAcceptCall: () -> Unit,
    onAcceptDatePlan: () -> Unit,
    onSuggestAnotherSpot: () -> Unit
) {
    val context = LocalContext.current
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeText = message.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: "Sending"
    val totalAudioSeconds = message.audioDurationSeconds.coerceAtLeast(5)
    var isPlayingMemo by remember(message.id) { mutableStateOf(false) }
    var elapsedAudioSeconds by remember(message.id) { mutableIntStateOf(0) }

    LaunchedEffect(isPlayingMemo, message.id) {
        if (isPlayingMemo) {
            if (elapsedAudioSeconds >= totalAudioSeconds) {
                elapsedAudioSeconds = 0
            }
            while (isPlayingMemo && elapsedAudioSeconds < totalAudioSeconds) {
                delay(1000L)
                elapsedAudioSeconds += 1
            }
            if (elapsedAudioSeconds >= totalAudioSeconds) {
                isPlayingMemo = false
                elapsedAudioSeconds = 0
            }
        }
    }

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
                        val bars = message.audioWaveform.ifEmpty {
                            listOf(0.35f, 0.7f, 0.9f, 0.5f, 0.8f, 0.6f, 0.75f, 0.4f, 0.65f, 0.5f)
                        }
                        val progressFraction = if (isPlayingMemo || elapsedAudioSeconds > 0) {
                            (elapsedAudioSeconds.toFloat() / totalAudioSeconds.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { isPlayingMemo = !isPlayingMemo },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .background(if (isMine) OrynTerracotta else OrynTerracottaSoft, CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingMemo) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlayingMemo) "Pause voice note" else "Play voice note",
                                    tint = if (isMine) OrynCream else OrynEspresso,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPlayingMemo) "Playing warm voice note…" else message.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) OrynCream else OrynInk
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    bars.forEachIndexed { idx, amp ->
                                        val barFraction = (idx + 1).toFloat() / bars.size.toFloat()
                                        val active = progressFraction > 0f && barFraction <= progressFraction
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height((8 + (amp.coerceIn(0.2f, 1f) * 16)).dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(
                                                    when {
                                                        active && isMine -> OrynCream
                                                        active -> OrynEspresso
                                                        isMine -> OrynCream.copy(alpha = 0.35f)
                                                        else -> OrynTerracottaSoft
                                                    }
                                                )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isPlayingMemo || elapsedAudioSeconds > 0) {
                                        "0:${elapsedAudioSeconds.toString().padStart(2, '0')} / 0:${totalAudioSeconds.toString().padStart(2, '0')}"
                                    } else {
                                        "0:${totalAudioSeconds.toString().padStart(2, '0')} audio"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) OrynCream.copy(alpha = 0.75f) else OrynTerracotta
                                )
                            }
                        }
                    }

                    "call_invite" -> {
                        Text(message.text, style = MaterialTheme.typography.bodyMedium, color = if (isMine) OrynCream else OrynInk)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (!isMine && !isCallAccepted && !isChatClosed) {
                            OrynPrimaryButton(
                                text = "Accept 15-Min Mindful Call",
                                leadingIcon = Icons.Filled.Call,
                                onClick = onAcceptCall,
                                modifier = Modifier.fillMaxWidth().testTag("accept_call_invite_button")
                            )
                        } else if (isCallAccepted) {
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

                    "date_plan" -> {
                        val isAccepted = message.datePlanStatus.equals("accepted", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMine) OrynCream.copy(alpha = 0.14f) else OrynLinen,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isAccepted) "CONFIRMED DATE SPOT" else "PUBLIC DATE PROPOSAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMine) OrynCream else OrynSage
                                    )
                                    Text(
                                        text = VenueCategory.fromKey(message.datePlanVenueCategory).label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMine) OrynCream.copy(alpha = 0.8f) else OrynTerracotta
                                    )
                                }
                                Text(
                                    text = message.datePlanVenueName.ifBlank { "Public Meeting Venue" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isMine) OrynCream else OrynEspresso
                                )
                                if (message.datePlanAddress.isNotBlank()) {
                                    Text(
                                        text = message.datePlanAddress,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isMine) OrynCream.copy(alpha = 0.85f) else OrynUmber
                                    )
                                }
                                if (message.datePlanTimeLabel.isNotBlank()) {
                                    Text(
                                        text = "Time: ${message.datePlanTimeLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isMine) OrynCream else OrynEspresso
                                    )
                                }
                            }
                        }
                        if (message.text.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) OrynCream else OrynInk
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (message.datePlanLat != 0.0 || message.datePlanLon != 0.0) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isMine) OrynCream else OrynTerracottaSoft,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val label = listOf(message.datePlanVenueName, message.datePlanAddress)
                                                .filter { it.isNotBlank() }
                                                .joinToString(", ")
                                            val uri = Uri.parse(
                                                "geo:${message.datePlanLat},${message.datePlanLon}?q=${Uri.encode(label)}"
                                            )
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.Directions, contentDescription = null, tint = OrynEspresso, modifier = Modifier.size(14.dp))
                                        Text("Directions", style = MaterialTheme.typography.labelSmall, color = OrynEspresso)
                                    }
                                }
                            }
                            if (!isMine && !isAccepted && !isChatClosed) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = OrynSage,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onAcceptDatePlan)
                                ) {
                                    Text(
                                        text = "Accept Date",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OrynCream,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = OrynLinen,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onSuggestAnotherSpot)
                                ) {
                                    Text(
                                        text = "Suggest Spot",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OrynEspresso,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PartnerProfilePreviewSheet(
    partnerName: String,
    partnerPhoto: String,
    profile: DiscoveryProfile?,
    icebreakerPrompt: String,
    onDismiss: () -> Unit
) {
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                OrynAvatarCircle(name = partnerName, photoUrl = partnerPhoto, sizeDp = 64)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (profile != null) "$partnerName, ${profile.age}" else partnerName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = OrynEspresso
                        )
                        if (profile?.idVerified == true || profile?.phoneVerified == true) {
                            Icon(Icons.Filled.Verified, contentDescription = "Verified member", tint = OrynSage, modifier = Modifier.size(18.dp))
                        }
                    }
                    val subtitle = listOfNotNull(
                        profile?.occupation?.takeIf { it.isNotBlank() },
                        profile?.neighborhoodName?.takeIf { it.isNotBlank() } ?: profile?.cityName?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = OrynUmber)
                    }
                }
            }

            if (profile != null) {
                val faithLabel = profile.faithHierarchyLabel()
                if (faithLabel.isNotBlank()) {
                    OrynTagPill(text = faithLabel, containerColor = OrynLinen)
                }
                if (profile.bio.isNotBlank()) {
                    OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("ABOUT $partnerName".uppercase(), style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                            Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = OrynInk)
                        }
                    }
                }
                if (profile.promptQuestion.isNotBlank() && profile.promptAnswer.isNotBlank()) {
                    OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(profile.promptQuestion.uppercase(), style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                            Text(profile.promptAnswer, style = MaterialTheme.typography.bodyMedium, color = OrynEspresso)
                        }
                    }
                }
                if (profile.lifestyleTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profile.lifestyleTags.take(6).forEach { tag ->
                            OrynTagPill(text = tag, containerColor = OrynAlabaster)
                        }
                    }
                }
            } else if (icebreakerPrompt.isNotBlank()) {
                OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("SHARED ICEBREAKER", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                        Text(icebreakerPrompt, style = MaterialTheme.typography.bodyMedium, color = OrynEspresso)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InChatDatePlanSheet(
    partnerName: String,
    venues: List<DateVenue>,
    onProposeVenue: (DateVenue, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedVenue by remember(venues) { mutableStateOf(venues.firstOrNull()) }
    var selectedTime by remember { mutableStateOf("Sat 4:00 PM") }
    var noteDraft by remember { mutableStateOf("") }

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
            Text("Plan Safe Date with $partnerName", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)
            Text(
                text = "Pick a verified public cafe, park, or cultural venue to share inside chat.",
                style = MaterialTheme.typography.bodySmall,
                color = OrynUmber
            )

            Text("SUGGESTED TIME", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Sat 4:00 PM", "Sun 11:00 AM", "Thu 6:30 PM", "Next Weekend").forEach { slot ->
                    OrynSelectableChip(
                        label = slot,
                        selected = selectedTime == slot,
                        onClick = { selectedTime = slot }
                    )
                }
            }

            if (venues.isEmpty()) {
                Text("Loading nearby public date venues...", style = MaterialTheme.typography.bodyMedium, color = OrynUmber)
            } else {
                venues.take(6).forEach { venue ->
                    val active = selectedVenue?.id == venue.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) OrynLinen else OrynAlabaster,
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) OrynEspresso else OrynOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedVenue = venue }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = OrynTerracotta)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(venue.name, style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                                Text(
                                    text = "${venue.category.label} • ${venue.address}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynUmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (active) {
                                Icon(Icons.Filled.Place, contentDescription = null, tint = OrynEspresso)
                            }
                        }
                    }
                }
            }

            OrynInputField(
                label = "Optional Note",
                value = noteDraft,
                onValueChange = { noteDraft = it.take(240) },
                placeholder = "Looking forward to meeting somewhere calm...",
                singleLine = false
            )

            val chosen = selectedVenue
            OrynPrimaryButton(
                text = "Send Date Proposal",
                enabled = chosen != null,
                onClick = {
                    if (chosen != null) {
                        onProposeVenue(chosen, selectedTime, noteDraft)
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("in_chat_send_date_proposal_button")
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
