package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.speech.TtsPlaybackState
import com.example.domain.ai.AiMatchRecommendation
import com.example.domain.ai.AiProfileMemory
import com.example.domain.ai.ExtractedPreferenceUpdate
import com.example.domain.ai.SpeechLanguageMode
import com.example.domain.ai.VoiceModeState
import com.example.domain.ai.WeightedPreferenceTrait
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynAmber
import com.example.ui.theme.OrynAmberSoft
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynOutlineStrong
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynSurfacePure
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiRecommendationCard(
    recommendation: AiMatchRecommendation,
    connectedMatchId: String?,
    isPendingSent: Boolean,
    onConnectClick: () -> Unit,
    onOpenChatClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = recommendation.profile
    val scoreColor = if (recommendation.scorePercent >= 78) OrynSage else OrynTerracotta
    val scoreBg = if (recommendation.scorePercent >= 78) OrynSageSoft else OrynTerracottaSoft

    OrynEditorialCard(
        containerColor = OrynSurfacePure,
        borderColor = OrynOutline,
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_recommendation_card_${profile.userId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OrynAvatarCircle(
                    name = profile.displayName,
                    photoUrl = profile.photoUrl,
                    sizeDp = 56
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${profile.displayName}, ${profile.age}",
                            style = MaterialTheme.typography.titleMedium,
                            color = OrynInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile.idVerified || profile.photoVerified) {
                            OrynVerifiedBadge(label = "Verified")
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = OrynUmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${profile.cityName} • ${recommendation.distanceKm} km away",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scoreBg,
                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "${recommendation.scorePercent}% Match",
                        style = MaterialTheme.typography.labelMedium,
                        color = scoreColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (profile.faithHierarchyLabel().isNotBlank()) {
                    OrynTagPill(text = profile.faithHierarchyLabel())
                }
                val intention = profile.marriageIntention.ifBlank { profile.datingIntentions }
                if (intention.isNotBlank()) {
                    OrynTagPill(text = intention, containerColor = OrynTerracottaSoft, contentColor = OrynEspresso)
                }
                if (profile.practiceLevel.isNotBlank()) {
                    OrynTagPill(text = profile.practiceLevel)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OrynLinen,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = OrynTerracotta,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(top = 2.dp)
                    )
                    Text(
                        text = recommendation.aiExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynInk
                    )
                }
            }

            when {
                !connectedMatchId.isNullOrBlank() -> {
                    OrynOutlinedButton(
                        text = "Connected • Open Chat",
                        leadingIcon = Icons.Outlined.ChatBubbleOutline,
                        onClick = { onOpenChatClick(connectedMatchId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_open_chat_${profile.userId}")
                    )
                }
                isPendingSent -> {
                    OrynOutlinedButton(
                        text = "Invitation Sent",
                        leadingIcon = Icons.Filled.Check,
                        enabled = false,
                        onClick = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_pending_${profile.userId}")
                    )
                }
                else -> {
                    OrynPrimaryButton(
                        text = "Connect with Intention",
                        leadingIcon = Icons.Filled.Favorite,
                        onClick = onConnectClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_connect_${profile.userId}")
                    )
                }
            }
        }
    }
}

@Composable
fun PendingPreferenceProposalCard(
    summary: String,
    update: ExtractedPreferenceUpdate,
    applied: Boolean,
    onApprove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (applied) OrynSageSoft else OrynAmberSoft,
        border = BorderStroke(1.dp, if (applied) OrynSage.copy(alpha = 0.35f) else OrynAmber.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (applied) Icons.Filled.Check else Icons.Filled.Psychology,
                    contentDescription = null,
                    tint = if (applied) OrynSage else OrynAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (applied) "Preference update reviewed" else "Suggested Matchmaking Refinement",
                    style = MaterialTheme.typography.labelLarge,
                    color = OrynInk
                )
            }
            Text(
                text = summary.ifBlank { update.humanSummary() }.ifBlank { "Updated matchmaking insights extracted." },
                style = MaterialTheme.typography.bodySmall,
                color = OrynUmber
            )
            if (!applied) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OrynOutlineStrong),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("ai_dismiss_proposal_button")
                    ) {
                        Text("Keep As Is", color = OrynUmber, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OrynEspresso, contentColor = OrynCream),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("ai_approve_proposal_button")
                    ) {
                        Text("Apply Preferences", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun MessageVoicePlaybackBar(
    messageId: String,
    containsSensitiveInsight: Boolean,
    ttsState: TtsPlaybackState,
    onPlay: () -> Unit,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    onRateChange: (Float) -> Unit
) {
    val isThisActive = ttsState.activeMessageId == messageId
    val isSpeakingThis = isThisActive && ttsState.isSpeaking
    val isPausedThis = isThisActive && ttsState.isPaused

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (containsSensitiveInsight) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = "Sensitive insight protected from auto-playback",
                    tint = OrynAmber,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Personal insight • Tap Listen to play aloud",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynAmber
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isThisActive) OrynTerracottaSoft else OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (isSpeakingThis || isPausedThis) onPauseResume() else onPlay()
                    }
                    .testTag("ai_tts_toggle_$messageId")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isSpeakingThis -> Icons.Filled.Pause
                            isPausedThis -> Icons.Filled.PlayArrow
                            else -> Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = when {
                            isSpeakingThis -> "Pause voice reply"
                            isPausedThis -> "Resume voice reply"
                            else -> "Listen to voice reply"
                        },
                        tint = OrynEspresso,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            isSpeakingThis -> "Pause"
                            isPausedThis -> "Resume"
                            else -> "Listen"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynEspresso
                    )
                }
            }

            if (isThisActive) {
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_tts_stop_$messageId")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = "Stop voice playback",
                        tint = OrynCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(0.85f to "0.85x", 1.0f to "1x", 1.25f to "1.25x").forEach { (rate, label) ->
                    val activeRate = kotlin.math.abs(ttsState.speechRate - rate) < 0.05f
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeRate) OrynEspresso else OrynAlabaster,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onRateChange(rate) }
                            .testTag("ai_tts_rate_${label}_$messageId")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeRate) OrynCream else OrynUmber
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiVoiceConversationBanner(
    voiceModeState: VoiceModeState,
    languageMode: SpeechLanguageMode,
    rmsDb: Float,
    partialTranscript: String,
    onLanguageSelected: (SpeechLanguageMode) -> Unit,
    onMicTap: () -> Unit,
    onCloseVoiceMode: () -> Unit
) {
    val animatedLevel by animateFloatAsState(
        targetValue = (rmsDb / 12f).coerceIn(0.08f, 1f),
        animationSpec = spring(),
        label = "voice_rms_level"
    )
    val statusLabel = when (voiceModeState) {
        VoiceModeState.IDLE -> "Voice Conversation Ready • Tap Mic"
        VoiceModeState.LISTENING -> "Listening in ${languageMode.displayLabel}..."
        VoiceModeState.PROCESSING -> "Understanding & matching..."
        VoiceModeState.SPEAKING -> "Speaking • Tap Mic anytime to interrupt"
        VoiceModeState.ERROR -> "Voice hiccup • Tap Mic to retry"
    }

    OrynEditorialCard(
        containerColor = OrynLinen,
        borderColor = OrynOutlineStrong,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("ai_voice_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (voiceModeState == VoiceModeState.LISTENING) OrynCrimsonSoft else OrynTerracottaSoft,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onMicTap)
                            .testTag("ai_voice_banner_mic_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (voiceModeState) {
                                    VoiceModeState.LISTENING -> Icons.Filled.MicOff
                                    VoiceModeState.SPEAKING -> Icons.Filled.GraphicEq
                                    else -> Icons.Filled.Mic
                                },
                                contentDescription = statusLabel,
                                tint = if (voiceModeState == VoiceModeState.LISTENING) OrynCrimson else OrynEspresso
                            )
                        }
                    }
                    Column {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = OrynInk
                        )
                        if (partialTranscript.isNotBlank()) {
                            Text(
                                text = partialTranscript,
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynEspresso,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onCloseVoiceMode,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_close_voice_mode_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Exit voice mode",
                        tint = OrynUmber
                    )
                }
            }

            if (voiceModeState == VoiceModeState.LISTENING) {
                LinearProgressIndicator(
                    progress = { animatedLevel },
                    color = OrynTerracotta,
                    trackColor = OrynSand,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SpeechLanguageMode.entries.forEach { mode ->
                    OrynSelectableChip(
                        label = mode.displayLabel,
                        selected = languageMode == mode,
                        onClick = { onLanguageSelected(mode) },
                        modifier = Modifier.testTag("ai_lang_chip_${mode.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiMemoryPrivacySheet(
    memory: AiProfileMemory,
    onUpdateMemory: (AiProfileMemory) -> Unit,
    onClearMemoryOnly: () -> Unit,
    onResetConversation: () -> Unit,
    onDismiss: () -> Unit
) {
    var customTraitText by remember { mutableStateOf("") }
    var customTraitType by remember { mutableStateOf("trait") } // trait | dealbreaker | flexible
    val activeLanguage = SpeechLanguageMode.fromTag(memory.preferredAgentLanguage)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Preference Memory & Privacy",
                        style = MaterialTheme.typography.headlineSmall,
                        color = OrynInk
                    )
                    Text(
                        text = "You control what ORYN's AI Matchmaker remembers. Raw voice audio is never stored.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_memory_sheet_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close memory settings", tint = OrynUmber)
                }
            }

            OrynEditorialCard(containerColor = OrynAlabaster, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Save Approved Memory", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                            Text(
                                "Persist approved preferences privately in your ORYN account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber
                            )
                        }
                        Switch(
                            checked = memory.memoryConsentEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateMemory(memory.copy(memoryConsentEnabled = enabled))
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso),
                            modifier = Modifier.testTag("ai_memory_consent_switch")
                        )
                    }
                    HorizontalDivider(color = OrynOutline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Read Matchmaker Replies", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                            Text(
                                "Sensitive insights still wait for your manual tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber
                            )
                        }
                        Switch(
                            checked = memory.voiceAutoPlayEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateMemory(memory.copy(voiceAutoPlayEnabled = enabled))
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso),
                            modifier = Modifier.testTag("ai_voice_autoplay_switch")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Voice & Recognition Language", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeechLanguageMode.entries.forEach { mode ->
                        OrynSelectableChip(
                            label = mode.displayLabel,
                            selected = activeLanguage == mode,
                            onClick = {
                                onUpdateMemory(memory.copy(preferredAgentLanguage = mode.localeTag))
                            },
                            modifier = Modifier.testTag("sheet_lang_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            OrynEditorialCard(containerColor = OrynAlabaster, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Add Preference or Deal-Breaker", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "trait" to "Preferred Trait",
                            "dealbreaker" to "Deal-Breaker",
                            "flexible" to "Flexible Wish"
                        ).forEach { (key, label) ->
                            OrynSelectableChip(
                                label = label,
                                selected = customTraitType == key,
                                onClick = { customTraitType = key },
                                modifier = Modifier.testTag("sheet_add_type_$key")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customTraitText,
                            onValueChange = { customTraitText = it },
                            placeholder = { Text("e.g., Values family dinners / غير مدخن") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = OrynEspresso,
                                unfocusedBorderColor = OrynOutline,
                                focusedContainerColor = OrynSurfacePure,
                                unfocusedContainerColor = OrynSurfacePure
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_memory_custom_input")
                        )
                        Button(
                            onClick = {
                                val clean = customTraitText.trim()
                                if (clean.isNotEmpty()) {
                                    val updated = when (customTraitType) {
                                        "dealbreaker" -> memory.copy(dealBreakers = (memory.dealBreakers + clean).distinct())
                                        "flexible" -> memory.copy(flexiblePreferences = (memory.flexiblePreferences + clean).distinct())
                                        else -> memory.copy(preferredPartnerTraits = (memory.preferredPartnerTraits + clean).distinct())
                                    }
                                    onUpdateMemory(updated)
                                    customTraitText = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OrynEspresso, contentColor = OrynCream),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ai_memory_add_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add preference")
                        }
                    }
                }
            }

            if (memory.hasAnyStoredPreferences()) {
                MemoryTagSection(
                    title = "Religious & Values Preferences",
                    items = memory.religiousPreferences,
                    onRemove = { item -> onUpdateMemory(memory.copy(religiousPreferences = memory.religiousPreferences - item)) }
                )
                MemoryTagSection(
                    title = "Relationship Goals",
                    items = memory.relationshipGoals,
                    onRemove = { item -> onUpdateMemory(memory.copy(relationshipGoals = memory.relationshipGoals - item)) }
                )
                MemoryTagSection(
                    title = "Preferred Partner Traits",
                    items = memory.preferredPartnerTraits,
                    onRemove = { item -> onUpdateMemory(memory.copy(preferredPartnerTraits = memory.preferredPartnerTraits - item)) }
                )
                MemoryTagSection(
                    title = "Personality & Communication",
                    items = memory.personalityPreferences,
                    onRemove = { item -> onUpdateMemory(memory.copy(personalityPreferences = memory.personalityPreferences - item)) }
                )
                MemoryTagSection(
                    title = "Lifestyle & Languages",
                    items = (memory.lifestylePreferences + memory.languagePreferences).distinct(),
                    onRemove = { item ->
                        onUpdateMemory(
                            memory.copy(
                                lifestylePreferences = memory.lifestylePreferences - item,
                                languagePreferences = memory.languagePreferences - item
                            )
                        )
                    }
                )
                MemoryTagSection(
                    title = "Strict Deal-Breakers",
                    items = memory.dealBreakers,
                    containerColor = OrynCrimsonSoft,
                    contentColor = OrynCrimson,
                    onRemove = { item -> onUpdateMemory(memory.copy(dealBreakers = memory.dealBreakers - item)) }
                )
                MemoryTagSection(
                    title = "Flexible Preferences",
                    items = memory.flexiblePreferences,
                    onRemove = { item -> onUpdateMemory(memory.copy(flexiblePreferences = memory.flexiblePreferences - item)) }
                )

                if (memory.structuredTraits.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Weighted Priorities", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            memory.structuredTraits.forEach { (key, trait: WeightedPreferenceTrait) ->
                                RemovableMemoryChip(
                                    label = "${key.replace('_', ' ')}: ${trait.preference} (${trait.normalizedImportance()})",
                                    onRemove = {
                                        onUpdateMemory(
                                            memory.copy(structuredTraits = memory.structuredTraits - key)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No conversational preferences saved yet. Chat or speak with ORYN AI Matchmaker and approve any insight you'd like remembered.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            HorizontalDivider(color = OrynOutline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onClearMemoryOnly,
                    border = BorderStroke(1.dp, OrynCrimson.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("ai_clear_memory_button")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = OrynCrimson, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Memory", color = OrynCrimson, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onResetConversation,
                    border = BorderStroke(1.dp, OrynOutlineStrong),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("ai_reset_conversation_button")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = OrynEspresso, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Chat", color = OrynEspresso, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryTagSection(
    title: String,
    items: List<String>,
    containerColor: androidx.compose.ui.graphics.Color = OrynLinen,
    contentColor: androidx.compose.ui.graphics.Color = OrynInk,
    onRemove: (String) -> Unit
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = OrynInk)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                RemovableMemoryChip(
                    label = item,
                    containerColor = containerColor,
                    contentColor = contentColor,
                    onRemove = { onRemove(item) }
                )
            }
        }
    }
}

@Composable
private fun RemovableMemoryChip(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color = OrynLinen,
    contentColor: androidx.compose.ui.graphics.Color = OrynInk,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, OrynOutline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onRemove)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove $label",
                tint = contentColor.copy(alpha = 0.7f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
