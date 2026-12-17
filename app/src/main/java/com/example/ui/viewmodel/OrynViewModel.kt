package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.DeviceLocationPermissionState
import com.example.data.MapboxLocationRepository
import com.example.data.OrynDemoSeedData
import com.example.data.OrynFakePoolSeedData
import com.example.data.OrynRepository
import com.example.data.PhoneNumberFormatter
import com.example.data.PhoneVerificationHelper
import com.example.debug.SyntheticDiscoverBridge
import com.example.data.ai.AiMatchmakerGateway
import com.example.data.ai.AiMemoryRepository
import com.example.data.ai.FirebaseAiMatchmakerService
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.ai.AiChatMessage
import com.example.domain.ai.AiIntent
import com.example.domain.ai.AiMatchRecommendation
import com.example.domain.ai.AiProfileMemory
import com.example.domain.ai.AiRecommendationCoordinator
import com.example.domain.ai.ExtractedPreferenceUpdate
import com.example.domain.ai.SpeechLanguageMode
import com.example.domain.ai.VoiceModeState
import com.example.domain.game.BoardSquare
import com.example.domain.game.ChessGameState
import com.example.domain.game.OrynChessEngine
import com.example.domain.location.LocationPrivacyEngine
import com.example.domain.location.LocationUpdateThrottle
import com.example.domain.matching.RankedDiscoveryItem
import com.example.domain.matching.ontology.CanonicalResolutionResult
import com.example.domain.matching.ontology.ConceptCategory
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.model.ChatMessage
import com.example.domain.model.ConnectionLike
import com.example.domain.model.DateVenue
import com.example.domain.model.DatingPreferences
import com.example.domain.model.DemoPersona
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.IdDocumentType
import com.example.domain.model.IdVerificationTelemetry
import com.example.domain.model.MapDiscoveryFilters
import com.example.domain.model.MapLayerType
import com.example.domain.model.MapStyleTheme
import com.example.domain.model.MapboxPlace
import com.example.domain.model.MatchThread
import com.example.domain.model.RoutePreviewResult
import com.example.domain.model.SignUpDraft
import com.example.domain.model.TravelMode
import com.example.domain.model.UiState
import com.example.domain.model.UserAccount
import com.example.domain.model.VenueCategory
import com.example.domain.model.defaultInterestedInForGender
import com.google.firebase.Timestamp
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FirebaseFirestoreException
import com.oryn.app.core.util.Haversine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date
import java.util.concurrent.atomic.AtomicLong

data class PhoneOtpUiState(
    val phoneNumber: String = "",
    val channel: String = "sms",
    val otpCode: String = "",
    val verificationId: String? = null,
    val resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    val codeSent: Boolean = false,
    val countdownSeconds: Int = 0,
    val isSending: Boolean = false,
    val isVerifying: Boolean = false,
    val isSavingContact: Boolean = false,
    val verified: Boolean = false,
    val allowFakeNumberTesting: Boolean = true,
    val sandboxOtpHint: String? = null,
    val errorMessage: String? = null
)

enum class VirtualDiscoverPerspective(val label: String) {
    ACTIVE_PROFILE("Your Profile"),
    MAYA("Maya (28, Woman)"),
    OMAR("Omar (30, Man)")
}

data class DiscoverFeedBundle(
    val account: UserAccount,
    val myProfile: DiscoveryProfile,
    val perspective: VirtualDiscoverPerspective = VirtualDiscoverPerspective.ACTIVE_PROFILE,
    val includeSyntheticPool: Boolean = false,
    val worldwideDiscoveryOverride: Boolean = false,
    val totalPoolCount: Int = 0,
    val syntheticMatchCount: Int = 0,
    val demoMatchCount: Int = 0,
    val firestoreSyntheticCount: Int = 0,
    val totalSeedablePoolCount: Int = OrynFakePoolSeedData.TOTAL_APP_POOL_COUNT,
    val isLiveFirestoreSession: Boolean = false,
    val lastFakePoolSyncError: String? = null,
    val candidates: List<DiscoveryProfile>,
    val rankedDetailsByUid: Map<String, RankedDiscoveryItem> = emptyMap(),
    val incomingLikesByUid: Map<String, ConnectionLike>,
    val connectedMatchIdByPartner: Map<String, String> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
class OrynViewModel(
    private val repository: OrynRepository,
    val mapboxRepository: MapboxLocationRepository,
    private val phoneHelper: PhoneVerificationHelper,
    initialUserId: String,
    val userEmail: String,
    initialDisplayName: String,
    private val userPhone: String = "",
    signUpDraft: SignUpDraft? = null,
    val isLocalSession: Boolean = false,
    initialDemoPersona: DemoPersona? = null,
    private val aiMemoryRepository: AiMemoryRepository? = null,
    private val aiGateway: AiMatchmakerGateway = FirebaseAiMatchmakerService()
) : ViewModel() {

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private val _activePersona = MutableStateFlow(initialDemoPersona ?: DemoPersona.CUSTOM)
    val activePersona: StateFlow<DemoPersona> = _activePersona.asStateFlow()

    val currentUserId: String
        get() = _localAccount.value?.userId ?: fallbackUid

    private val fallbackUid: String = initialUserId

    private fun resolveCityDefaults(city: String): Triple<Double, Double, String> =
        when (city.trim().lowercase()) {
            "new york" -> Triple(40.7233, -74.0030, "SoHo")
            "dubai" -> Triple(25.2116, 55.2816, "DIFC")
            "toronto" -> Triple(43.6709, -79.3933, "Yorkville")
            "istanbul" -> Triple(41.0522, 28.9939, "Nişantaşı")
            "chicago" -> Triple(41.9214, -87.6513, "Lincoln Park")
            else -> Triple(51.5203, -0.1554, "Marylebone")
        }

    private val initialDisplayNameArg = initialDisplayName
    private val initialSignUpDraft = signUpDraft
    private val seededCity = signUpDraft?.cityName?.trim()?.takeIf { it.isNotEmpty() } ?: "London"
    private val seededCoords = resolveCityDefaults(seededCity)
    private val seededName = signUpDraft?.displayName?.trim()?.takeIf { it.isNotEmpty() }
        ?: initialDisplayName.trim().ifBlank { "Oryn Member" }
    private val seededEmail = signUpDraft?.email?.trim()?.takeIf { it.isNotEmpty() } ?: userEmail.trim()
    private val seededPhone = signUpDraft?.phoneNumber?.trim()?.takeIf { it.isNotEmpty() } ?: userPhone.trim()

    private val _localAccount = MutableStateFlow<UserAccount?>(null)
    private val _localProfile = MutableStateFlow<DiscoveryProfile?>(null)
    private val _localLikes = MutableStateFlow<List<ConnectionLike>>(emptyList())
    private val _localMatches = MutableStateFlow<List<MatchThread>>(emptyList())
    private val _localMessagesByMatch = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    private val _localCandidates = MutableStateFlow(
        if (isLocalSession) OrynDemoSeedData.allDemoCandidates() else emptyList()
    )

    private val _idTelemetry = MutableStateFlow(IdVerificationTelemetry())
    val idTelemetry: StateFlow<IdVerificationTelemetry> = _idTelemetry.asStateFlow()

    private val _chessByMatch = MutableStateFlow<Map<String, ChessGameState>>(emptyMap())
    val chessByMatch: StateFlow<Map<String, ChessGameState>> = _chessByMatch.asStateFlow()

    private val _quizAnswersByMatch = MutableStateFlow<Map<String, Map<String, Int>>>(emptyMap())
    val quizAnswersByMatch: StateFlow<Map<String, Map<String, Int>>> = _quizAnswersByMatch.asStateFlow()

    private val _acceptedCallMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val acceptedCallMessageIds: StateFlow<Set<String>> = _acceptedCallMessageIds.asStateFlow()

    private val localMessageSeq = AtomicLong(0L)
    private fun nextLocalMessageId(prefix: String): String =
        "${prefix}_${System.currentTimeMillis()}_${localMessageSeq.incrementAndGet()}"

    private val virtualProfilesById: Map<String, DiscoveryProfile> by lazy {
        (OrynDemoSeedData.allDemoCandidates() + OrynFakePoolSeedData.default100Records().map { it.profile })
            .associateBy { it.userId }
    }
    private val discoveredProfilesCache = mutableMapOf<String, DiscoveryProfile>()

    fun partnerProfileFor(partnerUid: String): DiscoveryProfile? {
        if (partnerUid.isBlank()) return null
        return discoveredProfilesCache[partnerUid]
            ?: (if (isLocalSession) virtualProfilesById[partnerUid] else null)
            ?: (if (isLocalSession && BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE) {
                SyntheticDiscoverBridge.random1000DiscoverProfiles().firstOrNull { it.userId == partnerUid }
            } else null)
            ?: (discoverBundleState.value as? UiState.Success)?.data?.candidates?.firstOrNull { it.userId == partnerUid }
    }

    private fun isVirtualCandidateUid(uid: String): Boolean =
        uid.startsWith("demo_") || OrynFakePoolSeedData.isFakePoolUser(uid)

    private fun isVirtualMatchId(matchId: String): Boolean =
        matchId.startsWith("demo_") || matchId.startsWith("virtual_")

    private fun <T> Flow<T>.toUiStateFlow(errorLabel: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).message ?: errorLabel))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val accountState: StateFlow<UiState<UserAccount?>> =
        if (isLocalSession) _localAccount.toUiStateFlow("Unable to load account settings")
        else repository.observeMyAccount(initialUserId).toUiStateFlow("Unable to load account settings")

    val myProfileState: StateFlow<UiState<DiscoveryProfile?>> =
        if (isLocalSession) _localProfile.toUiStateFlow("Unable to load your profile")
        else repository.observeMyProfile(initialUserId).toUiStateFlow("Unable to load your profile")

    val likesState: StateFlow<UiState<List<ConnectionLike>>> =
        if (isLocalSession) _localLikes.toUiStateFlow("Unable to load likes")
        else combine(repository.observeLikes(initialUserId), _localLikes) { remote, localVirtual ->
            (localVirtual + remote).distinctBy { it.id }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }.toUiStateFlow("Unable to load likes")

    val matchesState: StateFlow<UiState<List<MatchThread>>> =
        if (isLocalSession) _localMatches.toUiStateFlow("Unable to load mindful connections")
        else combine(repository.observeMatches(initialUserId), _localMatches) { remote, localVirtual ->
            (localVirtual + remote).distinctBy { it.id }
                .sortedByDescending { it.lastMessageAt ?: it.createdAt ?: Timestamp(0, 0) }
        }.toUiStateFlow("Unable to load mindful connections")

    private val _includeSyntheticPool = MutableStateFlow(
        BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE
    )
    private val _virtualPerspective = MutableStateFlow(VirtualDiscoverPerspective.ACTIVE_PROFILE)
    private val _worldwideDiscoveryOverride = MutableStateFlow(false)
    private val _lastFakePoolSyncError = MutableStateFlow<String?>(null)
    private val _localRandomPoolRevision = MutableStateFlow(0)

    private val discoverDebugControls = combine(
        _includeSyntheticPool,
        _virtualPerspective,
        _worldwideDiscoveryOverride,
        _lastFakePoolSyncError,
        _localRandomPoolRevision
    ) { includeSyn, perspective, worldwide, syncErr, revision ->
        arrayOf<Any?>(includeSyn, perspective, worldwide, syncErr, revision)
    }

    private val _discoverHistory = MutableStateFlow<List<String>>(emptyList())
    val discoverHistory: StateFlow<List<String>> = _discoverHistory.asStateFlow()

    fun setIncludeSyntheticPool(enabled: Boolean) {
        _includeSyntheticPool.value = enabled && BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE
    }

    fun regenerateLocalDemoRandomPool() {
        if (!isLocalSession || !BuildConfig.DEBUG || !SyntheticDiscoverBridge.IS_AVAILABLE) return
        SyntheticDiscoverBridge.regenerateRandom1000Profiles()
        _discoverHistory.value = emptyList()
        OrynCompatibilityEngine.invalidateAllCachedScores()
        _includeSyntheticPool.value = true
        _localRandomPoolRevision.value = _localRandomPoolRevision.value + 1
        _bannerMessage.value = "Generated fresh 1,000 random demo users"
    }

    fun selectVirtualPerspective(perspective: VirtualDiscoverPerspective) {
        _discoverHistory.value = emptyList()
        OrynCompatibilityEngine.invalidateAllCachedScores()
        _virtualPerspective.value = perspective
    }

    fun resolveWorldviewInput(
        rawInput: String,
        category: ConceptCategory? = null,
        parentContextId: String? = null
    ): CanonicalResolutionResult =
        OrynCompatibilityEngine.resolveWorldviewConcept(
            rawInput = rawInput,
            expectedCategory = category,
            parentContextId = parentContextId
        )

    fun setWorldwideDiscoveryOverride(enabled: Boolean) {
        _worldwideDiscoveryOverride.value = enabled
    }

    private val seedableAppPoolIds: Set<String> by lazy {
        OrynFakePoolSeedData.randomPoolIds
    }

    private val _viewportSpatialProfiles = MutableStateFlow<List<DiscoveryProfile>>(emptyList())

    private val rawDiscoverableProfilesWithRemoteCount: Flow<Pair<List<DiscoveryProfile>, Int>> =
        if (isLocalSession) {
            combine(_localCandidates, _viewportSpatialProfiles) { local, spatial ->
                (local + spatial).distinctBy { it.userId } to 0
            }
        } else {
            combine(
                repository.observeDiscoverableProfiles(initialUserId),
                _viewportSpatialProfiles
            ) { live, spatial ->
                val merged = (live + spatial).distinctBy { it.userId }
                val synCount = merged.count {
                    it.userId in seedableAppPoolIds || it.isSynthetic || OrynFakePoolSeedData.isFakePoolUser(it.userId)
                }
                merged to synCount
            }
        }

    private val aiCandidatePoolState: StateFlow<List<DiscoveryProfile>> = combine(
        rawDiscoverableProfilesWithRemoteCount,
        _includeSyntheticPool,
        _localRandomPoolRevision
    ) { profilesPair, includeSyn, _ ->
        val profiles = profilesPair.first
        if (!isLocalSession) {
            profiles.filterNot { it.isSynthetic || it.userId.startsWith("syn_") || it.userId.startsWith("demo_") }
                .distinctBy { it.userId }
        } else {
            val localFallbackSynthetic = if (includeSyn && BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE) {
                SyntheticDiscoverBridge.random1000DiscoverProfiles()
            } else {
                emptyList()
            }
            val visibleProfiles = if (includeSyn) {
                profiles
            } else {
                profiles.filterNot { OrynFakePoolSeedData.isFakePoolUser(it.userId) }
            }
            (visibleProfiles + localFallbackSynthetic).distinctBy { it.userId }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        if (isLocalSession) OrynDemoSeedData.allDemoCandidates() else emptyList()
    )

    private val combinedLikesAndMatches: Flow<UiState<Pair<List<ConnectionLike>, List<MatchThread>>>> =
        combine(likesState, matchesState) { lkState, mState ->
            when {
                lkState is UiState.Error -> UiState.Error(lkState.message)
                mState is UiState.Error -> UiState.Error(mState.message)
                lkState is UiState.Success && mState is UiState.Success ->
                    UiState.Success(lkState.data to mState.data)
                else -> UiState.Loading
            }
        }

    val discoverBundleState: StateFlow<UiState<DiscoverFeedBundle>> = combine(
        accountState,
        myProfileState,
        rawDiscoverableProfilesWithRemoteCount,
        combinedLikesAndMatches,
        discoverDebugControls
    ) { accState, profState, profilesPair, lkMatchState, controls ->
        val profiles = profilesPair.first
        val remoteSyncedPoolCount = profilesPair.second
        val includeSyn = controls[0] as Boolean
        val perspective = controls[1] as VirtualDiscoverPerspective
        val worldwideOverride = controls[2] as Boolean
        val fakePoolSyncError = controls[3] as String?
        when {
            accState is UiState.Error -> UiState.Error(accState.message)
            profState is UiState.Error -> UiState.Error(profState.message)
            lkMatchState is UiState.Error -> UiState.Error(lkMatchState.message)
            accState is UiState.Success && profState is UiState.Success && lkMatchState is UiState.Success -> {
                val baseAccount = accState.data ?: UserAccount(userId = currentUserId, email = seededEmail)
                val baseProfile = profState.data ?: DiscoveryProfile(userId = currentUserId, displayName = seededName)

                val (perspectiveAccount, myProfile) = when (perspective) {
                    VirtualDiscoverPerspective.ACTIVE_PROFILE -> baseAccount to baseProfile
                    VirtualDiscoverPerspective.MAYA -> {
                        val p = OrynDemoSeedData.mayaProfile()
                        OrynDemoSeedData.demoAccountFor(DemoPersona.MAYA, p) to p
                    }
                    VirtualDiscoverPerspective.OMAR -> {
                        val p = OrynDemoSeedData.omarProfile()
                        OrynDemoSeedData.demoAccountFor(DemoPersona.OMAR, p) to p
                    }
                }
                val account = if (worldwideOverride) {
                    perspectiveAccount.copy(reachMode = "worldwide")
                } else {
                    perspectiveAccount
                }

                val isViewingOwnPerspective =
                    perspective == VirtualDiscoverPerspective.ACTIVE_PROFILE ||
                        baseProfile.userId == myProfile.userId

                val (allLikes, allMatches) = lkMatchState.data
                val likes = if (isViewingOwnPerspective) {
                    allLikes
                } else {
                    OrynDemoSeedData.seededLikesFor(myProfile.userId, myProfile)
                }
                val sentToUids = likes
                    .filter { it.fromUid == account.userId && it.status == "pending" }
                    .map { it.toUid }
                    .toSet()
                val connectedMap = allMatches
                    .filter { myProfile.userId in it.participantUids && !it.closedWithKindness }
                    .associateBy { it.partnerUid(myProfile.userId) }
                    .mapValues { it.value.id }
                val incomingPendingMap = likes
                    .filter { it.toUid == account.userId && it.status == "pending" }
                    .associateBy { it.fromUid }
                val excluded = if (isViewingOwnPerspective) {
                    account.passedUids.toSet() +
                        account.blockedUids.toSet() +
                        account.reportedUids.toSet() +
                        sentToUids
                } else {
                    sentToUids
                }

                val localFallbackSynthetic = if (isLocalSession && includeSyn && BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE) {
                    SyntheticDiscoverBridge.random1000DiscoverProfiles()
                } else {
                    emptyList()
                }
                val visibleFirestoreProfiles = if (includeSyn) {
                    profiles
                } else {
                    profiles.filterNot {
                        it.isSynthetic || it.userId.startsWith("syn_") || it.userId.startsWith("demo_")
                    }
                }
                val firestoreSyntheticCount = remoteSyncedPoolCount
                val mergedPool = (visibleFirestoreProfiles + localFallbackSynthetic).distinctBy { it.userId }
                val rankedDetailed = OrynCompatibilityEngine.filterAndRankDetailed(
                    account = account,
                    myProfile = myProfile,
                    candidates = mergedPool,
                    excludedUids = excluded,
                    likedByCandidateUids = incomingPendingMap.keys,
                    mutualMatchedUids = connectedMap.keys
                )
                val ranked = rankedDetailed.map { it.profile }
                val syntheticMatchCount = ranked.count { OrynFakePoolSeedData.isFakePoolUser(it.userId) }

                UiState.Success(
                    DiscoverFeedBundle(
                        account = account,
                        myProfile = myProfile,
                        perspective = perspective,
                        includeSyntheticPool = includeSyn && BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE,
                        worldwideDiscoveryOverride = worldwideOverride,
                        totalPoolCount = mergedPool.size,
                        syntheticMatchCount = syntheticMatchCount,
                        demoMatchCount = (ranked.size - syntheticMatchCount).coerceAtLeast(0),
                        firestoreSyntheticCount = firestoreSyntheticCount,
                        totalSeedablePoolCount = seedableAppPoolIds.size,
                        isLiveFirestoreSession = !isLocalSession,
                        lastFakePoolSyncError = fakePoolSyncError,
                        candidates = ranked,
                        rankedDetailsByUid = rankedDetailed.associateBy { it.profile.userId },
                        incomingLikesByUid = incomingPendingMap,
                        connectedMatchIdByPartner = connectedMap
                    )
                )
            }
            else -> UiState.Loading
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _activeMatchId = MutableStateFlow<String?>(null)
    val activeMatchId: StateFlow<String?> = _activeMatchId.asStateFlow()

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _activeMatchId
        .flatMapLatest { matchId ->
            if (matchId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else if (isLocalSession || isVirtualMatchId(matchId)) {
                _localMessagesByMatch.map { UiState.Success(it[matchId].orEmpty()) }
            } else {
                repository.observeMessages(matchId, currentUserId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(UiState.Error((firestoreError ?: error).message ?: "Unable to load messages"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _phoneOtpState = MutableStateFlow(PhoneOtpUiState())
    val phoneOtpState: StateFlow<PhoneOtpUiState> = _phoneOtpState.asStateFlow()

    private val _mapboxResults = MutableStateFlow(mapboxRepository.curatedZones)
    val mapboxResults: StateFlow<List<MapboxPlace>> = _mapboxResults.asStateFlow()

    private val _isSearchingPlaces = MutableStateFlow(false)
    val isSearchingPlaces: StateFlow<Boolean> = _isSearchingPlaces.asStateFlow()

    private val _isInitializingAccount = MutableStateFlow(!isLocalSession)
    val isInitializingAccount: StateFlow<Boolean> = _isInitializingAccount.asStateFlow()

    private val _accountInitError = MutableStateFlow<String?>(null)
    val accountInitError: StateFlow<String?> = _accountInitError.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isSyncingFakePool = MutableStateFlow(false)
    val isSyncingFakePool: StateFlow<Boolean> = _isSyncingFakePool.asStateFlow()

    private val _fakePoolSyncProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val fakePoolSyncProgress: StateFlow<Pair<Int, Int>?> = _fakePoolSyncProgress.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _bannerActionMatchId = MutableStateFlow<String?>(null)
    val bannerActionMatchId: StateFlow<String?> = _bannerActionMatchId.asStateFlow()

    private val locationThrottle = LocationUpdateThrottle()

    private val _activeMapLayers = MutableStateFlow(
        setOf(
            MapLayerType.NEARBY_PROFILES,
            MapLayerType.DATE_VENUES,
            MapLayerType.CAFES_RESTAURANTS,
            MapLayerType.PARKS_SPACES
        )
    )
    val activeMapLayers: StateFlow<Set<MapLayerType>> = _activeMapLayers.asStateFlow()

    private val _mapThemeMode = MutableStateFlow(MapStyleTheme.AUTO)
    val mapThemeMode: StateFlow<MapStyleTheme> = _mapThemeMode.asStateFlow()

    private val _mapFilters = MutableStateFlow(MapDiscoveryFilters())
    val mapFilters: StateFlow<MapDiscoveryFilters> = _mapFilters.asStateFlow()

    private val _mapVenues = MutableStateFlow<List<DateVenue>>(emptyList())
    val mapVenues: StateFlow<List<DateVenue>> = _mapVenues.asStateFlow()

    private val _isLoadingMapVenues = MutableStateFlow(false)
    val isLoadingMapVenues: StateFlow<Boolean> = _isLoadingMapVenues.asStateFlow()

    private val _activeRoutePreview = MutableStateFlow<RoutePreviewResult?>(null)
    val activeRoutePreview: StateFlow<RoutePreviewResult?> = _activeRoutePreview.asStateFlow()

    private val _isLoadingRoute = MutableStateFlow(false)
    val isLoadingRoute: StateFlow<Boolean> = _isLoadingRoute.asStateFlow()

    private val _selectedTravelMode = MutableStateFlow(TravelMode.WALKING)
    val selectedTravelMode: StateFlow<TravelMode> = _selectedTravelMode.asStateFlow()

    private val _locationPermissionState = MutableStateFlow(DeviceLocationPermissionState.DENIED)
    val locationPermissionState: StateFlow<DeviceLocationPermissionState> = _locationPermissionState.asStateFlow()

    val mapVisibleProfiles: StateFlow<List<DiscoveryProfile>> = combine(
        discoverBundleState,
        _mapFilters
    ) { bundleState, filters ->
        val bundle = (bundleState as? UiState.Success)?.data ?: return@combine emptyList()
        val effectiveAccount = bundle.account.copy(
            minAge = filters.minAge.toLong().coerceIn(18L, 99L),
            maxAge = filters.maxAge.toLong().coerceIn(filters.minAge.toLong().coerceIn(18L, 99L), 99L),
            maxDistanceKm = filters.radiusKm.toLong().coerceIn(5L, 500L),
            verifiedMembersOnly = filters.verifiedOnly || bundle.account.verifiedMembersOnly
        )
        bundle.candidates.filter { candidate ->
            if (!LocationPrivacyEngine.canDisplayProfileOnMap(effectiveAccount, bundle.myProfile, candidate)) {
                return@filter false
            }
            if (filters.selectedCityFilter.isNotBlank() &&
                !candidate.cityName.contains(filters.selectedCityFilter, ignoreCase = true)
            ) {
                return@filter false
            }
            if (filters.selectedTraditions.isNotEmpty() &&
                candidate.faith !in filters.selectedTraditions
            ) {
                return@filter false
            }
            if (filters.selectedInterests.isNotEmpty() &&
                candidate.lifestyleTags.none { it in filters.selectedInterests }
            ) {
                return@filter false
            }
            if (filters.minCompatibilityPercent > 0) {
                val score = OrynCompatibilityEngine.evaluate(
                    effectiveAccount,
                    bundle.myProfile,
                    candidate
                ).scorePercent
                if (score < filters.minCompatibilityPercent) return@filter false
            }
            true
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private var countdownJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.Default) {
            ReligiousOntologyRegistry.defaultRegistry
        }
        if (isLocalSession) {
            seedLocalSession(initialDemoPersona ?: DemoPersona.CUSTOM, signUpDraft)
        } else {
            initializeRemoteSession()
            viewModelScope.launch {
                accountState.collect { state ->
                    val acc = (state as? UiState.Success)?.data ?: return@collect
                    if (acc.idVerified && _idTelemetry.value.status != "verified") {
                        val docType = IdDocumentType.entries.firstOrNull {
                            it.name.equals(acc.verifiedDocType, ignoreCase = true)
                        } ?: IdDocumentType.NATIONAL_ID
                        _idTelemetry.update {
                            it.copy(
                                documentType = docType,
                                frontCaptured = true,
                                backCaptured = true,
                                selfieCaptured = true,
                                status = "verified"
                            )
                        }
                    }
                    if (acc.phoneVerified && !_phoneOtpState.value.verified) {
                        _phoneOtpState.update {
                            it.copy(
                                phoneNumber = acc.phoneNumber.ifBlank { it.phoneNumber },
                                channel = acc.phoneChannel.ifBlank { it.channel },
                                verified = true,
                                sandboxOtpHint = null
                            )
                        }
                    } else if (acc.phoneNumber.isNotBlank() && seededPhone.isBlank() && !_phoneOtpState.value.verified) {
                        _phoneOtpState.update {
                            it.copy(
                                phoneNumber = acc.phoneNumber,
                                channel = acc.phoneChannel.ifBlank { it.channel }
                            )
                        }
                    }
                    if (acc.mapThemeMode.isNotBlank()) {
                        _mapThemeMode.value = MapStyleTheme.fromKey(acc.mapThemeMode)
                    }
                    _mapFilters.update { cur ->
                        if (cur.radiusKm == 48 && acc.maxDistanceKm in 5L..500L) {
                            cur.copy(
                                radiusKm = acc.maxDistanceKm.toInt(),
                                minAge = acc.minAge.toInt(),
                                maxAge = acc.maxAge.toInt(),
                                verifiedOnly = acc.verifiedMembersOnly
                            )
                        } else cur
                    }
                }
            }
        }
        val initialPhone = PhoneNumberFormatter.normalizeToE164(seededPhone) ?: "+447700900123"
        val issued = phoneHelper.issueSandboxOtp(initialPhone)
        if (issued != null) {
            _phoneOtpState.value = PhoneOtpUiState(
                phoneNumber = initialPhone,
                channel = "sms",
                verificationId = issued.first,
                sandboxOtpHint = issued.second,
                codeSent = true,
                countdownSeconds = 45,
                allowFakeNumberTesting = true
            )
            startCountdown()
        }
    }

    fun retrySync() {
        if (isLocalSession) return
        initializeRemoteSession()
    }

    private fun initializeRemoteSession() {
        if (isLocalSession) return
        viewModelScope.launch {
            _isInitializingAccount.value = true
            _accountInitError.value = null
            val initRes = repository.ensureAccountInitialized(
                email = seededEmail,
                displayName = initialDisplayNameArg,
                phoneNumber = seededPhone,
                signUpDraft = initialSignUpDraft
            )
            initRes.onFailure { err ->
                val detail = err.localizedMessage ?: "Failed to initialize Cloud Firestore account"
                _accountInitError.value = detail
                _bannerMessage.value = detail
            }
            _isInitializingAccount.value = false
            if (initRes.isSuccess && BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE) {
                syncFakePoolToFirestoreInternal(
                    announceIfAlreadySynced = false,
                    regenerateRandom = false
                )
            }
        }
    }

    private fun seedLocalSession(persona: DemoPersona, draft: SignUpDraft?) {
        _activePersona.value = persona
        val profile = when (persona) {
            DemoPersona.MAYA -> OrynDemoSeedData.mayaProfile()
            DemoPersona.OMAR -> OrynDemoSeedData.omarProfile()
            DemoPersona.CUSTOM -> {
                val resolvedGender = draft?.gender?.takeIf { it.isNotBlank() } ?: "Woman"
                val resolvedNationalities = draft?.nationalities?.filter { it.isNotBlank() }?.ifEmpty {
                    listOf(draft.countryIso3.ifBlank { "GBR" })
                } ?: listOf("GBR")
                val resolvedNativeLang = draft?.nativeLanguage?.takeIf { it.isNotBlank() } ?: "English"
                val resolvedSpokenLangs = draft?.spokenLanguages?.filter { it.isNotBlank() }.orEmpty()
                val resolvedMarriageIntention = draft?.marriageIntention?.takeIf { it.isNotBlank() }
                    ?: com.example.domain.catalog.OrynFaithCatalog.marriageIntentionOptions.first()
                DiscoveryProfile(
                    userId = fallbackUid,
                    displayName = seededName,
                    age = (draft?.age ?: 28L).coerceIn(18L, 99L),
                    dateOfBirthIso = draft?.dateOfBirthIso ?: "1998-03-28",
                    gender = resolvedGender,
                    interestedIn = defaultInterestedInForGender(resolvedGender),
                    maritalStatus = draft?.relationshipStatus?.takeIf { it.isNotBlank() } ?: "Single",
                    faith = "Islam",
                    faithBranch = "Sunni",
                    schoolOfThought = "Hanafi",
                    hijabStatus = if (resolvedGender.equals("Man", ignoreCase = true) || resolvedGender.equals("Male", ignoreCase = true)) {
                        ""
                    } else {
                        draft?.hijabStatus?.takeIf { it.isNotBlank() }
                            ?: com.example.domain.catalog.OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED
                    },
                    hasChildren = draft?.hasChildren ?: false,
                    childrenCount = if (draft?.hasChildren == true) draft.childrenCount else 0,
                    willingToMarryWithChildren = draft?.willingToMarryWithChildren?.ifBlank { "Open" } ?: "Open",
                    primaryNationality = resolvedNationalities.firstOrNull() ?: "GBR",
                    nationalities = resolvedNationalities,
                    originGeo = draft?.originGeo?.takeIf { it.hasAny() }
                        ?: com.example.domain.catalog.GeoAddressTier(
                            countryIso3 = draft?.countryIso3 ?: "GBR",
                            countryName = draft?.countryName ?: "United Kingdom"
                        ),
                    residenceGeo = draft?.residenceGeo?.takeIf { it.hasAny() }
                        ?: com.example.domain.catalog.GeoAddressTier(
                            countryIso3 = draft?.countryIso3 ?: "GBR",
                            countryName = draft?.countryName ?: "United Kingdom",
                            city = seededCity,
                            district = seededCoords.third
                        ),
                    nativeLanguage = resolvedNativeLang,
                    spokenLanguages = resolvedSpokenLangs,
                    languagePreferences = (listOf(resolvedNativeLang) + resolvedSpokenLangs).distinct(),
                    marriageIntention = resolvedMarriageIntention,
                    datingIntentions = resolvedMarriageIntention,
                    cityName = seededCity,
                    neighborhoodName = seededCoords.third,
                    latitude = seededCoords.first,
                    longitude = seededCoords.second,
                    photoUrl = if (resolvedGender.equals("Man", ignoreCase = true) || resolvedGender.equals("Male", ignoreCase = true)) {
                        "drawable://img_omar_portrait"
                    } else {
                        "drawable://img_maya_portrait"
                    },
                    phoneVerified = seededPhone.isNotBlank(),
                    discoverable = true
                )
            }
        }
        val account = if (persona != DemoPersona.CUSTOM) {
            OrynDemoSeedData.demoAccountFor(persona, profile)
        } else {
            UserAccount(
                userId = fallbackUid,
                email = seededEmail,
                phoneNumber = seededPhone,
                phoneVerified = seededPhone.isNotBlank(),
                countryIso3 = draft?.countryIso3 ?: "GBR",
                countryName = draft?.countryName ?: "United Kingdom",
                dialCode = draft?.dialCode ?: "+44",
                latitude = seededCoords.first,
                longitude = seededCoords.second,
                cityName = seededCity,
                neighborhoodName = seededCoords.third,
                minAge = (draft?.minAge ?: 25L).coerceIn(18L, 99L),
                maxAge = (draft?.maxAge ?: 38L).coerceIn((draft?.minAge ?: 25L).coerceIn(18L, 99L), 99L),
                datingPreferences = draft?.datingPreferences ?: DatingPreferences(),
                onboardingComplete = false
            )
        }
        _localAccount.value = account
        _localProfile.value = profile
        _localLikes.value = OrynDemoSeedData.seededLikesFor(profile.userId, profile)
        val (matches, msgs) = OrynDemoSeedData.seededMatchesFor(profile.userId, profile)
        _localMatches.value = matches
        _localMessagesByMatch.value = msgs
        _chessByMatch.value = matches.associate { it.id to ChessGameState() }
        if (persona != DemoPersona.CUSTOM) {
            _idTelemetry.value = IdVerificationTelemetry(
                documentType = IdDocumentType.NATIONAL_ID,
                frontCaptured = true,
                backCaptured = true,
                selfieCaptured = true,
                status = "verified"
            )
        }
    }

    fun switchDemoPersona(persona: DemoPersona) {
        if (!isLocalSession) return
        _activeMatchId.value = null
        _discoverHistory.value = emptyList()
        OrynCompatibilityEngine.invalidateAllCachedScores()
        seedLocalSession(persona, null)
        _bannerMessage.value = "Switched interactive demo to ${persona.displayLabel}"
    }

    fun clearBanner() {
        _bannerMessage.value = null
        _bannerActionMatchId.value = null
    }

    fun syncFakePoolToFirestoreNow(regenerateRandom: Boolean = false) {
        if (isLocalSession || _isSyncingFakePool.value) return
        viewModelScope.launch {
            syncFakePoolToFirestoreInternal(
                announceIfAlreadySynced = true,
                regenerateRandom = regenerateRandom
            )
        }
    }

    private suspend fun syncFakePoolToFirestoreInternal(
        announceIfAlreadySynced: Boolean,
        regenerateRandom: Boolean = false
    ) {
        if (isLocalSession) return
        _isSyncingFakePool.value = true
        _lastFakePoolSyncError.value = null
        _fakePoolSyncProgress.value = 0 to OrynFakePoolSeedData.RANDOM_POOL_SIZE
        try {
            if ((accountState.value as? UiState.Success)?.data == null) {
                repository.ensureAccountInitialized(
                    seededEmail,
                    initialDisplayNameArg,
                    seededPhone,
                    initialSignUpDraft
                )
            }
            repository.seedFakePoolUsersToFirestore(
                regenerateRandom = regenerateRandom,
                onProgress = { done, total ->
                    _fakePoolSyncProgress.value = done to total
                }
            )
                .onSuccess { res ->
                    if (BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE) {
                        _includeSyntheticPool.value = true
                    }
                    if (!res.lastError.isNullOrBlank() && res.failedCount > 0) {
                        _lastFakePoolSyncError.value = "Seeded ${res.seededCount}, failed ${res.failedCount}: ${res.lastError}"
                        _bannerMessage.value = "Generated ${res.seededCount}, failed ${res.failedCount}: ${res.lastError}"
                    } else if (res.seededCount > 0) {
                        _lastFakePoolSyncError.value = null
                        val verb = if (regenerateRandom) "Regenerated" else "Generated"
                        _bannerMessage.value = "$verb ${res.seededCount} random users in Firestore /profiles (${res.seededCount + res.alreadyPresentCount}/${res.totalCount})"
                    } else if (announceIfAlreadySynced) {
                        _lastFakePoolSyncError.value = null
                        _bannerMessage.value = "All ${res.alreadyPresentCount}/${res.totalCount} random pool users are synced in Firestore /profiles"
                    }
                }
                .onFailure { err ->
                    val detail = err.localizedMessage ?: err::class.simpleName ?: "Permission or network error"
                    _lastFakePoolSyncError.value = detail
                    _bannerMessage.value = "Cloud Firestore sync error: $detail"
                }
        } finally {
            _isSyncingFakePool.value = false
            _fakePoolSyncProgress.value = null
        }
    }

    fun openMatchChat(matchId: String?) {
        _activeMatchId.value = matchId
        if (!matchId.isNullOrBlank()) {
            _localMatches.update { list ->
                list.map { if (it.id == matchId) it.copy(unreadCount = 0) else it }
            }
            if (!_chessByMatch.value.containsKey(matchId)) {
                _chessByMatch.update { it + (matchId to ChessGameState()) }
            }
            if (!isLocalSession && !isVirtualMatchId(matchId)) {
                val remoteMatch = (matchesState.value as? UiState.Success)?.data?.firstOrNull { it.id == matchId }
                if (remoteMatch != null && remoteMatch.unreadCount > 0 && remoteMatch.lastSenderUid != currentUserId) {
                    viewModelScope.launch {
                        repository.markMatchRead(matchId)
                    }
                }
            }
        }
    }

    // ID Verification & Simulated Camera Telemetry
    fun selectIdDocumentType(type: IdDocumentType) {
        _idTelemetry.update {
            it.copy(
                documentType = type,
                capturingBackSide = false,
                frontCaptured = false,
                backCaptured = false,
                status = "unverified"
            )
        }
    }

    fun toggleLowLightSimulation() {
        _idTelemetry.update { cur ->
            val low = !cur.simulateLowLightIssue
            cur.copy(
                simulateLowLightIssue = low,
                lightingScore = if (low) 0.42f else 0.94f,
                glareScore = if (low) 0.38f else 0.08f,
                distanceAligned = !low,
                mrzOrBarcodeDetected = !low
            )
        }
    }

    fun captureIdScannerSide() {
        val current = _idTelemetry.value
        if (current.simulateLowLightIssue) {
            _bannerMessage.value = "Adjust ambient lighting & reduce glare before capturing."
            return
        }
        if (!current.frontCaptured) {
            val doneImmediately = !current.documentType.requiresBackSide
            _idTelemetry.update {
                it.copy(
                    frontCaptured = true,
                    capturingBackSide = current.documentType.requiresBackSide,
                    backCaptured = doneImmediately,
                    status = if (doneImmediately) "verified" else "pending_review"
                )
            }
            if (doneImmediately) {
                markLocalIdVerified(current.documentType)
            } else {
                _bannerMessage.value = "Front captured. Now flip to scan the back side."
            }
        } else if (current.documentType.requiresBackSide && !current.backCaptured) {
            _idTelemetry.update {
                it.copy(backCaptured = true, capturingBackSide = false, status = "verified")
            }
            markLocalIdVerified(current.documentType)
        }
    }

    fun markSelfieVerified() {
        _idTelemetry.update { it.copy(selfieCaptured = true) }
        _bannerMessage.value = "Liveness selfie aligned & encrypted"
        if (!isLocalSession) {
            val current = _idTelemetry.value
            viewModelScope.launch {
                repository.updateVerificationStatus(
                    idVerified = current.status == "verified",
                    verifiedDocType = current.documentType.name.lowercase(),
                    photoVerified = true
                )
            }
        }
    }

    private fun markLocalIdVerified(type: IdDocumentType) {
        if (isLocalSession) {
            _localAccount.update { it?.copy(idVerified = true, verifiedDocType = type.name.lowercase()) }
            _localProfile.update { it?.copy(idVerified = true, photoVerified = true) }
            _bannerMessage.value = "${type.label} verified via 256-bit vault!"
            return
        }
        viewModelScope.launch {
            repository.updateVerificationStatus(
                idVerified = true,
                verifiedDocType = type.name.lowercase(),
                photoVerified = true
            ).onSuccess {
                _bannerMessage.value = "${type.label} verified & synced to Cloud Firestore!"
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to sync verification status"
            }
        }
    }

    // Phone OTP
    fun updatePhoneDraft(phone: String) { _phoneOtpState.update { it.copy(phoneNumber = phone, errorMessage = null) } }
    fun setFakeNumberTestingMode(enabled: Boolean) { _phoneOtpState.update { it.copy(allowFakeNumberTesting = enabled, errorMessage = null) } }
    fun updatePhoneChannel(channel: String) {
        val current = _phoneOtpState.value
        val targetPhone = PhoneNumberFormatter.normalizeToE164(current.phoneNumber) ?: "+447700900123"
        val issued = phoneHelper.issueSandboxOtp(targetPhone)
        _phoneOtpState.update {
            it.copy(
                channel = channel,
                phoneNumber = targetPhone,
                verificationId = issued?.first ?: it.verificationId,
                sandboxOtpHint = issued?.second ?: it.sandboxOtpHint,
                codeSent = true,
                otpCode = "",
                errorMessage = null
            )
        }
        startCountdown()
        _bannerMessage.value = "Verification code sent via ${channel.replaceFirstChar(Char::uppercase)}"
    }
    fun updatePhoneAndIssueSandboxOtp(newPhone: String) {
        val normalized = PhoneNumberFormatter.normalizeToE164(newPhone)
        if (normalized == null) {
            _phoneOtpState.update { it.copy(errorMessage = "Enter a valid phone number.") }
            return
        }
        val issued = phoneHelper.issueSandboxOtp(normalized)
        _phoneOtpState.update {
            it.copy(
                phoneNumber = normalized,
                verificationId = issued?.first,
                sandboxOtpHint = issued?.second,
                codeSent = issued != null,
                otpCode = "",
                errorMessage = null
            )
        }
        if (isLocalSession) {
            _localAccount.update { it?.copy(phoneNumber = normalized) }
        }
        startCountdown()
        _bannerMessage.value = "Updated number & sent code to $normalized"
    }
    fun updateOtpCode(code: String) {
        _phoneOtpState.update { it.copy(otpCode = code.filter(Char::isDigit).take(6), errorMessage = null) }
    }

    fun sendPhoneOtp(activity: Activity) {
        val current = _phoneOtpState.value
        val normalized = PhoneNumberFormatter.normalizeToE164(current.phoneNumber)
        if (normalized == null) {
            _phoneOtpState.update { it.copy(errorMessage = "Enter a valid phone number (e.g. +44 7700 900123 or 555-0199).") }
            return
        }
        _phoneOtpState.update { it.copy(isSending = true, sandboxOtpHint = null, errorMessage = null) }
        phoneHelper.sendOtpCode(
            activity = activity,
            phoneNumber = normalized,
            resendToken = current.resendToken,
            bypassAppVerificationForTesting = current.allowFakeNumberTesting,
            forceSandboxMode = isLocalSession || current.allowFakeNumberTesting,
            onCodeSent = { vId, token ->
                _phoneOtpState.update {
                    it.copy(isSending = false, codeSent = true, verificationId = vId, resendToken = token, sandboxOtpHint = null)
                }
                startCountdown()
            },
            onSandboxCodeSent = { vId, demoCode ->
                _phoneOtpState.update {
                    it.copy(isSending = false, codeSent = true, verificationId = vId, sandboxOtpHint = demoCode)
                }
                startCountdown()
            },
            onAutoVerified = { credential ->
                viewModelScope.launch {
                    val res = phoneHelper.linkPhoneCredential(credential)
                    if (res.isSuccess) {
                        repository.markPhoneVerified(normalized, current.channel)
                        _phoneOtpState.update { it.copy(isSending = false, verified = true, codeSent = true) }
                        _bannerMessage.value = "Phone verified automatically"
                    } else {
                        _phoneOtpState.update { it.copy(isSending = false, errorMessage = res.exceptionOrNull()?.localizedMessage) }
                    }
                }
            },
            onVerificationFailed = { err -> _phoneOtpState.update { it.copy(isSending = false, errorMessage = err) } }
        )
    }

    fun verifyOtpCode(onVerified: () -> Unit = {}) {
        val state = _phoneOtpState.value
        val vId = state.verificationId ?: run {
            _phoneOtpState.update { it.copy(errorMessage = "Request a verification code first.") }
            return
        }
        if (state.otpCode.length != 6) {
            _phoneOtpState.update { it.copy(errorMessage = "Enter all 6 digits of your verification code.") }
            return
        }
        val normalized = PhoneNumberFormatter.normalizeToE164(state.phoneNumber) ?: state.phoneNumber.trim()
        _phoneOtpState.update { it.copy(isVerifying = true, errorMessage = null) }
        viewModelScope.launch {
            if (phoneHelper.isSandboxVerification(vId)) {
                phoneHelper.verifySandboxOtp(vId, state.otpCode).onSuccess { verifiedPhone ->
                    if (isLocalSession) {
                        _localAccount.update { it?.copy(phoneNumber = verifiedPhone, phoneChannel = state.channel, phoneVerified = true) }
                        _localProfile.update { it?.copy(phoneVerified = true) }
                    } else {
                        repository.markPhoneVerified(verifiedPhone, state.channel)
                    }
                    _phoneOtpState.update { it.copy(isVerifying = false, verified = true, sandboxOtpHint = null) }
                    _bannerMessage.value = "Verified $verifiedPhone via ${state.channel.uppercase()}"
                    onVerified()
                }.onFailure { err ->
                    _phoneOtpState.update { it.copy(isVerifying = false, errorMessage = err.localizedMessage ?: "Incorrect code.") }
                }
                return@launch
            }
            val credential = PhoneAuthProvider.getCredential(vId, state.otpCode)
            val result = phoneHelper.linkPhoneCredential(credential)
            if (result.isSuccess) {
                repository.markPhoneVerified(normalized, state.channel)
                _phoneOtpState.update { it.copy(isVerifying = false, verified = true) }
                _bannerMessage.value = "Phone number verified & secured"
                onVerified()
            } else {
                _phoneOtpState.update { it.copy(isVerifying = false, errorMessage = result.exceptionOrNull()?.localizedMessage) }
            }
        }
    }

    fun saveUnverifiedContactPhone(onSaved: () -> Unit = {}) {
        val state = _phoneOtpState.value
        val normalized = PhoneNumberFormatter.normalizeToE164(state.phoneNumber) ?: return
        if (isLocalSession) {
            _localAccount.update { it?.copy(phoneNumber = normalized, phoneChannel = state.channel, phoneVerified = false) }
            onSaved()
            return
        }
        viewModelScope.launch {
            _phoneOtpState.update { it.copy(isSavingContact = true) }
            val res = repository.saveContactPhoneNumber(normalized, state.channel)
            _phoneOtpState.update { it.copy(isSavingContact = false) }
            if (res.isSuccess) onSaved()
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (sec in 45 downTo 0) {
                _phoneOtpState.update { it.copy(countdownSeconds = sec) }
                if (sec > 0) delay(1000L)
            }
        }
    }

    fun searchMapboxPlaces(query: String) {
        viewModelScope.launch {
            _isSearchingPlaces.value = true
            _mapboxResults.value = mapboxRepository.searchPlaces(query)
            _isSearchingPlaces.value = false
        }
    }

    fun resolveDeviceGpsLocation(context: Context, onResolved: (MapboxPlace) -> Unit) {
        viewModelScope.launch {
            _isSearchingPlaces.value = true
            _locationPermissionState.value = mapboxRepository.checkPermissionAndServiceState(context)
            val res = mapboxRepository.fetchCurrentDevicePlace(context)
            _isSearchingPlaces.value = false
            res.onSuccess {
                onResolved(it)
                _bannerMessage.value = "Privacy halo centered on ${it.cityName}"
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Unable to fetch GPS location"
            }
        }
    }

    fun refreshLocationPermissionState(context: Context) {
        _locationPermissionState.value = mapboxRepository.checkPermissionAndServiceState(context)
    }

    fun toggleMapLayer(layer: MapLayerType) {
        _activeMapLayers.update { cur ->
            if (layer in cur && cur.size > 1) cur - layer else if (layer in cur) cur else cur + layer
        }
    }

    fun setMapTheme(theme: MapStyleTheme) {
        _mapThemeMode.value = theme
        val currentAcc = _localAccount.value
            ?: (accountState.value as? UiState.Success)?.data
        if (isLocalSession) {
            _localAccount.update { it?.copy(mapThemeMode = theme.key) }
        } else if (currentAcc != null) {
            viewModelScope.launch {
                repository.updateMapDiscoverySettings(currentAcc.mapDiscoveryEnabled, theme.key)
            }
        }
    }

    fun updateMapFilters(filters: MapDiscoveryFilters) {
        _mapFilters.value = filters
    }

    fun toggleMapDiscoveryOptIn(enabled: Boolean) {
        if (isLocalSession) {
            _localAccount.update { it?.copy(mapDiscoveryEnabled = enabled) }
            _localProfile.update { it?.copy(mapDiscoveryEnabled = enabled) }
            _bannerMessage.value = if (enabled) "Map discovery zone active" else "Hidden from discovery map (List & Deck unaffected)"
            return
        }
        viewModelScope.launch {
            val themeKey = _mapThemeMode.value.key
            repository.updateMapDiscoverySettings(enabled, themeKey)
                .onSuccess {
                    _bannerMessage.value = if (enabled) "Map discovery zone active" else "Hidden from discovery map"
                }
                .onFailure {
                    _bannerMessage.value = it.localizedMessage ?: "Could not update map privacy"
                }
        }
    }

    fun loadDateVenuesForViewport(
        centerLat: Double,
        centerLon: Double,
        cityName: String,
        category: VenueCategory? = null,
        searchQuery: String = "",
        force: Boolean = false
    ) {
        if (!force && !locationThrottle.canExecuteViewportQuery() && _mapVenues.value.isNotEmpty()) {
            return
        }
        viewModelScope.launch {
            _isLoadingMapVenues.value = true
            val venues = mapboxRepository.discoverDateVenues(
                centerLat = centerLat,
                centerLon = centerLon,
                cityName = cityName,
                category = category,
                searchQuery = searchQuery
            )
            _mapVenues.value = venues
            _isLoadingMapVenues.value = false
        }
    }

    fun refreshViewportProfiles(
        centerLat: Double,
        centerLon: Double,
        radiusKm: Int
    ) {
        if (isLocalSession) return
        if (!locationThrottle.canExecuteViewportQuery()) return
        viewModelScope.launch {
            repository.fetchDiscoverableProfilesNearGeohash(centerLat, centerLon, radiusKm)
                .onSuccess { fetched ->
                    if (fetched.isNotEmpty()) {
                        _viewportSpatialProfiles.update { existing ->
                            (existing + fetched).distinctBy { it.userId }
                        }
                    }
                }
        }
    }

    fun toggleFavoriteVenue(venue: DateVenue) {
        val account = _localAccount.value
            ?: (accountState.value as? UiState.Success)?.data
            ?: return
        val existing = account.favoriteVenues
        val isSaved = existing.any { it.venueId == venue.id }
        val updated = if (isSaved) {
            existing.filterNot { it.venueId == venue.id }
        } else {
            (listOf(venue.toSavedVenue()) + existing).distinctBy { it.venueId }.take(20)
        }
        if (isLocalSession) {
            _localAccount.update { it?.copy(favoriteVenues = updated) }
            _bannerMessage.value = if (isSaved) "Removed ${venue.name} from Saved Places" else "Saved ${venue.name} to Favorite Places"
            return
        }
        viewModelScope.launch {
            repository.saveFavoriteVenues(updated)
                .onSuccess {
                    _bannerMessage.value = if (isSaved) "Removed ${venue.name} from Saved Places" else "Saved ${venue.name} to Favorite Places"
                }
                .onFailure {
                    _bannerMessage.value = it.localizedMessage ?: "Failed to update saved venues"
                }
        }
    }

    fun previewRouteToVenue(
        originLat: Double,
        originLon: Double,
        venue: DateVenue,
        travelMode: TravelMode = _selectedTravelMode.value
    ) {
        _selectedTravelMode.value = travelMode
        viewModelScope.launch {
            _isLoadingRoute.value = true
            val route = mapboxRepository.fetchRoutePreview(originLat, originLon, venue, travelMode)
            _activeRoutePreview.value = route
            _isLoadingRoute.value = false
        }
    }

    fun setTravelMode(
        mode: TravelMode,
        originLat: Double,
        originLon: Double,
        currentVenue: DateVenue?
    ) {
        _selectedTravelMode.value = mode
        if (currentVenue != null) {
            previewRouteToVenue(originLat, originLon, currentVenue, mode)
        }
    }

    fun clearRoutePreview() {
        _activeRoutePreview.value = null
    }

    fun proposeDateVenueInChat(
        match: MatchThread,
        venue: DateVenue,
        proposedTimeLabel: String,
        note: String,
        planStatus: String = "proposed",
        onSent: () -> Unit = {}
    ) {
        val cleanTime = proposedTimeLabel.trim().ifBlank { "This Saturday, 4:00 PM" }
        val cleanNote = note.trim().ifBlank {
            "How about meeting at ${venue.name} (${venue.neighborhood.ifBlank { venue.cityName }}) around $cleanTime?"
        }
        if (isLocalSession || isVirtualMatchId(match.id)) {
            val now = Timestamp(Date())
            val msg = ChatMessage(
                id = nextLocalMessageId("date"),
                senderUid = currentUserId,
                participantUids = match.participantUids,
                text = cleanNote,
                messageType = "date_plan",
                datePlanVenueId = venue.id,
                datePlanVenueName = venue.name,
                datePlanVenueCategory = venue.category.key,
                datePlanAddress = venue.address,
                datePlanLat = venue.latitude,
                datePlanLon = venue.longitude,
                datePlanTimeLabel = cleanTime,
                datePlanStatus = planStatus,
                createdAt = now
            )
            _localMessagesByMatch.update { cur -> cur + (match.id to (cur[match.id].orEmpty() + msg)) }
            _localMatches.update { list ->
                list.map {
                    if (it.id == match.id) it.copy(
                        lastMessage = "Date plan: ${venue.name}",
                        lastSenderUid = currentUserId,
                        unreadCount = 0,
                        lastMessageAt = now
                    ) else it
                }
            }
            _bannerActionMatchId.value = match.id
            _bannerMessage.value = "Date invitation at ${venue.name} sent to ${match.partnerName(currentUserId)}"
            onSent()
            viewModelScope.launch {
                delay(750L)
                val partnerUid = match.partnerUid(currentUserId)
                val replyText = if (planStatus == "accepted") {
                    "Looking forward to meeting you at ${venue.name}!"
                } else {
                    "${venue.name} looks lovely and easy to reach! $cleanTime works great for me."
                }
                val replyTime = Timestamp(Date())
                val replyMsg = ChatMessage(
                    id = nextLocalMessageId("date_reply"),
                    senderUid = partnerUid,
                    participantUids = match.participantUids,
                    text = replyText,
                    messageType = "date_plan",
                    datePlanVenueId = venue.id,
                    datePlanVenueName = venue.name,
                    datePlanVenueCategory = venue.category.key,
                    datePlanAddress = venue.address,
                    datePlanLat = venue.latitude,
                    datePlanLon = venue.longitude,
                    datePlanTimeLabel = cleanTime,
                    datePlanStatus = "accepted",
                    createdAt = replyTime
                )
                _localMessagesByMatch.update { cur -> cur + (match.id to (cur[match.id].orEmpty() + replyMsg)) }
                _localMatches.update { list ->
                    list.map {
                        if (it.id == match.id) it.copy(
                            lastMessage = "Confirmed: ${venue.name}",
                            lastSenderUid = partnerUid,
                            unreadCount = if (_activeMatchId.value == match.id) 0 else it.unreadCount + 1,
                            lastMessageAt = replyTime
                        ) else it
                    }
                }
            }
            return
        }
        viewModelScope.launch {
            repository.sendDatePlanMessage(match, venue, cleanTime, cleanNote, planStatus)
                .onSuccess {
                    _bannerActionMatchId.value = match.id
                    _bannerMessage.value = "Date plan at ${venue.name} shared"
                    onSent()
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Could not share date plan"
                }
        }
    }

    fun reportCandidateAndBlock(targetUid: String, reason: String) {
        val account = _localAccount.value
            ?: (accountState.value as? UiState.Success)?.data
            ?: return
        if (isLocalSession) {
            _localAccount.update { acc ->
                acc?.copy(
                    blockedUids = (acc.blockedUids + targetUid).distinct(),
                    reportedUids = (acc.reportedUids + targetUid).distinct()
                )
            }
            _bannerMessage.value = "Safety report logged ($reason) and profile blocked."
            return
        }
        viewModelScope.launch {
            repository.reportAndBlockProfile(targetUid, account.blockedUids, account.reportedUids)
                .onSuccess {
                    _bannerMessage.value = "Safety report logged ($reason) and member hidden."
                }
                .onFailure {
                    _bannerMessage.value = it.localizedMessage ?: "Unable to submit report"
                }
        }
    }

    fun completeOnboarding(account: UserAccount, profile: DiscoveryProfile) {
        OrynCompatibilityEngine.invalidateScoresForUser(account.userId.ifBlank { currentUserId })
        val verifiedPhone = account.phoneVerified || _phoneOtpState.value.verified
        val idDone = _idTelemetry.value.status == "verified" || account.idVerified
        val finalAccount = account.copy(phoneVerified = verifiedPhone, idVerified = idDone, onboardingComplete = true)
        val finalProfile = profile.copy(phoneVerified = verifiedPhone, idVerified = idDone, discoverable = !account.discreetMode)
        if (isLocalSession) {
            _localAccount.value = finalAccount
            _localProfile.value = finalProfile
            if (_activePersona.value == DemoPersona.CUSTOM || _localLikes.value.isEmpty()) {
                _localLikes.value = OrynDemoSeedData.seededLikesFor(finalProfile.userId, finalProfile)
            }
            if (_activePersona.value == DemoPersona.CUSTOM || _localMatches.value.isEmpty()) {
                val (m, msgs) = OrynDemoSeedData.seededMatchesFor(finalProfile.userId, finalProfile)
                _localMatches.value = m
                _localMessagesByMatch.value = msgs
                _chessByMatch.value = m.associate { it.id to ChessGameState() }
            }
            _bannerMessage.value = "Welcome to Oryn. Your intentional profile is live."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveOnboardingProfile(finalAccount, finalProfile)
            _isSaving.value = false
            res.onSuccess { _bannerMessage.value = "Welcome to Oryn. Your intentional profile is live." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to save profile" }
        }
    }

    fun updateAccountAndProfile(
        updatedAccount: UserAccount,
        updatedProfile: DiscoveryProfile,
        bannerFeedback: String? = "Profile & privacy preferences saved"
    ) {
        OrynCompatibilityEngine.invalidateScoresForUser(updatedAccount.userId.ifBlank { currentUserId })
        val effectiveDiscoverable = !updatedAccount.discreetMode && !updatedAccount.sanctuaryBreak
        val syncedProfile = updatedProfile.copy(discoverable = effectiveDiscoverable)
        if (updatedAccount.mapThemeMode.isNotBlank()) {
            _mapThemeMode.value = MapStyleTheme.fromKey(updatedAccount.mapThemeMode)
        }
        _mapFilters.update { cur ->
            cur.copy(
                radiusKm = updatedAccount.maxDistanceKm.toInt().coerceIn(5, 500),
                minAge = updatedAccount.minAge.toInt().coerceIn(18, 99),
                maxAge = updatedAccount.maxAge.toInt().coerceIn(updatedAccount.minAge.toInt().coerceIn(18, 99), 99)
            )
        }
        if (isLocalSession) {
            _localAccount.value = updatedAccount
            _localProfile.value = syncedProfile
            if (!bannerFeedback.isNullOrBlank()) {
                _bannerMessage.value = bannerFeedback
            }
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveOnboardingProfile(updatedAccount, syncedProfile)
            _isSaving.value = false
            res.onSuccess {
                if (!bannerFeedback.isNullOrBlank()) {
                    _bannerMessage.value = bannerFeedback
                }
            }.onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not save preferences" }
        }
    }

    fun updateDatingPreferences(
        datingPreferences: DatingPreferences,
        bannerFeedback: String? = "Dating preferences saved",
        minAge: Long? = null,
        maxAge: Long? = null
    ) {
        OrynCompatibilityEngine.invalidateScoresForUser(currentUserId)
        val safeMin = minAge?.coerceIn(18L, 99L)
        val safeMax = if (safeMin != null && maxAge != null) maxAge.coerceIn(safeMin, 99L) else null
        if (isLocalSession) {
            _localAccount.update { current ->
                current?.copy(
                    datingPreferences = datingPreferences,
                    minAge = safeMin ?: current.minAge,
                    maxAge = safeMax ?: current.maxAge
                )
            }
            if (!bannerFeedback.isNullOrBlank()) {
                _bannerMessage.value = bannerFeedback
            }
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveDatingPreferences(datingPreferences, safeMin, safeMax)
            _isSaving.value = false
            res.onSuccess {
                if (!bannerFeedback.isNullOrBlank()) {
                    _bannerMessage.value = bannerFeedback
                }
            }.onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not save dating preferences" }
        }
    }

    fun updateMasterKey(currentAccount: UserAccount, currentProfile: DiscoveryProfile) {
        val updated = currentAccount.copy(masterKeyUpdatedLabel = "Updated just now")
        updateAccountAndProfile(updated, currentProfile, "Master key updated & encrypted")
    }

    fun submitConciergeRequest(subject: String) {
        val clean = subject.trim().ifBlank { "General sanctuary inquiry" }
        _bannerMessage.value = "Concierge ticket received: \"$clean\". Dedicated team will reply shortly."
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    fun passCandidate(targetUid: String, currentPassed: List<String>) {
        _discoverHistory.update { (it.filterNot { id -> id == targetUid } + targetUid).takeLast(50) }
        if (isLocalSession) {
            _localAccount.update { it?.copy(passedUids = (currentPassed + targetUid).distinct()) }
            return
        }
        viewModelScope.launch { repository.passProfile(targetUid, currentPassed) }
    }

    fun recordDiscoverHistory(candidateUid: String) {
        _discoverHistory.update { (it.filterNot { id -> id == candidateUid } + candidateUid).takeLast(50) }
    }

    fun returnToLastProfile(
        currentPassed: List<String>,
        onRestored: (String) -> Unit
    ) {
        val stack = _discoverHistory.value
        val lastUid = stack.lastOrNull() ?: return
        _discoverHistory.value = stack.dropLast(1)
        if (lastUid in currentPassed) {
            if (isLocalSession) {
                _localAccount.update { acc ->
                    acc?.copy(passedUids = acc.passedUids.filterNot { it == lastUid })
                }
            } else {
                viewModelScope.launch { repository.unpassProfile(lastUid, currentPassed) }
            }
        }
        onRestored(lastUid)
    }

    fun connectWithIntention(
        myProfile: DiscoveryProfile,
        targetProfile: DiscoveryProfile,
        note: String,
        interactionType: String = "prompt_reply",
        promptQuestion: String = targetProfile.promptQuestion,
        targetPhotoCaption: String = "",
        incomingLike: ConnectionLike? = null,
        responseDelayMs: Long = 650L
    ) {
        discoveredProfilesCache[targetProfile.userId] = targetProfile
        if (isLocalSession || isVirtualCandidateUid(targetProfile.userId)) {
            if (incomingLike != null) {
                respondToIncomingLike(incomingLike, accept = true, myProfile = myProfile)
                return
            }
            val senderUid = currentUserId
            val likeId = "${senderUid}__${targetProfile.userId}"
            val cleanNote = note.trim()
            val newLike = ConnectionLike(
                id = likeId,
                fromUid = senderUid,
                toUid = targetProfile.userId,
                participantUids = listOf(senderUid, targetProfile.userId),
                fromDisplayName = myProfile.displayName,
                fromAge = myProfile.age,
                fromCity = myProfile.cityName,
                fromFaithSummary = myProfile.faithHierarchyLabel(),
                fromVerified = myProfile.idVerified || myProfile.phoneVerified,
                fromPhotoUrl = myProfile.photoUrl,
                toDisplayName = targetProfile.displayName,
                toPhotoUrl = targetProfile.photoUrl,
                interactionType = interactionType,
                note = cleanNote,
                promptQuestion = promptQuestion,
                targetPhotoCaption = targetPhotoCaption,
                status = "pending",
                createdAt = Timestamp(Date())
            )
            _localLikes.update { cur ->
                listOf(newLike) + cur.filterNot { it.id == likeId }
            }
            _bannerActionMatchId.value = null
            _bannerMessage.value = "Thoughtful note sent to ${targetProfile.displayName}..."

            viewModelScope.launch {
                if (responseDelayMs > 0L) delay(responseDelayMs)
                val now = Timestamp(Date())
                val matchId = "virtual_${senderUid}__${targetProfile.userId}"
                val replyText = buildFakeConnectionOpeningReply(
                    target = targetProfile,
                    seeker = myProfile,
                    openingNote = cleanNote,
                    interactionType = interactionType,
                    promptQuestion = promptQuestion,
                    targetPhotoCaption = targetPhotoCaption
                )

                _localLikes.update { cur ->
                    cur.map { if (it.id == likeId) it.copy(status = "accepted", updatedAt = now) else it }
                }

                val existingMatch = _localMatches.value.firstOrNull { it.id == matchId }
                if (existingMatch == null) {
                    val newMatch = MatchThread(
                        id = matchId,
                        participantUids = listOf(senderUid, targetProfile.userId),
                        createdByUid = senderUid,
                        userAId = senderUid,
                        userAName = myProfile.displayName.ifBlank { "Oryn Member" },
                        userAPhoto = myProfile.photoUrl,
                        userBId = targetProfile.userId,
                        userBName = targetProfile.displayName,
                        userBPhoto = targetProfile.photoUrl,
                        icebreakerPrompt = promptQuestion.ifBlank { targetPhotoCaption },
                        icebreakerNote = cleanNote,
                        lastMessage = replyText,
                        lastSenderUid = targetProfile.userId,
                        unreadCount = 1,
                        activeGameType = "chess",
                        activeGameStatus = "invited",
                        lastMessageAt = now,
                        createdAt = now
                    )
                    _localMatches.update { cur -> listOf(newMatch) + cur }
                }

                val initialMsgs = buildList {
                    if (cleanNote.isNotBlank()) {
                        add(
                            ChatMessage(
                                id = nextLocalMessageId("msg_out"),
                                senderUid = senderUid,
                                participantUids = listOf(senderUid, targetProfile.userId),
                                text = cleanNote,
                                messageType = interactionType,
                                createdAt = now
                            )
                        )
                    }
                    add(
                        ChatMessage(
                            id = nextLocalMessageId("msg_in"),
                            senderUid = targetProfile.userId,
                            participantUids = listOf(senderUid, targetProfile.userId),
                            text = replyText,
                            messageType = "text",
                            createdAt = Timestamp(Date(now.toDate().time + 500L))
                        )
                    )
                }
                _localMessagesByMatch.update { cur ->
                    if (cur.containsKey(matchId)) cur else cur + (matchId to initialMsgs)
                }
                if (!_chessByMatch.value.containsKey(matchId)) {
                    _chessByMatch.update { it + (matchId to ChessGameState()) }
                }
                _bannerActionMatchId.value = matchId
                _bannerMessage.value = "${targetProfile.displayName} connected back & replied!"
            }
            return
        }
        viewModelScope.launch {
            val res = repository.sendLike(
                myProfile = myProfile,
                targetProfile = targetProfile,
                note = note,
                incomingLikeFromTarget = incomingLike,
                interactionType = interactionType,
                promptQuestion = promptQuestion,
                targetPhotoCaption = targetPhotoCaption
            )
            res.onSuccess { matched ->
                _bannerMessage.value = if (matched) "Mutual connection with ${targetProfile.displayName}!" else "Thoughtful invitation sent"
            }.onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not send connection" }
        }
    }

    fun respondToIncomingLike(like: ConnectionLike, accept: Boolean, myProfile: DiscoveryProfile) {
        if (isLocalSession || isVirtualCandidateUid(like.fromUid)) {
            _localLikes.update { likes ->
                likes.map { if (it.id == like.id) it.copy(status = if (accept) "accepted" else "passed") else it }
            }
            if (accept) {
                val senderUid = currentUserId
                val matchId = "virtual_${senderUid}__${like.fromUid}"
                val now = Timestamp(Date())
                val partner = virtualProfilesById[like.fromUid] ?: discoveredProfilesCache[like.fromUid]
                val greeting = buildFakeConnectionOpeningReply(
                    target = partner ?: DiscoveryProfile(
                        userId = like.fromUid,
                        displayName = like.fromDisplayName,
                        cityName = like.fromCity
                    ),
                    seeker = myProfile,
                    openingNote = like.note,
                    interactionType = like.interactionType,
                    promptQuestion = like.promptQuestion,
                    targetPhotoCaption = like.targetPhotoCaption
                )
                val newMatch = MatchThread(
                    id = matchId,
                    participantUids = listOf(senderUid, like.fromUid),
                    createdByUid = senderUid,
                    userAId = senderUid,
                    userAName = myProfile.displayName,
                    userAPhoto = myProfile.photoUrl,
                    userBId = like.fromUid,
                    userBName = like.fromDisplayName,
                    userBPhoto = like.fromPhotoUrl,
                    icebreakerPrompt = like.promptQuestion.ifBlank { like.targetPhotoCaption },
                    icebreakerNote = like.note,
                    lastMessage = greeting,
                    lastSenderUid = like.fromUid,
                    unreadCount = 1,
                    lastMessageAt = now,
                    createdAt = now
                )
                _localMatches.update { cur ->
                    listOf(newMatch) + cur.filterNot { it.id == matchId }
                }
                _localMessagesByMatch.update { cur ->
                    val msgs = buildList {
                        if (like.note.isNotBlank()) {
                            add(
                                ChatMessage(
                                    id = nextLocalMessageId("msg"),
                                    senderUid = like.fromUid,
                                    participantUids = newMatch.participantUids,
                                    text = like.note,
                                    messageType = "prompt_reply",
                                    createdAt = now
                                )
                            )
                        }
                        add(
                            ChatMessage(
                                id = nextLocalMessageId("msg_greet"),
                                senderUid = like.fromUid,
                                participantUids = newMatch.participantUids,
                                text = greeting,
                                messageType = "text",
                                createdAt = Timestamp(Date(now.toDate().time + 300L))
                            )
                        )
                    }
                    cur + (matchId to msgs)
                }
                if (!_chessByMatch.value.containsKey(matchId)) {
                    _chessByMatch.update { it + (matchId to ChessGameState()) }
                }
                _bannerActionMatchId.value = matchId
                _bannerMessage.value = "Connected with ${like.fromDisplayName}!"
            } else {
                _bannerActionMatchId.value = null
                _bannerMessage.value = "Passed thoughtfully"
            }
            return
        }
        viewModelScope.launch {
            repository.respondToLike(like, accept, myProfile)
                .onSuccess { _bannerMessage.value = if (accept) "Connected with ${like.fromDisplayName}" else "Passed thoughtfully" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Action failed" }
        }
    }

    fun sendChatMessage(
        match: MatchThread,
        text: String,
        messageType: String = "text",
        audioDurationSeconds: Int = 0,
        onSent: () -> Unit = {},
        responseDelayMs: Long = 850L
    ) {
        if (match.closedWithKindness) return
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        if (isLocalSession || isVirtualMatchId(match.id)) {
            val now = Timestamp(Date())
            val waveform = if (messageType == "voice_note") listOf(0.35f, 0.7f, 0.9f, 0.5f, 0.8f, 0.6f, 0.75f, 0.4f, 0.65f, 0.5f) else emptyList()
            val msg = ChatMessage(
                id = nextLocalMessageId("msg"),
                senderUid = currentUserId,
                participantUids = match.participantUids,
                text = cleanText,
                messageType = messageType,
                audioDurationSeconds = audioDurationSeconds,
                audioWaveform = waveform,
                createdAt = now
            )
            _localMessagesByMatch.update { cur -> cur + (match.id to (cur[match.id].orEmpty() + msg)) }
            _localMatches.update { list ->
                list.map {
                    if (it.id == match.id) it.copy(
                        lastMessage = cleanText,
                        lastSenderUid = currentUserId,
                        unreadCount = 0,
                        lastMessageAt = now
                    ) else it
                }
            }
            onSent()
            simulatePartnerFollowUp(match, cleanText, messageType, responseDelayMs)
            return
        }
        viewModelScope.launch {
            repository.sendMessage(match, cleanText, messageType, audioDurationSeconds)
                .onSuccess { onSent() }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to send message" }
        }
    }

    fun acceptCallInvite(
        match: MatchThread,
        message: ChatMessage,
        responseDelayMs: Long = 750L
    ) {
        if (match.closedWithKindness || message.callAccepted || message.id in _acceptedCallMessageIds.value) return
        _acceptedCallMessageIds.update { it + message.id }
        val confirmText = "Confirmed! Looking forward to our 15-minute Mindful Call."
        if (isLocalSession || isVirtualMatchId(match.id)) {
            val now = Timestamp(Date())
            val confirmMsg = ChatMessage(
                id = nextLocalMessageId("call_accept"),
                senderUid = currentUserId,
                participantUids = match.participantUids,
                text = confirmText,
                messageType = "text",
                createdAt = now
            )
            _localMessagesByMatch.update { cur ->
                val updatedList = cur[match.id].orEmpty().map {
                    if (it.id == message.id) it.copy(callAccepted = true) else it
                } + confirmMsg
                cur + (match.id to updatedList)
            }
            _localMatches.update { list ->
                list.map {
                    if (it.id == match.id) it.copy(
                        lastMessage = "Confirmed 15-min Mindful Call",
                        lastSenderUid = currentUserId,
                        unreadCount = 0,
                        lastMessageAt = now
                    ) else it
                }
            }
            _bannerMessage.value = "Mindful Call confirmed with ${match.partnerName(currentUserId)}"
            viewModelScope.launch {
                if (responseDelayMs > 0L) delay(responseDelayMs)
                val partnerUid = match.partnerUid(currentUserId)
                val replyTime = Timestamp(Date())
                val replyText = "Wonderful — I'll look forward to our calm 15-minute Mindful Call!"
                val replyMsg = ChatMessage(
                    id = nextLocalMessageId("call_reply"),
                    senderUid = partnerUid,
                    participantUids = match.participantUids,
                    text = replyText,
                    messageType = "text",
                    createdAt = replyTime
                )
                _localMessagesByMatch.update { cur -> cur + (match.id to (cur[match.id].orEmpty() + replyMsg)) }
                _localMatches.update { list ->
                    list.map {
                        if (it.id == match.id) it.copy(
                            lastMessage = replyText,
                            lastSenderUid = partnerUid,
                            unreadCount = if (_activeMatchId.value == match.id) 0 else it.unreadCount + 1,
                            lastMessageAt = replyTime
                        ) else it
                    }
                }
            }
            return
        }
        viewModelScope.launch {
            repository.sendMessage(match, confirmText, messageType = "text")
                .onSuccess {
                    _bannerMessage.value = "Mindful Call confirmed with ${match.partnerName(currentUserId)}"
                }
                .onFailure {
                    _acceptedCallMessageIds.update { ids -> ids - message.id }
                    _bannerMessage.value = it.localizedMessage ?: "Could not confirm call"
                }
        }
    }

    private fun buildFakeConnectionOpeningReply(
        target: DiscoveryProfile,
        seeker: DiscoveryProfile,
        openingNote: String,
        interactionType: String,
        promptQuestion: String,
        targetPhotoCaption: String
    ): String {
        val place = listOf(target.neighborhoodName, target.cityName)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
            .ifBlank { "London" }
        val hobby = target.lifestyleTags.firstOrNull().orEmpty().ifBlank { "quiet walks" }
        val job = target.occupation.ifBlank { "studio work" }
        val seekerName = seeker.displayName.ifBlank { "there" }

        return when {
            interactionType == "photo_comment" && targetPhotoCaption.isNotBlank() ->
                "Hi $seekerName! Glad my \"$targetPhotoCaption\" photo caught your eye — greetings from $place. What drew you to Oryn?"
            openingNote.isNotBlank() ->
                "Hi $seekerName, thank you for your thoughtful note! Balancing $job in $place with $hobby keeps life grounded. How has your week been?"
            promptQuestion.isNotBlank() ->
                "Hi $seekerName! Really appreciate you connecting over \"${promptQuestion.take(60)}\" from $place — excited to chat more."
            else ->
                "Salaam / Hi $seekerName! Thanks for reaching out — always happy to meet someone thoughtful near $place who enjoys $hobby."
        }
    }

    private fun simulatePartnerFollowUp(
        match: MatchThread,
        userText: String,
        messageType: String,
        responseDelayMs: Long = 850L
    ) {
        if (match.closedWithKindness) return
        viewModelScope.launch {
            if (responseDelayMs > 0L) delay(responseDelayMs)
            val partnerUid = match.partnerUid(currentUserId)
            val partnerName = match.partnerName(currentUserId)
            val partner = discoveredProfilesCache[partnerUid] ?: virtualProfilesById[partnerUid]
            val lower = userText.lowercase()
            val place = partner?.neighborhoodName?.ifBlank { partner.cityName } ?: "London"
            val tag = partner?.lifestyleTags?.firstOrNull() ?: "mindful walks"
            val job = partner?.occupation?.ifBlank { "creative work" } ?: "creative work"

            val replyText = when {
                messageType == "voice_note" ->
                    "Just listened to your voice note! It feels so warm hearing from you — greetings from $place."
                messageType == "call_invite" ->
                    "A calm 15-minute Mindful Call sounds wonderful. Most evenings after $job work well for me — what day suits you?"
                partner != null && ("?" in userText || "how" in lower || "what" in lower || "where" in lower) ->
                    "Great question! Lately in $place I've been immersed in $job and $tag (${partner.faithHierarchyLabel()}). What's been inspiring your week?"
                partner != null && partner.lifestyleTags.any { it.lowercase() in lower } ->
                    "Yes! ${partner.lifestyleTags.first { it.lowercase() in lower }} is genuinely one of my favorite ways to unwind around $place."
                partner != null ->
                    "That resonates deeply! Between $job and $tag here in $place, I value unhurried conversations like this. Want to try a quick Chess move or Values Quiz?"
                else -> OrynDemoSeedData.generateSimulatedPartnerReply(partnerName, userText)
            }
            val now = Timestamp(Date())
            val replyMsg = ChatMessage(
                id = nextLocalMessageId("reply"),
                senderUid = partnerUid,
                participantUids = match.participantUids,
                text = replyText,
                messageType = "text",
                createdAt = now
            )
            _localMessagesByMatch.update { cur -> cur + (match.id to (cur[match.id].orEmpty() + replyMsg)) }
            _localMatches.update { list ->
                list.map {
                    if (it.id == match.id) it.copy(
                        lastMessage = replyText,
                        lastSenderUid = partnerUid,
                        unreadCount = if (_activeMatchId.value == match.id) 0 else it.unreadCount + 1,
                        lastMessageAt = now
                    ) else it
                }
            }
        }
    }

    fun makeChessMove(match: MatchThread, from: BoardSquare, to: BoardSquare) {
        val currentState = _chessByMatch.value[match.id] ?: ChessGameState()
        val myName = _localProfile.value?.displayName
            ?: (myProfileState.value as? UiState.Success)?.data?.displayName
            ?: seededName
        val updated = OrynChessEngine.applyMove(currentState, from, to, myName) ?: return
        _chessByMatch.update { it + (match.id to updated) }
        if (isLocalSession || isVirtualMatchId(match.id)) {
            _localMatches.update { list ->
                list.map { if (it.id == match.id) it.copy(activeGameType = "chess", activeGameStatus = "in_progress") else it }
            }
            viewModelScope.launch {
                delay(650L)
                val latest = _chessByMatch.value[match.id] ?: return@launch
                val replyMove = OrynChessEngine.pickSimulatedPartnerMove(latest) ?: return@launch
                val afterPartner = OrynChessEngine.applyMove(
                    latest,
                    replyMove.first,
                    replyMove.second,
                    match.partnerName(currentUserId)
                ) ?: return@launch
                _chessByMatch.update { it + (match.id to afterPartner) }
            }
        } else {
            viewModelScope.launch {
                repository.updateMatchGameState(match, "chess", "in_progress")
            }
        }
    }

    fun resetChessMatch(matchId: String) {
        _chessByMatch.update { it + (matchId to ChessGameState(fen = ChessGameState.INITIAL_FEN, moveHistory = emptyList(), statusLabel = "Fresh board • White's move", lastMoveSquares = null)) }
    }

    fun answerValuesQuiz(matchId: String, questionId: String, optionIndex: Int) {
        _quizAnswersByMatch.update { current ->
            val mapForMatch = current[matchId].orEmpty() + (questionId to optionIndex)
            current + (matchId to mapForMatch)
        }
    }

    fun closeMatchWithKindness(match: MatchThread, reasonText: String) {
        if (isLocalSession || isVirtualMatchId(match.id)) {
            val now = Timestamp(Date())
            val closureMsg = ChatMessage(
                id = nextLocalMessageId("close"),
                senderUid = currentUserId,
                participantUids = match.participantUids,
                text = reasonText,
                messageType = "kind_closure",
                createdAt = now
            )
            _localMessagesByMatch.update { cur -> cur + (match.id to (cur[match.id].orEmpty() + closureMsg)) }
            _localMatches.update { list ->
                list.map {
                    if (it.id == match.id) it.copy(
                        closedWithKindness = true,
                        closureReason = reasonText,
                        lastMessage = "Closed with kindness",
                        unreadCount = 0,
                        lastMessageAt = now
                    ) else it
                }
            }
            _bannerActionMatchId.value = null
            _bannerMessage.value = "Sent respectful Kind Closure to ${match.partnerName(currentUserId)}"
            return
        }
        viewModelScope.launch {
            repository.closeMatchWithKindness(match, reasonText)
                .onSuccess {
                    _bannerActionMatchId.value = null
                    _bannerMessage.value = "Sent respectful Kind Closure to ${match.partnerName(currentUserId)}"
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Could not close conversation"
                }
        }
    }

    // ------------------------------------------------------------------------
    // ORYN AI Matchmaking Agent State & Orchestration
    // ------------------------------------------------------------------------

    private val _localAiMemory = MutableStateFlow(AiProfileMemory(userId = initialUserId))
    private val _localAiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    private val _pendingUpdatesByMsgId = MutableStateFlow<Map<String, ExtractedPreferenceUpdate>>(emptyMap())
    private val _recommendedCardsByMsgId = MutableStateFlow<Map<String, List<AiMatchRecommendation>>>(emptyMap())

    val aiProfileMemory: StateFlow<AiProfileMemory> =
        if (!isLocalSession && aiMemoryRepository != null) {
            aiMemoryRepository.observeAiProfile(initialUserId)
                .map { it ?: AiProfileMemory(userId = initialUserId) }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(_localAiMemory.value)
                }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    AiProfileMemory(userId = initialUserId)
                )
        } else {
            _localAiMemory.asStateFlow()
        }

    private val aiBaseMessagesFlow: Flow<List<AiChatMessage>> =
        if (!isLocalSession && aiMemoryRepository != null) {
            aiMemoryRepository.observeAiConversations(initialUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(_localAiMessages.value)
                }
        } else {
            _localAiMessages
        }

    val aiMessages: StateFlow<List<AiChatMessage>> = combine(
        aiBaseMessagesFlow,
        _pendingUpdatesByMsgId,
        _recommendedCardsByMsgId,
        aiCandidatePoolState
    ) { baseMessages, pendingMap, cardsMap, pool ->
        val poolById = (pool + virtualProfilesById.values).associateBy { it.userId }
        val activeAcc = _localAccount.value
            ?: (accountState.value as? UiState.Success)?.data
            ?: UserAccount(userId = currentUserId, email = seededEmail)
        val activeProf = _localProfile.value
            ?: (myProfileState.value as? UiState.Success)?.data
            ?: DiscoveryProfile(userId = currentUserId, displayName = seededName)

        baseMessages.map { msg ->
            val resolvedPending = msg.pendingUpdate ?: pendingMap[msg.id]
            val resolvedCards = when {
                msg.recommendedCards.isNotEmpty() -> msg.recommendedCards
                cardsMap[msg.id]?.isNotEmpty() == true -> cardsMap[msg.id].orEmpty()
                msg.recommendedUids.isNotEmpty() -> {
                    msg.recommendedUids.mapNotNull { uid ->
                        val p = poolById[uid] ?: return@mapNotNull null
                        val eval = OrynCompatibilityEngine.evaluate(activeAcc, activeProf, p)
                        val distanceKm = Haversine.distanceKm(
                            activeProf.latitude,
                            activeProf.longitude,
                            p.latitude,
                            p.longitude
                        ).toInt()
                        AiMatchRecommendation(
                            profile = p,
                            scorePercent = eval.scorePercent,
                            distanceKm = distanceKm,
                            evaluation = eval,
                            aiExplanation = msg.recommendedExplanations[uid]
                                ?: eval.explanationText.ifBlank { eval.reasons.take(2).joinToString(" • ") }
                        )
                    }
                }
                else -> emptyList()
            }
            msg.copy(
                pendingUpdate = resolvedPending,
                recommendedCards = resolvedCards
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val _aiInferenceState = MutableStateFlow<UiState<Unit>>(UiState.Success(Unit))
    val aiInferenceState: StateFlow<UiState<Unit>> = _aiInferenceState.asStateFlow()

    private val _aiStreamingReply = MutableStateFlow("")
    val aiStreamingReply: StateFlow<String> = _aiStreamingReply.asStateFlow()

    private val _voiceConversationActive = MutableStateFlow(false)
    val voiceConversationActive: StateFlow<Boolean> = _voiceConversationActive.asStateFlow()

    private val _voiceModeState = MutableStateFlow(VoiceModeState.IDLE)
    val voiceModeState: StateFlow<VoiceModeState> = _voiceModeState.asStateFlow()

    private val _voiceEditableTranscript = MutableStateFlow("")
    val voiceEditableTranscript: StateFlow<String> = _voiceEditableTranscript.asStateFlow()

    private val _lastFailedAiPrompt = MutableStateFlow<String?>(null)
    val lastFailedAiPrompt: StateFlow<String?> = _lastFailedAiPrompt.asStateFlow()

    private var aiTurnJob: Job? = null

    fun setVoiceConversationActive(active: Boolean) {
        _voiceConversationActive.value = active
        if (!active && _voiceModeState.value != VoiceModeState.PROCESSING) {
            _voiceModeState.value = VoiceModeState.IDLE
        }
    }

    fun setVoiceModeState(state: VoiceModeState) {
        _voiceModeState.value = state
    }

    fun updateVoiceEditableTranscript(text: String) {
        _voiceEditableTranscript.value = text
    }

    fun clearAiError() {
        _aiInferenceState.value = UiState.Success(Unit)
        if (_voiceModeState.value == VoiceModeState.ERROR) {
            _voiceModeState.value = VoiceModeState.IDLE
        }
    }

    fun retryLastAiPrompt(onAutoSpeakReply: ((AiChatMessage) -> Unit)? = null) {
        val last = _lastFailedAiPrompt.value?.takeIf { it.isNotBlank() } ?: return
        sendAiMatchmakerMessage(last, onAutoSpeakReply = onAutoSpeakReply, appendUserMessage = false)
    }

    fun sendAiMatchmakerMessage(
        rawText: String,
        onAutoSpeakReply: ((AiChatMessage) -> Unit)? = null,
        appendUserMessage: Boolean = true
    ) {
        val cleanText = rawText.trim()
        if (cleanText.isEmpty()) return
        if (_aiInferenceState.value is UiState.Loading) return

        val account = _localAccount.value
            ?: (accountState.value as? UiState.Success)?.data
            ?: UserAccount(userId = currentUserId, email = seededEmail)
        val myProfile = _localProfile.value
            ?: (myProfileState.value as? UiState.Success)?.data
            ?: DiscoveryProfile(userId = currentUserId, displayName = seededName)
        val memory = aiProfileMemory.value
        val currentHistory = aiMessages.value

        _voiceEditableTranscript.value = ""
        _lastFailedAiPrompt.value = null
        _aiStreamingReply.value = ""
        _aiInferenceState.value = UiState.Loading
        if (_voiceConversationActive.value) {
            _voiceModeState.value = VoiceModeState.PROCESSING
        }

        aiTurnJob?.cancel()
        aiTurnJob = viewModelScope.launch {
            try {
                if (appendUserMessage) {
                    val userMsg = AiChatMessage(
                        id = nextLocalMessageId("ai_user"),
                        userId = currentUserId,
                        role = "user",
                        text = cleanText,
                        createdAt = Timestamp(Date())
                    )
                    persistAiMessage(userMsg)
                }

                val pool = aiCandidatePoolState.value
                val preCandidates = AiRecommendationCoordinator.computeGroundedCandidates(
                    account = account,
                    myProfile = myProfile,
                    rawPool = pool,
                    memory = memory,
                    focusHint = cleanText,
                    maxCandidates = 8,
                    isLiveProduction = !isLocalSession
                )
                val briefs = AiRecommendationCoordinator.toCandidateBriefs(preCandidates)

                val turn = aiGateway.processTurnStream(
                    userMessage = cleanText,
                    history = currentHistory,
                    userAccount = account,
                    userProfile = myProfile,
                    currentMemory = memory,
                    candidateBriefs = briefs,
                    preferredLanguageTag = memory.preferredAgentLanguage,
                    onPartialReply = { partial ->
                        _aiStreamingReply.value = partial
                    }
                )

                val hasExtractedChanges = turn.extractedUpdate.hasAnyChanges()
                val shouldBuildCards = turn.shouldRecommendMatches ||
                    turn.intent == AiIntent.DISCOVER_MATCHES ||
                    turn.intent == AiIntent.EXPLAIN_MATCH

                var recommendedCards: List<AiMatchRecommendation> = emptyList()
                if (shouldBuildCards) {
                    val ranked = AiRecommendationCoordinator.computeGroundedCandidates(
                        account = account,
                        myProfile = myProfile,
                        rawPool = pool,
                        memory = memory,
                        transientRefinement = if (hasExtractedChanges) turn.extractedUpdate else null,
                        focusHint = turn.recommendationFocus.ifBlank { cleanText },
                        maxCandidates = 3,
                        isLiveProduction = !isLocalSession
                    )
                    if (ranked.isNotEmpty()) {
                        val initialCards = AiRecommendationCoordinator.buildGroundedRecommendations(
                            account = account,
                            myProfile = myProfile,
                            rankedCandidates = ranked,
                            explanationsByUid = emptyMap(),
                            maxCards = 3
                        )
                        val customExplanations = try {
                            aiGateway.generateCandidateExplanations(
                                userMessage = cleanText,
                                userProfile = myProfile,
                                currentMemory = memory,
                                recommendations = initialCards,
                                detectedLanguage = turn.detectedLanguage
                            )
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Exception) {
                            emptyMap()
                        }
                        recommendedCards = AiRecommendationCoordinator.buildGroundedRecommendations(
                            account = account,
                            myProfile = myProfile,
                            rankedCandidates = ranked,
                            explanationsByUid = customExplanations,
                            maxCards = 3
                        )
                    }
                }

                val pendingSummary = if (hasExtractedChanges) {
                    turn.extractedUpdate.humanSummary()
                } else {
                    ""
                }

                val assistantMsg = AiChatMessage(
                    id = nextLocalMessageId("ai_bot"),
                    userId = currentUserId,
                    role = "assistant",
                    text = turn.assistantReply.ifBlank {
                        "I hear you. Let's keep refining what feels right for you on ORYN."
                    },
                    intent = turn.intent.wireName,
                    detectedLanguage = turn.detectedLanguage,
                    containsSensitiveInsight = turn.containsSensitiveInsight,
                    clarifyingQuestion = if (turn.needsClarification) turn.clarifyingQuestion else "",
                    recommendedUids = recommendedCards.map { it.profile.userId },
                    recommendedExplanations = recommendedCards.associate { it.profile.userId to it.aiExplanation },
                    recommendedCards = recommendedCards,
                    pendingUpdate = if (hasExtractedChanges) turn.extractedUpdate else null,
                    pendingApprovalSummary = pendingSummary,
                    pendingApplied = false,
                    createdAt = Timestamp(Date())
                )

                val savedId = persistAiMessage(assistantMsg)
                if (hasExtractedChanges) {
                    _pendingUpdatesByMsgId.update { it + (savedId to turn.extractedUpdate) }
                }
                if (recommendedCards.isNotEmpty()) {
                    _recommendedCardsByMsgId.update { it + (savedId to recommendedCards) }
                }

                _aiStreamingReply.value = ""
                _aiInferenceState.value = UiState.Success(Unit)

                val shouldSpeak = (_voiceConversationActive.value || memory.voiceAutoPlayEnabled) &&
                    !turn.containsSensitiveInsight
                if (shouldSpeak && onAutoSpeakReply != null) {
                    onAutoSpeakReply(assistantMsg.copy(id = savedId))
                } else if (_voiceConversationActive.value) {
                    _voiceModeState.value = VoiceModeState.IDLE
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _aiStreamingReply.value = ""
                _lastFailedAiPrompt.value = cleanText
                _aiInferenceState.value = UiState.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "AI Matchmaker could not respond right now. Please check your connection and try again."
                )
                if (_voiceConversationActive.value) {
                    _voiceModeState.value = VoiceModeState.ERROR
                }
            }
        }
    }

    private suspend fun persistAiMessage(message: AiChatMessage): String {
        if (isLocalSession || aiMemoryRepository == null) {
            _localAiMessages.update { cur -> cur + message }
            return message.id
        }
        val res = aiMemoryRepository.saveAiConversationMessage(message)
        return res.getOrElse { err ->
            _bannerMessage.value = err.localizedMessage ?: "Failed to save AI conversation"
            message.id
        }
    }

    fun approvePreferenceProposal(messageId: String) {
        val targetMsg = aiMessages.value.firstOrNull { it.id == messageId }
        val update = targetMsg?.pendingUpdate ?: _pendingUpdatesByMsgId.value[messageId] ?: return
        val account = _localAccount.value
            ?: (accountState.value as? UiState.Success)?.data
            ?: return
        val profile = _localProfile.value
            ?: (myProfileState.value as? UiState.Success)?.data
            ?: return
        val currentMem = aiProfileMemory.value

        val updatedAccount = AiRecommendationCoordinator.applyUpdateToAccount(account, update)
        updateAccountAndProfile(
            updatedAccount = updatedAccount,
            updatedProfile = profile,
            bannerFeedback = "Approved AI preferences applied to your matching profile"
        )

        if (currentMem.memoryConsentEnabled) {
            val mergedMemory = AiRecommendationCoordinator.mergeMemoryWithExtraction(
                existing = currentMem,
                update = update,
                ownerUid = currentUserId
            )
            updateAiMemoryPreferences(mergedMemory)
        }
        markProposalHandled(messageId)
    }

    fun dismissPreferenceProposal(messageId: String) {
        markProposalHandled(messageId)
        _bannerMessage.value = "Preference suggestion dismissed"
    }

    private fun markProposalHandled(messageId: String) {
        _localAiMessages.update { msgs ->
            msgs.map { if (it.id == messageId) it.copy(pendingApplied = true) else it }
        }
        if (!isLocalSession && aiMemoryRepository != null) {
            viewModelScope.launch {
                aiMemoryRepository.markProposalApplied(messageId)
            }
        }
    }

    fun updateAiMemoryPreferences(updated: AiProfileMemory) {
        val clean = updated.copy(userId = currentUserId)
        if (isLocalSession || aiMemoryRepository == null) {
            _localAiMemory.value = clean
            return
        }
        viewModelScope.launch {
            aiMemoryRepository.saveAiProfile(clean)
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Could not save AI preference memory"
                }
        }
    }

    fun clearAiMemoryOnly() {
        val current = aiProfileMemory.value
        val cleared = AiProfileMemory(
            userId = currentUserId,
            memoryConsentEnabled = current.memoryConsentEnabled,
            voiceAutoPlayEnabled = current.voiceAutoPlayEnabled,
            preferredAgentLanguage = current.preferredAgentLanguage
        )
        if (isLocalSession || aiMemoryRepository == null) {
            _localAiMemory.value = cleared
            _bannerMessage.value = "AI preference memory cleared"
            return
        }
        viewModelScope.launch {
            aiMemoryRepository.clearAiProfile()
                .onSuccess {
                    if (!current.memoryConsentEnabled || current.voiceAutoPlayEnabled ||
                        current.preferredAgentLanguage != SpeechLanguageMode.AUTO.localeTag
                    ) {
                        aiMemoryRepository.saveAiProfile(cleared)
                    }
                    _bannerMessage.value = "AI preference memory cleared"
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Could not clear AI memory"
                }
        }
    }

    fun resetAiConversation() {
        aiTurnJob?.cancel()
        _aiStreamingReply.value = ""
        _aiInferenceState.value = UiState.Success(Unit)
        _lastFailedAiPrompt.value = null
        _pendingUpdatesByMsgId.value = emptyMap()
        _recommendedCardsByMsgId.value = emptyMap()
        if (isLocalSession || aiMemoryRepository == null) {
            _localAiMessages.value = emptyList()
            _bannerMessage.value = "AI Matchmaker conversation reset"
            return
        }
        viewModelScope.launch {
            aiMemoryRepository.clearAiConversations()
                .onSuccess { _bannerMessage.value = "AI Matchmaker conversation reset" }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Could not clear AI conversation"
                }
        }
    }

    fun connectFromAiRecommendation(
        myProfile: DiscoveryProfile,
        targetProfile: DiscoveryProfile,
        openingNote: String
    ) {
        val bundle = (discoverBundleState.value as? UiState.Success)?.data
        val incoming = bundle?.incomingLikesByUid?.get(targetProfile.userId)
        val note = openingNote.trim().ifBlank {
            "Hi ${targetProfile.displayName}, ORYN Matchmaker highlighted how well our values and goals align!"
        }
        connectWithIntention(
            myProfile = myProfile,
            targetProfile = targetProfile,
            note = note,
            interactionType = "prompt_reply",
            promptQuestion = targetProfile.promptQuestion,
            incomingLike = incoming
        )
    }

    fun deleteAccountAndSignOut(onSignOut: () -> Unit) {
        if (isLocalSession) {
            _bannerMessage.value = "Local session closed."
            onSignOut()
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.deleteMyAccountAndProfile()
            _isSaving.value = false
            res.onSuccess {
                _bannerMessage.value = "Account and profile deleted from Cloud Firestore."
                onSignOut()
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to delete account from Cloud Firestore"
            }
        }
    }
}
