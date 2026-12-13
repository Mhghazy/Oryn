package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.speech.OrynSpeechToTextManager
import com.example.data.speech.OrynTextToSpeechManager
import com.example.domain.ai.AiChatMessage
import com.example.domain.ai.SpeechLanguageMode
import com.example.domain.ai.VoiceModeState
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UiState
import com.example.domain.model.UserAccount
import com.example.ui.components.AiMemoryPrivacySheet
import com.example.ui.components.AiRecommendationCard
import com.example.ui.components.AiVoiceConversationBanner
import com.example.ui.components.MessageVoicePlaybackBar
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.PendingPreferenceProposalCard
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSurfacePure
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.OrynViewModel

private data class AiStarterPrompt(
    val label: String,
    val prompt: String
)

private val ORYN_AI_STARTER_PROMPTS = listOf(
    AiStarterPrompt(
        label = "Values & Marriage Intention",
        prompt = "I want someone religious and balanced, who respects family values and is seeking serious marriage."
    ),
    AiStarterPrompt(
        label = "عربي / مصري",
        prompt = "أبحث عن شريك حياة جاد للزواج، متدين بشكل متوازن ويحترم الأسرة والاستقرار."
    ),
    AiStarterPrompt(
        label = "Suggest Matches",
        prompt = "Recommend my top compatible ORYN marriage matches and explain why our faith, location, and goals align."
    ),
    AiStarterPrompt(
        label = "Refine Preferences",
        prompt = "I prefer non-smoking partners seeking marriage soon who speak Arabic or English."
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiMatchmakerScreen(
    viewModel: OrynViewModel,
    account: UserAccount,
    myProfile: DiscoveryProfile,
    onOpenMatchChat: (String) -> Unit,
    onClose: () -> Unit = {}
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val memory by viewModel.aiProfileMemory.collectAsStateWithLifecycle()
    val messages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val inferenceState by viewModel.aiInferenceState.collectAsStateWithLifecycle()
    val streamingReply by viewModel.aiStreamingReply.collectAsStateWithLifecycle()
    val voiceModeActive by viewModel.voiceConversationActive.collectAsStateWithLifecycle()
    val voiceModeState by viewModel.voiceModeState.collectAsStateWithLifecycle()
    val editableTranscript by viewModel.voiceEditableTranscript.collectAsStateWithLifecycle()
    val discoverState by viewModel.discoverBundleState.collectAsStateWithLifecycle()
    val likesState by viewModel.likesState.collectAsStateWithLifecycle()

    val sttManager = remember(context) { OrynSpeechToTextManager(context) }
    val ttsManager = remember(context) { OrynTextToSpeechManager(context) }
    val sttUiState by sttManager.state.collectAsStateWithLifecycle()
    val ttsUiState by ttsManager.state.collectAsStateWithLifecycle()

    DisposableEffect(sttManager, ttsManager) {
        onDispose {
            sttManager.destroy()
            ttsManager.shutdown()
        }
    }

    var composerText by remember { mutableStateOf("") }
    var showMemorySheet by remember { mutableStateOf(false) }
    var showMicRationaleDialog by remember { mutableStateOf(false) }
    var micPermissionError by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val languageMode = SpeechLanguageMode.fromTag(memory.preferredAgentLanguage)
    val isProcessing = inferenceState is UiState.Loading

    val speakAssistantReply: (AiChatMessage) -> Unit = { msg ->
        viewModel.setVoiceModeState(VoiceModeState.SPEAKING)
        ttsManager.speak(
            messageId = msg.id,
            text = msg.text,
            languageHint = msg.detectedLanguage,
            onCompleted = {
                if (viewModel.voiceModeState.value == VoiceModeState.SPEAKING) {
                    viewModel.setVoiceModeState(VoiceModeState.IDLE)
                }
            }
        )
    }

    val startVoiceCapture: () -> Unit = {
        micPermissionError = null
        // Interrupt TTS playback immediately if AI is currently speaking
        if (ttsUiState.isSpeaking || ttsUiState.isPaused) {
            ttsManager.stop()
        }
        viewModel.setVoiceModeState(VoiceModeState.LISTENING)
        sttManager.startListening(
            languageMode = languageMode,
            onFinalResult = { recognized ->
                if (voiceModeActive) {
                    // Populate editable transcript & send directly in live Voice Conversation Mode
                    viewModel.updateVoiceEditableTranscript(recognized)
                    viewModel.sendAiMatchmakerMessage(recognized, onAutoSpeakReply = speakAssistantReply)
                } else {
                    // Populate composer so user can inspect/edit before sending
                    composerText = if (composerText.isBlank()) recognized else "$composerText $recognized"
                    viewModel.setVoiceModeState(VoiceModeState.IDLE)
                }
            },
            onError = { errMsg ->
                micPermissionError = errMsg
                viewModel.setVoiceModeState(if (voiceModeActive) VoiceModeState.ERROR else VoiceModeState.IDLE)
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            micPermissionError = "Microphone permission denied. You can continue typing or enable Mic access in Settings."
            viewModel.setVoiceModeState(VoiceModeState.IDLE)
        }
    }

    val requestMicOrToggleListen: () -> Unit = {
        if (sttUiState.isListening) {
            sttManager.stopListening()
            viewModel.setVoiceModeState(VoiceModeState.IDLE)
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                startVoiceCapture()
            } else {
                showMicRationaleDialog = true
            }
        }
    }

    LaunchedEffect(messages.size, streamingReply) {
        if (messages.isNotEmpty() || streamingReply.isNotBlank()) {
            val lastIdx = (messages.size + if (streamingReply.isNotBlank()) 0 else -1).coerceAtLeast(0)
            listState.animateScrollToItem(lastIdx)
        }
    }

    val connectedByPartner = (discoverState as? UiState.Success)?.data?.connectedMatchIdByPartner.orEmpty()
    val pendingSentUids = (likesState as? UiState.Success)?.data
        ?.filter { it.fromUid == account.userId && it.status == "pending" }
        ?.map { it.toUid }
        ?.toSet()
        .orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
    ) {
        // Editorial Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_matchmaker_close_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back from AI Matchmaker",
                        tint = OrynEspresso
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_matchmaker_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = OrynEspresso
                    )
                    Text(
                        text = stringResource(R.string.ai_matchmaker_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (voiceModeActive) OrynEspresso else OrynLinen,
                    border = BorderStroke(1.dp, if (voiceModeActive) OrynEspresso else OrynOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = !voiceModeActive
                            viewModel.setVoiceConversationActive(next)
                            if (next) {
                                requestMicOrToggleListen()
                            } else {
                                sttManager.cancel()
                                ttsManager.stop()
                            }
                        }
                        .testTag("ai_voice_mode_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "Toggle Voice Conversation Mode",
                            tint = if (voiceModeActive) OrynCream else OrynEspresso,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (voiceModeActive) "Voice On" else "Voice",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (voiceModeActive) OrynCream else OrynEspresso
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OrynLinen,
                    border = BorderStroke(1.dp, OrynOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showMemorySheet = true }
                        .testTag("ai_memory_sheet_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = "Open AI Preference Memory and Privacy",
                            tint = OrynEspresso,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = memory.summaryCount().takeIf { it > 0 }?.toString() ?: "Memory",
                            style = MaterialTheme.typography.labelMedium,
                            color = OrynEspresso
                        )
                    }
                }
            }
        }

        if (voiceModeActive) {
            AiVoiceConversationBanner(
                voiceModeState = voiceModeState,
                languageMode = languageMode,
                rmsDb = sttUiState.rmsDb,
                partialTranscript = sttUiState.partialText.ifBlank { editableTranscript },
                onLanguageSelected = { mode ->
                    viewModel.updateAiMemoryPreferences(memory.copy(preferredAgentLanguage = mode.localeTag))
                },
                onMicTap = requestMicOrToggleListen,
                onCloseVoiceMode = {
                    sttManager.cancel()
                    ttsManager.stop()
                    viewModel.setVoiceConversationActive(false)
                }
            )
        }

        val currentMicErr = micPermissionError ?: sttUiState.errorMessage ?: ttsUiState.errorMessage
        if (!currentMicErr.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OrynCrimsonSoft,
                border = BorderStroke(1.dp, OrynCrimson.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = currentMicErr,
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynCrimson,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            micPermissionError = null
                            sttManager.clearError()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss speech notice", tint = OrynCrimson)
                    }
                }
            }
        }

        if (inferenceState is UiState.Error) {
            val errorMsg = (inferenceState as UiState.Error).message
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OrynCrimsonSoft,
                border = BorderStroke(1.dp, OrynCrimson.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("ai_error_banner")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = OrynCrimson)
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynCrimson,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { viewModel.clearAiError() }) {
                            Text("Dismiss", color = OrynUmber)
                        }
                        Button(
                            onClick = { viewModel.retryLastAiPrompt(onAutoSpeakReply = speakAssistantReply) },
                            colors = ButtonDefaults.buttonColors(containerColor = OrynCrimson, contentColor = OrynCream),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("ai_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        }

        // Conversation List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && !isProcessing) {
                item(key = "welcome_card") {
                    OrynEditorialCard(
                        containerColor = OrynAlabaster,
                        borderColor = OrynOutline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_welcome_empty_state")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = OrynTerracottaSoft,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = OrynEspresso)
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Salaam ${myProfile.displayName.ifBlank { "Friend" }}, I'm your ORYN Matchmaker",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OrynInk
                                    )
                                    Text(
                                        text = "Speak or write in English, Arabic, or Egyptian Arabic.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OrynUmber
                                    )
                                }
                            }
                            Text(
                                text = "Tell me about your values, lifestyle, boundaries, or ask me to find compatible partners from ORYN's verified community.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrynUmber
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ORYN_AI_STARTER_PROMPTS.forEachIndexed { idx, starter ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = OrynLinen,
                                        border = BorderStroke(1.dp, OrynOutline),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                viewModel.sendAiMatchmakerMessage(
                                                    starter.prompt,
                                                    onAutoSpeakReply = speakAssistantReply
                                                )
                                            }
                                            .testTag("ai_starter_chip_$idx")
                                    ) {
                                        Text(
                                            text = starter.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = OrynEspresso,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                AiChatMessageItem(
                    message = msg,
                    ttsState = ttsUiState,
                    connectedByPartner = connectedByPartner,
                    pendingSentUids = pendingSentUids,
                    onPlayTts = {
                        viewModel.setVoiceModeState(VoiceModeState.SPEAKING)
                        ttsManager.speak(
                            messageId = msg.id,
                            text = msg.text,
                            languageHint = msg.detectedLanguage,
                            onCompleted = {
                                if (viewModel.voiceModeState.value == VoiceModeState.SPEAKING) {
                                    viewModel.setVoiceModeState(VoiceModeState.IDLE)
                                }
                            }
                        )
                    },
                    onPauseResumeTts = { ttsManager.pauseOrResume() },
                    onStopTts = {
                        ttsManager.stop()
                        if (voiceModeState == VoiceModeState.SPEAKING) {
                            viewModel.setVoiceModeState(VoiceModeState.IDLE)
                        }
                    },
                    onSpeechRateChange = { ttsManager.setSpeechRate(it) },
                    onApproveUpdate = { viewModel.approvePreferenceProposal(msg.id) },
                    onDismissUpdate = { viewModel.dismissPreferenceProposal(msg.id) },
                    onConnectCandidate = { rec ->
                        viewModel.connectFromAiRecommendation(
                            myProfile = myProfile,
                            targetProfile = rec.profile,
                            openingNote = rec.aiExplanation
                        )
                    },
                    onOpenMatchChat = onOpenMatchChat,
                    onUseClarificationSuggestion = { q -> composerText = q }
                )
            }

            if (isProcessing) {
                item(key = "streaming_assistant_bubble") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        Surface(
                            shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp),
                            color = OrynAlabaster,
                            border = BorderStroke(1.dp, OrynOutline),
                            modifier = Modifier
                                .widthIn(max = 340.dp)
                                .testTag("ai_streaming_bubble")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = OrynEspresso
                                    )
                                    Text(
                                        text = if (streamingReply.isBlank()) "Thinking carefully..." else "ORYN Matchmaker",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OrynTerracotta
                                    )
                                }
                                if (streamingReply.isNotBlank()) {
                                    Text(
                                        text = streamingReply,
                                        style = MaterialTheme.typography.bodyMedium.merge(
                                            TextStyle(textDirection = TextDirection.Content)
                                        ),
                                        color = OrynInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer Bar
        HorizontalDivider(color = OrynOutline)
        Surface(color = OrynAlabaster, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (sttUiState.isListening && sttUiState.partialText.isNotBlank()) {
                    Text(
                        text = "Heard: ${sttUiState.partialText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = requestMicOrToggleListen,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(if (sttUiState.isListening) OrynCrimsonSoft else OrynLinen)
                            .border(1.dp, if (sttUiState.isListening) OrynCrimson else OrynOutline, CircleShape)
                            .testTag("ai_composer_mic_button")
                    ) {
                        Icon(
                            imageVector = if (sttUiState.isListening) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = if (sttUiState.isListening) "Stop voice recording" else "Speak preference or question",
                            tint = if (sttUiState.isListening) OrynCrimson else OrynEspresso
                        )
                    }

                    OutlinedTextField(
                        value = composerText,
                        onValueChange = { composerText = it },
                        placeholder = {
                            Text(
                                text = "Describe your ideal partner or ask in عربي / English...",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynMutedTaupe,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodyMedium.merge(
                            TextStyle(textDirection = TextDirection.Content)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OrynEspresso,
                            unfocusedBorderColor = OrynOutline,
                            focusedContainerColor = OrynSurfacePure,
                            unfocusedContainerColor = OrynSurfacePure
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_composer_input")
                    )

                    IconButton(
                        enabled = composerText.isNotBlank() && !isProcessing,
                        onClick = {
                            val toSend = composerText
                            composerText = ""
                            viewModel.sendAiMatchmakerMessage(toSend, onAutoSpeakReply = speakAssistantReply)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(
                                if (composerText.isNotBlank() && !isProcessing) OrynEspresso else OrynLinen
                            )
                            .testTag("ai_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message to AI Matchmaker",
                            tint = if (composerText.isNotBlank() && !isProcessing) OrynCream else OrynMutedTaupe
                        )
                    }
                }
            }
        }
    }

    if (showMemorySheet) {
        AiMemoryPrivacySheet(
            memory = memory,
            onUpdateMemory = { viewModel.updateAiMemoryPreferences(it) },
            onClearMemoryOnly = { viewModel.clearAiMemoryOnly() },
            onResetConversation = {
                ttsManager.stop()
                viewModel.resetAiConversation()
                showMemorySheet = false
            },
            onDismiss = { showMemorySheet = false }
        )
    }

    if (showMicRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showMicRationaleDialog = false },
            containerColor = OrynCream,
            title = {
                Text("Voice Input Permission", style = MaterialTheme.typography.headlineSmall, color = OrynInk)
            },
            text = {
                Text(
                    text = stringResource(R.string.ai_mic_permission_rationale),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynUmber
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMicRationaleDialog = false
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OrynEspresso, contentColor = OrynCream),
                    modifier = Modifier.testTag("ai_grant_mic_dialog_button")
                ) {
                    Text("Allow Microphone")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showMicRationaleDialog = false },
                    modifier = Modifier.testTag("ai_deny_mic_dialog_button")
                ) {
                    Text("Type Instead", color = OrynUmber)
                }
            }
        )
    }
}

@Composable
private fun AiChatMessageItem(
    message: AiChatMessage,
    ttsState: com.example.data.speech.TtsPlaybackState,
    connectedByPartner: Map<String, String>,
    pendingSentUids: Set<String>,
    onPlayTts: () -> Unit,
    onPauseResumeTts: () -> Unit,
    onStopTts: () -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onApproveUpdate: () -> Unit,
    onDismissUpdate: () -> Unit,
    onConnectCandidate: (com.example.domain.ai.AiMatchRecommendation) -> Unit,
    onOpenMatchChat: (String) -> Unit,
    onUseClarificationSuggestion: (String) -> Unit
) {
    if (message.isUser) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
                shape = RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp),
                color = OrynEspresso,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .testTag("ai_user_bubble_${message.id}")
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium.merge(
                        TextStyle(textDirection = TextDirection.Content)
                    ),
                    color = OrynCream,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Surface(
                shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp),
                color = OrynAlabaster,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .testTag("ai_assistant_bubble_${message.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium.merge(
                            TextStyle(textDirection = TextDirection.Content)
                        ),
                        color = OrynInk
                    )

                    if (message.clarifyingQuestion.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OrynTerracottaSoft,
                            border = BorderStroke(1.dp, OrynOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onUseClarificationSuggestion(message.clarifyingQuestion) }
                        ) {
                            Text(
                                text = "Follow-up: ${message.clarifyingQuestion}",
                                style = MaterialTheme.typography.bodySmall.merge(
                                    TextStyle(textDirection = TextDirection.Content)
                                ),
                                color = OrynEspresso,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    MessageVoicePlaybackBar(
                        messageId = message.id,
                        containsSensitiveInsight = message.containsSensitiveInsight,
                        ttsState = ttsState,
                        onPlay = onPlayTts,
                        onPauseResume = onPauseResumeTts,
                        onStop = onStopTts,
                        onRateChange = onSpeechRateChange
                    )

                    val pending = message.pendingUpdate
                    if (pending != null || message.pendingApprovalSummary.isNotBlank()) {
                        PendingPreferenceProposalCard(
                            summary = message.pendingApprovalSummary,
                            update = pending ?: com.example.domain.ai.ExtractedPreferenceUpdate(),
                            applied = message.pendingApplied || pending == null,
                            onApprove = onApproveUpdate,
                            onDismiss = onDismissUpdate
                        )
                    }
                }
            }
        }

        message.recommendedCards.forEach { rec ->
            AiRecommendationCard(
                recommendation = rec,
                connectedMatchId = connectedByPartner[rec.profile.userId],
                isPendingSent = rec.profile.userId in pendingSentUids,
                onConnectClick = { onConnectCandidate(rec) },
                onOpenChatClick = onOpenMatchChat
            )
        }
    }
}
