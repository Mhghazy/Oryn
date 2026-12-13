package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PhotoCamera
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.debug.SyntheticDiscoverBridge
import com.example.domain.CompatibilityEvaluation
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.location.LocationPrivacyEngine
import com.example.domain.matching.MutualMatchStatus
import com.example.domain.model.DemoPersona
import com.example.domain.model.DiscoverViewMode
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.PhotoStorySlot
import com.example.domain.model.UiState
import com.example.ui.components.CandidateDatingPreferencesCard
import com.example.ui.components.DiscoverAllMatchRowCard
import com.example.ui.components.DiscoverVirtualMatchBar
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynTagPill
import com.example.ui.components.OrynVerifiedBadge
import com.example.ui.components.mutualStatusLabel
import com.example.ui.components.resolveOrynImageModel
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
import com.example.ui.viewmodel.DiscoverFeedBundle
import com.example.ui.viewmodel.OrynViewModel
import com.example.ui.viewmodel.VirtualDiscoverPerspective
import com.oryn.app.core.util.Haversine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class NoteReplyContext(
    val target: DiscoveryProfile,
    val interactionType: String,
    val promptQuestion: String = "",
    val photoCaption: String = ""
)

@Composable
fun DiscoverScreen(
    viewModel: OrynViewModel,
    onOpenPreferences: () -> Unit,
    onOpenMatchChat: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val state by viewModel.discoverBundleState.collectAsStateWithLifecycle()
    val discoverHistory by viewModel.discoverHistory.collectAsStateWithLifecycle()
    val isSyncingFakePool by viewModel.isSyncingFakePool.collectAsStateWithLifecycle()

    var replyContext by remember { mutableStateOf<NoteReplyContext?>(null) }
    var noteDraft by remember { mutableStateOf("") }
    var viewMode by remember {
        mutableStateOf(
            if (viewModel.isLocalSession && BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE) {
                DiscoverViewMode.LIST
            } else {
                DiscoverViewMode.LIST
            }
        )
    }
    var selectedCandidateId by remember { mutableStateOf<String?>(null) }
    var quickListPhotoViewerProfile by remember { mutableStateOf<DiscoveryProfile?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
    ) {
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
                    text = "MARRIAGE INTRODUCTIONS • SERIOUS INTENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynTerracotta
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (discoverHistory.isNotEmpty() && state is UiState.Success) {
                    val activeBundle = (state as UiState.Success<DiscoverFeedBundle>).data
                    IconButton(
                        onClick = {
                            viewModel.returnToLastProfile(activeBundle.account.passedUids) { restoredId ->
                                selectedCandidateId = restoredId
                                viewMode = DiscoverViewMode.DECK
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("discover_header_back_last_profile_button")
                            .background(OrynLinen, RoundedCornerShape(16.dp))
                            .border(1.dp, OrynOutline, RoundedCornerShape(16.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Return to last profile",
                            tint = OrynEspresso
                        )
                    }
                }
                IconButton(
                    onClick = onOpenPreferences,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("discover_preferences_button")
                        .background(OrynLinen, RoundedCornerShape(16.dp))
                        .border(1.dp, OrynOutline, RoundedCornerShape(16.dp))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "Discovery and Privacy Halo filters",
                        tint = OrynEspresso
                    )
                }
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
                                text = "Unable to load introductions",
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
                val isDebugVirtualBarVisible =
                    viewModel.isLocalSession && BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE
                val candidate = remember(bundle.candidates, selectedCandidateId) {
                    bundle.candidates.firstOrNull { it.userId == selectedCandidateId }
                        ?: bundle.candidates.firstOrNull()
                }
                val isPreviewingOtherVirtual =
                    bundle.perspective != VirtualDiscoverPerspective.ACTIVE_PROFILE

                DiscoverVirtualMatchBar(
                    bundle = bundle,
                    viewMode = viewMode,
                    showDebugControls = isDebugVirtualBarVisible,
                    isSyncingFakePool = isSyncingFakePool,
                    onSelectViewMode = { nextMode ->
                        viewMode = nextMode
                        if (nextMode != DiscoverViewMode.DECK) selectedCandidateId = null
                    },
                    onSelectPerspective = { perspective ->
                        selectedCandidateId = null
                        viewModel.selectVirtualPerspective(perspective)
                    },
                    onToggleSyntheticPool = { enabled ->
                        selectedCandidateId = null
                        viewModel.setIncludeSyntheticPool(enabled)
                    },
                    onToggleWorldwide = { enabled ->
                        viewModel.setWorldwideDiscoveryOverride(enabled)
                    },
                    onSyncFakePoolToFirestore = {
                        viewModel.syncFakePoolToFirestoreNow()
                    }
                )

                if (bundle.candidates.isEmpty() || candidate == null) {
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
                                    text = "No profiles match your strict criteria right now",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = OrynEspresso,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "All candidates must satisfy your mandatory marriage filters within ${bundle.account.maxDistanceKm} km ${bundle.account.reachMode} scope. ORYN never relaxes your boundaries automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OrynUmber,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                if (discoverHistory.isNotEmpty()) {
                                    OrynOutlinedButton(
                                        text = "Return to Last Profile",
                                        leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                                        onClick = {
                                            viewModel.returnToLastProfile(bundle.account.passedUids) { restoredId ->
                                                selectedCandidateId = restoredId
                                                viewMode = DiscoverViewMode.DECK
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("discover_empty_back_last_profile_button")
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                                OrynPrimaryButton(
                                    text = "Adjust Discovery & Geographic Reach",
                                    onClick = onOpenPreferences,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else if (viewMode == DiscoverViewMode.LIST) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("discover_all_matches_list"),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(bundle.candidates, key = { it.userId }) { item ->
                            val distKm = remember(item.userId, bundle.account.latitude, bundle.account.longitude) {
                                item.distanceKmFrom(
                                    bundle.account.latitude,
                                    bundle.account.longitude
                                )
                            }
                            val eval = remember(item.userId, bundle.myProfile, bundle.account) {
                                OrynCompatibilityEngine.evaluate(
                                    bundle.account,
                                    bundle.myProfile,
                                    item
                                )
                            }
                            val gm = remember(item.userId, bundle.myProfile.gender) {
                                OrynCompatibilityEngine.genderMatch(bundle.myProfile, item)
                            }
                            val mutualStatus = bundle.rankedDetailsByUid[item.userId]?.mutualStatus ?: eval.mutualStatus
                            val likedFirst = bundle.incomingLikesByUid.containsKey(item.userId)
                            val connectedMatchId = bundle.connectedMatchIdByPartner[item.userId]
                            val rowConnectLabel = when {
                                isPreviewingOtherVirtual && viewModel.isLocalSession ->
                                    "As ${bundle.myProfile.displayName}"
                                isPreviewingOtherVirtual -> "Your Profile"
                                likedFirst -> "Accept & Connect"
                                else -> "Connect"
                            }
                            DiscoverAllMatchRowCard(
                                profile = item,
                                distanceKm = distKm,
                                genderMatch = gm,
                                evaluation = eval,
                                mutualStatus = mutualStatus,
                                likedYouFirst = likedFirst,
                                connectedMatchId = connectedMatchId,
                                connectActionLabel = rowConnectLabel,
                                onOpenFullCard = {
                                    selectedCandidateId = item.userId
                                    viewMode = DiscoverViewMode.DECK
                                },
                                onOpenPhotos = {
                                    quickListPhotoViewerProfile = item
                                },
                                onQuickConnect = {
                                    if (isPreviewingOtherVirtual) {
                                        if (viewModel.isLocalSession) {
                                            val persona = when (bundle.perspective) {
                                                VirtualDiscoverPerspective.MAYA -> DemoPersona.MAYA
                                                VirtualDiscoverPerspective.OMAR -> DemoPersona.OMAR
                                                VirtualDiscoverPerspective.ACTIVE_PROFILE -> DemoPersona.CUSTOM
                                            }
                                            viewModel.switchDemoPersona(persona)
                                            viewModel.selectVirtualPerspective(VirtualDiscoverPerspective.ACTIVE_PROFILE)
                                            noteDraft = ""
                                            replyContext = NoteReplyContext(
                                                target = item,
                                                interactionType = "card_like",
                                                promptQuestion = item.promptQuestion
                                            )
                                        } else {
                                            viewModel.showBanner("Switch perspective to Your Profile to connect with ${item.displayName}.")
                                        }
                                    } else {
                                        val incoming = bundle.incomingLikesByUid[item.userId]
                                        if (incoming != null) {
                                            viewModel.connectWithIntention(
                                                myProfile = bundle.myProfile,
                                                targetProfile = item,
                                                note = "",
                                                incomingLike = incoming
                                            )
                                        } else {
                                            noteDraft = ""
                                            replyContext = NoteReplyContext(
                                                target = item,
                                                interactionType = "card_like",
                                                promptQuestion = item.promptQuestion
                                            )
                                        }
                                    }
                                },
                                onOpenConnectedChat = { matchId ->
                                    onOpenMatchChat(matchId)
                                }
                            )
                        }
                    }
                } else {
                    val distanceKm = candidate.distanceKmFrom(
                        bundle.account.latitude,
                        bundle.account.longitude
                    )
                    val incomingLike = bundle.incomingLikesByUid[candidate.userId]
                    val connectedMatchId = bundle.connectedMatchIdByPartner[candidate.userId]
                    val evaluation = remember(candidate.userId, bundle.myProfile, bundle.account) {
                        OrynCompatibilityEngine.evaluate(bundle.account, bundle.myProfile, candidate)
                    }
                    val mutualStatus = bundle.rankedDetailsByUid[candidate.userId]?.mutualStatus ?: evaluation.mutualStatus
                    if (selectedCandidateId != null) {
                        BackHandler {
                            selectedCandidateId = null
                            viewMode = DiscoverViewMode.LIST
                        }
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                        ) {
                            if (selectedCandidateId != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = OrynLinen,
                                    border = BorderStroke(1.dp, OrynOutline),
                                    modifier = Modifier
                                        .padding(bottom = 10.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedCandidateId = null
                                            viewMode = DiscoverViewMode.LIST
                                        }
                                        .testTag("discover_back_to_all_matches")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = null,
                                            tint = OrynEspresso,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Back to all ${bundle.candidates.size} matching users",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = OrynEspresso
                                        )
                                    }
                                }
                            }

                            DiscoveryProfileCard(
                                profile = candidate,
                                distanceKm = distanceKm,
                                evaluation = evaluation,
                                mutualStatus = mutualStatus,
                                likedYouFirst = incomingLike != null,
                                onReplyToPrompt = { question ->
                                    if (isPreviewingOtherVirtual) {
                                        if (viewModel.isLocalSession) {
                                            val persona = when (bundle.perspective) {
                                                VirtualDiscoverPerspective.MAYA -> DemoPersona.MAYA
                                                VirtualDiscoverPerspective.OMAR -> DemoPersona.OMAR
                                                VirtualDiscoverPerspective.ACTIVE_PROFILE -> DemoPersona.CUSTOM
                                            }
                                            viewModel.switchDemoPersona(persona)
                                            viewModel.selectVirtualPerspective(VirtualDiscoverPerspective.ACTIVE_PROFILE)
                                            noteDraft = ""
                                            replyContext = NoteReplyContext(
                                                target = candidate,
                                                interactionType = "prompt_reply",
                                                promptQuestion = question
                                            )
                                        } else {
                                            viewModel.showBanner("Switch perspective to Your Profile to send replies.")
                                        }
                                    } else {
                                        noteDraft = ""
                                        replyContext = NoteReplyContext(
                                            target = candidate,
                                            interactionType = "prompt_reply",
                                            promptQuestion = question
                                        )
                                    }
                                },
                                onCommentOnPhoto = { caption ->
                                    if (isPreviewingOtherVirtual) {
                                        if (viewModel.isLocalSession) {
                                            val persona = when (bundle.perspective) {
                                                VirtualDiscoverPerspective.MAYA -> DemoPersona.MAYA
                                                VirtualDiscoverPerspective.OMAR -> DemoPersona.OMAR
                                                VirtualDiscoverPerspective.ACTIVE_PROFILE -> DemoPersona.CUSTOM
                                            }
                                            viewModel.switchDemoPersona(persona)
                                            viewModel.selectVirtualPerspective(VirtualDiscoverPerspective.ACTIVE_PROFILE)
                                            noteDraft = ""
                                            replyContext = NoteReplyContext(
                                                target = candidate,
                                                interactionType = "photo_comment",
                                                photoCaption = caption
                                            )
                                        } else {
                                            viewModel.showBanner("Switch perspective to Your Profile to comment on photos.")
                                        }
                                    } else {
                                        noteDraft = ""
                                        replyContext = NoteReplyContext(
                                            target = candidate,
                                            interactionType = "photo_comment",
                                            photoCaption = caption
                                        )
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }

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
                                    text = if (isPreviewingOtherVirtual || connectedMatchId != null) "Next" else "Pass",
                                    leadingIcon = Icons.Filled.Close,
                                    onClick = {
                                        if (isPreviewingOtherVirtual || connectedMatchId != null) {
                                            viewModel.recordDiscoverHistory(candidate.userId)
                                            val curIdx = bundle.candidates.indexOfFirst { it.userId == candidate.userId }
                                            val nextIdx = if (curIdx >= 0 && curIdx + 1 < bundle.candidates.size) curIdx + 1 else 0
                                            selectedCandidateId = bundle.candidates.getOrNull(nextIdx)?.userId
                                        } else {
                                            selectedCandidateId = null
                                            viewModel.passCandidate(
                                                candidate.userId,
                                                bundle.account.passedUids
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(0.36f)
                                        .testTag("discover_pass_button")
                                )
                                OrynPrimaryButton(
                                    text = when {
                                        isPreviewingOtherVirtual && viewModel.isLocalSession ->
                                            "Connect as ${bundle.myProfile.displayName}"
                                        isPreviewingOtherVirtual -> "Your Feed"
                                        connectedMatchId != null -> "Open Chat with ${candidate.displayName}"
                                        incomingLike != null -> "Accept & Connect"
                                        else -> "Connect with Intention"
                                    },
                                    leadingIcon = if (connectedMatchId != null && !isPreviewingOtherVirtual) {
                                        Icons.Outlined.ChatBubbleOutline
                                    } else {
                                        Icons.Filled.Favorite
                                    },
                                    containerColor = if (connectedMatchId != null && !isPreviewingOtherVirtual) {
                                        OrynSage
                                    } else {
                                        OrynEspresso
                                    },
                                    onClick = {
                                        if (isPreviewingOtherVirtual) {
                                            if (viewModel.isLocalSession) {
                                                val persona = when (bundle.perspective) {
                                                    VirtualDiscoverPerspective.MAYA -> DemoPersona.MAYA
                                                    VirtualDiscoverPerspective.OMAR -> DemoPersona.OMAR
                                                    VirtualDiscoverPerspective.ACTIVE_PROFILE -> DemoPersona.CUSTOM
                                                }
                                                viewModel.switchDemoPersona(persona)
                                                viewModel.selectVirtualPerspective(VirtualDiscoverPerspective.ACTIVE_PROFILE)
                                                noteDraft = ""
                                                replyContext = NoteReplyContext(
                                                    target = candidate,
                                                    interactionType = "card_like",
                                                    promptQuestion = candidate.promptQuestion
                                                )
                                            } else {
                                                selectedCandidateId = null
                                                viewModel.selectVirtualPerspective(VirtualDiscoverPerspective.ACTIVE_PROFILE)
                                            }
                                        } else if (connectedMatchId != null) {
                                            onOpenMatchChat(connectedMatchId)
                                        } else if (incomingLike != null) {
                                            viewModel.connectWithIntention(
                                                myProfile = bundle.myProfile,
                                                targetProfile = candidate,
                                                note = "",
                                                incomingLike = incomingLike
                                            )
                                        } else {
                                            noteDraft = ""
                                            replyContext = NoteReplyContext(
                                                target = candidate,
                                                interactionType = "card_like",
                                                promptQuestion = candidate.promptQuestion
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(0.64f)
                                        .testTag("discover_connect_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val photoProfile = quickListPhotoViewerProfile
    if (photoProfile != null) {
        val quickGallery = remember(photoProfile) {
            if (photoProfile.galleryPhotos.isNotEmpty()) photoProfile.galleryPhotos
            else listOfNotNull(
                photoProfile.photoUrl.takeIf { it.isNotBlank() }?.let {
                    PhotoStorySlot(0, it, "${photoProfile.cityName} portrait")
                }
            )
        }
        if (quickGallery.isNotEmpty()) {
            FullScreenPhotoViewerDialog(
                profileName = photoProfile.displayName,
                profileAge = photoProfile.age,
                gallery = quickGallery,
                initialIndex = 0,
                onDismiss = { quickListPhotoViewerProfile = null },
                onCommentOnPhoto = { caption ->
                    quickListPhotoViewerProfile = null
                    val currentSuccess = (state as? UiState.Success)?.data
                    if (currentSuccess?.perspective == VirtualDiscoverPerspective.ACTIVE_PROFILE) {
                        noteDraft = ""
                        replyContext = NoteReplyContext(
                            target = photoProfile,
                            interactionType = "photo_comment",
                            photoCaption = caption
                        )
                    } else if (currentSuccess != null && viewModel.isLocalSession) {
                        val persona = when (currentSuccess.perspective) {
                            VirtualDiscoverPerspective.MAYA -> DemoPersona.MAYA
                            VirtualDiscoverPerspective.OMAR -> DemoPersona.OMAR
                            VirtualDiscoverPerspective.ACTIVE_PROFILE -> DemoPersona.CUSTOM
                        }
                        viewModel.switchDemoPersona(persona)
                        viewModel.selectVirtualPerspective(VirtualDiscoverPerspective.ACTIVE_PROFILE)
                        noteDraft = ""
                        replyContext = NoteReplyContext(
                            target = photoProfile,
                            interactionType = "photo_comment",
                            photoCaption = caption
                        )
                    } else {
                        viewModel.showBanner("Switch perspective to Your Profile to send photo notes.")
                    }
                }
            )
        }
    }

    val activeCtx = replyContext
    val successData = (state as? UiState.Success)?.data
    if (activeCtx != null && successData != null) {
        AlertDialog(
            onDismissRequest = { replyContext = null },
            containerColor = OrynCream,
            title = {
                Text(
                    text = when (activeCtx.interactionType) {
                        "photo_comment" -> "Comment on ${activeCtx.target.displayName}'s Photo"
                        "prompt_reply" -> "Reply to ${activeCtx.target.displayName}"
                        else -> "Connect with ${activeCtx.target.displayName}"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = OrynEspresso
                )
            },
            text = {
                Column {
                    if (activeCtx.promptQuestion.isNotBlank()) {
                        Text(
                            text = activeCtx.promptQuestion,
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynTerracotta
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    } else if (activeCtx.photoCaption.isNotBlank()) {
                        Text(
                            text = "Photo: \"${activeCtx.photoCaption}\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynTerracotta
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = "A brief, genuine opening line creates space for a meaningful reply.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it.take(300) },
                        placeholder = { Text("Share what resonated with you...") },
                        minLines = 3,
                        shape = RoundedCornerShape(16.dp),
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
                    text = "Send Intention",
                    onClick = {
                        viewModel.connectWithIntention(
                            myProfile = successData.myProfile,
                            targetProfile = activeCtx.target,
                            note = noteDraft,
                            interactionType = activeCtx.interactionType,
                            promptQuestion = activeCtx.promptQuestion,
                            targetPhotoCaption = activeCtx.photoCaption,
                            incomingLike = successData.incomingLikesByUid[activeCtx.target.userId]
                        )
                        replyContext = null
                    },
                    modifier = Modifier.testTag("confirm_send_invitation_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { replyContext = null }) {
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
    evaluation: CompatibilityEvaluation? = null,
    mutualStatus: MutualMatchStatus = evaluation?.mutualStatus ?: MutualMatchStatus.ONE_WAY_ELIGIBLE,
    likedYouFirst: Boolean = false,
    onReplyToPrompt: ((String) -> Unit)? = null,
    onCommentOnPhoto: ((String) -> Unit)? = null
) {
    val gallery = remember(profile) {
        if (profile.galleryPhotos.isNotEmpty()) profile.galleryPhotos
        else listOfNotNull(
            profile.photoUrl.takeIf { it.isNotBlank() }?.let {
                com.example.domain.model.PhotoStorySlot(0, it, "${profile.cityName} portrait")
            }
        )
    }
    var activePhotoIndex by remember(profile.userId) { mutableIntStateOf(0) }
    var isPhotoViewerOpen by remember(profile.userId) { mutableStateOf(false) }
    val activeSlot = gallery.getOrNull(activePhotoIndex)
    val heroModel = remember(activeSlot?.url ?: profile.photoUrl) {
        resolveOrynImageModel(activeSlot?.url ?: profile.photoUrl)
    }
    val heightFormatted = remember(profile.heightCm) {
        val totalInches = (profile.heightCm / 2.54).roundToInt()
        "${totalInches / 12}'${totalInches % 12}\" (${profile.heightCm} cm)"
    }

    var isPlayingVoice by remember(profile.userId) { mutableStateOf(false) }
    var voiceProgress by remember(profile.userId) { mutableIntStateOf(0) }
    LaunchedEffect(isPlayingVoice) {
        if (isPlayingVoice) {
            val total = profile.voiceIntroSeconds.coerceAtLeast(10)
            while (isPlayingVoice && voiceProgress < total) {
                delay(1000L)
                voiceProgress += 1
            }
            if (voiceProgress >= total) {
                isPlayingVoice = false
                voiceProgress = 0
            }
        }
    }

    if (isPhotoViewerOpen && gallery.isNotEmpty()) {
        FullScreenPhotoViewerDialog(
            profileName = profile.displayName,
            profileAge = profile.age,
            gallery = gallery,
            initialIndex = activePhotoIndex.coerceIn(0, gallery.lastIndex),
            onDismiss = { finalIndex ->
                activePhotoIndex = finalIndex
                isPhotoViewerOpen = false
            },
            onCommentOnPhoto = onCommentOnPhoto
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .background(OrynTerracottaSoft)
                        .clickable(enabled = heroModel != null && gallery.isNotEmpty()) {
                            isPhotoViewerOpen = true
                        }
                        .testTag("discover_hero_photo"),
                    contentAlignment = Alignment.Center
                ) {
                    if (heroModel != null) {
                        AsyncImage(
                            model = heroModel,
                            contentDescription = "${profile.displayName} portrait, tap to open full screen",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = profile.displayName.take(1).uppercase().ifEmpty { "O" },
                            style = MaterialTheme.typography.displayLarge,
                            color = OrynTerracotta
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 14.dp, top = 14.dp, end = 86.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (profile.idVerified || profile.phoneVerified) {
                            OrynVerifiedBadge("Verified")
                        }
                        if (evaluation != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = OrynSageSoft,
                                border = BorderStroke(1.dp, OrynSage.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "${evaluation.scorePercent}% • ${mutualStatusLabel(mutualStatus)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynSage,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (likedYouFirst) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = OrynEspresso
                            ) {
                                Text(
                                    text = "Sent Intention",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynCream,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    if (heroModel != null && gallery.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = OrynInk.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, OrynCream.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { isPhotoViewerOpen = true }
                                .testTag("discover_open_photo_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (gallery.size > 1) {
                                    Text(
                                        text = "${activePhotoIndex + 1}/${gallery.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OrynCream
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.OpenInFull,
                                    contentDescription = "Open full screen photo",
                                    tint = OrynCream,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    if (onCommentOnPhoto != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = OrynCream.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, OrynOutline),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onCommentOnPhoto(activeSlot?.caption?.ifBlank { "Portrait #${activePhotoIndex + 1}" } ?: "Portrait")
                                }
                                .testTag("discover_photo_comment_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = OrynEspresso, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Note Photo", style = MaterialTheme.typography.labelMedium, color = OrynEspresso)
                            }
                        }
                    }
                }

                // Story Gallery Switcher Strip (tapping any photo opens it in the full-screen viewer)
                if (gallery.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(gallery) { idx, slot ->
                            val thumbModel = remember(slot.url) { resolveOrynImageModel(slot.url) }
                            val selected = idx == activePhotoIndex
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) OrynEspresso else OrynOutline),
                                modifier = Modifier
                                    .size(width = 74.dp, height = 56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        activePhotoIndex = idx
                                        isPhotoViewerOpen = true
                                    }
                                    .testTag("discover_gallery_thumb_$idx")
                            ) {
                                if (thumbModel != null) {
                                    AsyncImage(
                                        model = thumbModel,
                                        contentDescription = "Open gallery photo ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                val activeSlotCaption = activeSlot?.caption.orEmpty()
                if (activeSlotCaption.isNotBlank()) {
                    Text(
                        text = "\"$activeSlotCaption\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynTerracotta,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                    )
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
                        val maskedPlace = LocationPrivacyEngine.displayNeighborhoodFor(profile)
                        val fuzzyDist = Haversine.approximateDistanceLabel(
                            distanceKm.toDouble(),
                            profile.locationPrecision
                        )
                        Text(
                            text = "$maskedPlace • $fuzzyDist",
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
                                text = listOf(
                                    profile.occupation,
                                    profile.companyOrStudio,
                                    profile.education,
                                    profile.almaMater
                                ).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrynUmber,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (profile.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyLarge,
                            color = OrynInk
                        )
                    }
                }
            }
        }

        // Why Oryn Suggested This Introduction
        if (evaluation != null && (evaluation.reasons.isNotEmpty() || evaluation.explanationText.isNotBlank())) {
            OrynEditorialCard(containerColor = OrynSageSoft, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "COMPATIBILITY SIGNALS • ${evaluation.scorePercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynSage,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = evaluation.scoringVersion,
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynUmber
                        )
                    }
                    if (evaluation.explanationText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = evaluation.explanationText,
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynInk
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrynTagPill(text = "Tradition ${evaluation.religionScore}%", containerColor = OrynAlabaster, contentColor = OrynEspresso)
                        OrynTagPill(text = "Branch ${evaluation.branchScore}%", containerColor = OrynAlabaster, contentColor = OrynEspresso)
                        OrynTagPill(text = "Practice ${evaluation.practiceScore}%", containerColor = OrynAlabaster, contentColor = OrynEspresso)
                        OrynTagPill(text = "Semantic ${evaluation.semanticSimilarityScore}%", containerColor = OrynAlabaster, contentColor = OrynEspresso)
                        OrynTagPill(text = "Profile ${evaluation.dataCompletenessScore}%", containerColor = OrynAlabaster, contentColor = OrynEspresso)
                    }
                    if (evaluation.reasons.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            evaluation.reasons.forEach { reason ->
                                OrynTagPill(text = reason, containerColor = OrynCream, contentColor = OrynSage)
                            }
                        }
                    }
                }
            }
        }

        // Voice Intro Card
        if (profile.voiceIntroLabel.isNotBlank()) {
            OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = OrynEspresso,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { isPlayingVoice = !isPlayingVoice }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlayingVoice) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlayingVoice) "Pause voice intro" else "Play voice intro",
                                tint = OrynCream
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("VOICE INTRO", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                        Text(profile.voiceIntroLabel, style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Text(
                            text = if (isPlayingVoice) "${voiceProgress}s / ${profile.voiceIntroSeconds}s playing…" else "0:${profile.voiceIntroSeconds.toString().padStart(2, '0')} warm audio prompt",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }
                }
            }
        }

        // 3-Tier Worldview, Vitals & Marriage Profile
        OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "WORLDVIEW, VITALS & MARRIAGE PROFILE",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynTerracotta
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrynTagPill(text = profile.faithHierarchyLabel(), containerColor = OrynAlabaster)
                    val isFemale = profile.gender.equals("Woman", true) || profile.gender.equals("Female", true)
                    if (isFemale && profile.hijabStatus.isNotBlank()) {
                        OrynTagPill(text = "Hijab: ${profile.hijabStatus}", containerColor = OrynAlabaster)
                    }
                    val nats = profile.resolvedNationalities()
                    if (nats.isNotEmpty()) {
                        val labels = nats.joinToString(" / ") { code ->
                            OrynCountriesCatalog.findByIsoOrName(code)?.let { "${it.flag} ${it.name}" } ?: code
                        }
                        OrynTagPill(text = "Nationality: $labels", containerColor = OrynAlabaster)
                    }
                    val residenceSummary = profile.resolvedResidenceGeo().summaryLabel()
                    if (residenceSummary.isNotBlank()) {
                        OrynTagPill(text = "Resides: $residenceSummary", containerColor = OrynAlabaster)
                    }
                    val originSummary = profile.resolvedOriginGeo().summaryLabel()
                    if (originSummary.isNotBlank()) {
                        OrynTagPill(text = "Origin: $originSummary", containerColor = OrynAlabaster)
                    }
                    val langs = profile.resolvedSpokenLanguages()
                    if (langs.isNotEmpty()) {
                        OrynTagPill(text = "Languages: ${langs.joinToString(", ")}", containerColor = OrynAlabaster)
                    }
                    if (profile.practiceLevel.isNotBlank()) {
                        OrynTagPill(text = profile.practiceLevel, containerColor = OrynAlabaster)
                    }
                    if (profile.dietaryLiving.isNotBlank()) {
                        OrynTagPill(text = profile.dietaryLiving, containerColor = OrynAlabaster)
                    }
                    OrynTagPill(text = heightFormatted, containerColor = OrynAlabaster)
                    if (profile.fitnessRhythm.isNotBlank()) {
                        OrynTagPill(text = profile.fitnessRhythm, containerColor = OrynAlabaster)
                    }
                    if (profile.heritage.isNotBlank()) {
                        OrynTagPill(text = profile.heritage, containerColor = OrynAlabaster)
                    }
                    if (profile.maritalStatus.isNotBlank()) {
                        OrynTagPill(text = profile.maritalStatus, containerColor = OrynAlabaster)
                    }
                    val intent = profile.marriageIntention.ifBlank { profile.datingIntentions }
                    if (intent.isNotBlank()) {
                        OrynTagPill(text = intent, containerColor = OrynAlabaster)
                    }
                    profile.lifestyleTags.forEach { tag ->
                        OrynTagPill(text = tag, containerColor = OrynAlabaster)
                    }
                }
            }
        }

        CandidateDatingPreferencesCard(profile = profile)

        // Primary Prompt Card + Direct Reply Pill
        if (profile.promptAnswer.isNotBlank()) {
            OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(16.dp))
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
                    if (onReplyToPrompt != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = OrynTerracottaSoft,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onReplyToPrompt(profile.promptQuestion) }
                                .testTag("discover_prompt_reply_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = OrynEspresso, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reply to Prompt", style = MaterialTheme.typography.labelMedium, color = OrynEspresso, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Secondary Prompt Card if available
        if (profile.secondaryPromptAnswer.isNotBlank()) {
            OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = profile.secondaryPromptQuestion.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "\"${profile.secondaryPromptAnswer}\"",
                        style = MaterialTheme.typography.titleLarge,
                        color = OrynInk
                    )
                    if (onReplyToPrompt != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Tap to reply thoughtfully →",
                            style = MaterialTheme.typography.labelMedium,
                            color = OrynTerracotta,
                            modifier = Modifier.clickable { onReplyToPrompt(profile.secondaryPromptQuestion) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenPhotoViewerDialog(
    profileName: String,
    profileAge: Long,
    gallery: List<PhotoStorySlot>,
    initialIndex: Int,
    onDismiss: (Int) -> Unit,
    onCommentOnPhoto: ((String) -> Unit)?
) {
    val safeInitial = initialIndex.coerceIn(0, (gallery.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { gallery.size })
    val scope = rememberCoroutineScope()
    var targetScale by remember { mutableFloatStateOf(1f) }
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(),
        label = "photo_viewer_zoom"
    )

    LaunchedEffect(pagerState.currentPage) {
        targetScale = 1f
    }

    val currentSlot = gallery.getOrNull(pagerState.currentPage)

    Dialog(
        onDismissRequest = { onDismiss(pagerState.currentPage) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF16110F))
                .safeDrawingPadding()
                .testTag("discover_photo_viewer_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$profileName, $profileAge",
                            style = MaterialTheme.typography.titleLarge,
                            color = OrynCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${pagerState.currentPage + 1} of ${gallery.size} • Double-tap to zoom",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynSand.copy(alpha = 0.8f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { targetScale = if (targetScale > 1.2f) 1f else 2f },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(OrynCream.copy(alpha = 0.14f))
                                .testTag("photo_viewer_zoom_button")
                        ) {
                            Icon(
                                imageVector = if (targetScale > 1.2f) Icons.Filled.ZoomOut else Icons.Filled.ZoomIn,
                                contentDescription = if (targetScale > 1.2f) "Reset zoom" else "Zoom in",
                                tint = OrynCream
                            )
                        }
                        IconButton(
                            onClick = { onDismiss(pagerState.currentPage) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(OrynCream.copy(alpha = 0.14f))
                                .testTag("photo_viewer_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close photo viewer",
                                tint = OrynCream
                            )
                        }
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    val slot = gallery[page]
                    val model = remember(slot.url) { resolveOrynImageModel(slot.url) }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(page) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        targetScale = if (targetScale > 1.2f) 1f else 2f
                                    }
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (model != null) {
                            AsyncImage(
                                model = model,
                                contentDescription = slot.caption.ifBlank { "$profileName photo ${page + 1}" },
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .graphicsLayer {
                                        val pageScale = if (pagerState.currentPage == page) animatedScale else 1f
                                        scaleX = pageScale
                                        scaleY = pageScale
                                    }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val currentSlotCaption = currentSlot?.caption.orEmpty()
                    if (currentSlotCaption.isNotBlank()) {
                        Text(
                            text = "\"$currentSlotCaption\"",
                            style = MaterialTheme.typography.bodyLarge,
                            color = OrynCream,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (gallery.size > 1) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(gallery) { idx, slot ->
                                val thumbModel = remember(slot.url) { resolveOrynImageModel(slot.url) }
                                val isCurrent = idx == pagerState.currentPage
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (isCurrent) 2.dp else 1.dp,
                                        color = if (isCurrent) OrynTerracotta else OrynCream.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier
                                        .size(width = 62.dp, height = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            scope.launch { pagerState.animateScrollToPage(idx) }
                                        }
                                        .testTag("photo_viewer_thumb_$idx")
                                ) {
                                    if (thumbModel != null) {
                                        AsyncImage(
                                            model = thumbModel,
                                            contentDescription = "View photo ${idx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (onCommentOnPhoto != null) {
                        OrynPrimaryButton(
                            text = "Note on This Photo",
                            leadingIcon = Icons.Outlined.PhotoCamera,
                            containerColor = OrynTerracotta,
                            onClick = {
                                val caption = currentSlot?.caption?.ifBlank {
                                    "Portrait #${pagerState.currentPage + 1}"
                                } ?: "Portrait"
                                onDismiss(pagerState.currentPage)
                                onCommentOnPhoto(caption)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("photo_viewer_note_button")
                        )
                    }
                }
            }
        }
    }
}
