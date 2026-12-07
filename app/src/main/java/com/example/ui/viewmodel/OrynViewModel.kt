package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.MapboxLocationRepository
import com.example.data.OrynDemoSeedData
import com.example.data.OrynFakePoolSeedData
import com.example.data.OrynRepository
import com.example.data.PhoneNumberFormatter
import com.example.data.PhoneVerificationHelper
import com.example.debug.SyntheticDiscoverBridge
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.game.BoardSquare
import com.example.domain.game.ChessGameState
import com.example.domain.game.OrynChessEngine
import com.example.domain.model.ChatMessage
import com.example.domain.model.ConnectionLike
import com.example.domain.model.DemoPersona
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.IdDocumentType
import com.example.domain.model.IdVerificationTelemetry
import com.example.domain.model.MapboxPlace
import com.example.domain.model.MatchThread
import com.example.domain.model.SignUpDraft
import com.example.domain.model.UiState
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender
import com.google.firebase.Timestamp
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FirebaseFirestoreException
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
    initialDemoPersona: DemoPersona? = null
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
    private val _localCandidates = MutableStateFlow(OrynDemoSeedData.allDemoCandidates())

    private val _idTelemetry = MutableStateFlow(IdVerificationTelemetry())
    val idTelemetry: StateFlow<IdVerificationTelemetry> = _idTelemetry.asStateFlow()

    private val _chessByMatch = MutableStateFlow<Map<String, ChessGameState>>(emptyMap())
    val chessByMatch: StateFlow<Map<String, ChessGameState>> = _chessByMatch.asStateFlow()

    private val _quizAnswersByMatch = MutableStateFlow<Map<String, Map<String, Int>>>(emptyMap())
    val quizAnswersByMatch: StateFlow<Map<String, Map<String, Int>>> = _quizAnswersByMatch.asStateFlow()

    private val virtualProfilesById: Map<String, DiscoveryProfile> by lazy {
        (OrynDemoSeedData.allDemoCandidates() + OrynFakePoolSeedData.default100Records().map { it.profile })
            .associateBy { it.userId }
    }
    private val discoveredProfilesCache = mutableMapOf<String, DiscoveryProfile>()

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
        !isLocalSession || (BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE)
    )
    private val _virtualPerspective = MutableStateFlow(VirtualDiscoverPerspective.ACTIVE_PROFILE)
    private val _worldwideDiscoveryOverride = MutableStateFlow(false)
    private val _lastFakePoolSyncError = MutableStateFlow<String?>(null)

    private val discoverDebugControls = combine(
        _includeSyntheticPool,
        _virtualPerspective,
        _worldwideDiscoveryOverride,
        _lastFakePoolSyncError
    ) { includeSyn, perspective, worldwide, syncErr ->
        arrayOf<Any?>(includeSyn, perspective, worldwide, syncErr)
    }

    private val _discoverHistory = MutableStateFlow<List<String>>(emptyList())
    val discoverHistory: StateFlow<List<String>> = _discoverHistory.asStateFlow()

    fun setIncludeSyntheticPool(enabled: Boolean) {
        _includeSyntheticPool.value = enabled && (!isLocalSession || (BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE))
    }

    fun selectVirtualPerspective(perspective: VirtualDiscoverPerspective) {
        _discoverHistory.value = emptyList()
        _virtualPerspective.value = perspective
    }

    fun setWorldwideDiscoveryOverride(enabled: Boolean) {
        _worldwideDiscoveryOverride.value = enabled
    }

    private val seedableAppPoolIds: Set<String> by lazy {
        OrynFakePoolSeedData.allSeedableAppPoolRecords().map { it.profile.userId }.toSet()
    }

    private val rawDiscoverableProfilesWithRemoteCount: Flow<Pair<List<DiscoveryProfile>, Int>> =
        if (isLocalSession) {
            _localCandidates.map { it to 0 }
        } else {
            repository.observeDiscoverableProfiles(initialUserId)
                .map { live ->
                    val remoteIds = live.map { it.userId }.toSet()
                    val syncedPoolCount = seedableAppPoolIds.count { it in remoteIds }
                    val merged = (live + OrynDemoSeedData.allDemoCandidates()).distinctBy { it.userId }
                    merged to syncedPoolCount
                }
        }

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
                    account.passedUids.toSet() + account.blockedUids.toSet() + sentToUids
                } else {
                    sentToUids
                }

                val localFallbackSynthetic = if (isLocalSession && includeSyn && BuildConfig.DEBUG && SyntheticDiscoverBridge.IS_AVAILABLE) {
                    SyntheticDiscoverBridge.syntheticDiscoverProfiles()
                } else {
                    emptyList()
                }
                val visibleFirestoreProfiles = if (includeSyn) {
                    profiles
                } else {
                    profiles.filterNot { OrynFakePoolSeedData.isFakePoolUser(it.userId) }
                }
                val firestoreSyntheticCount = if (isLocalSession) {
                    0
                } else {
                    remoteSyncedPoolCount
                }
                val mergedPool = (visibleFirestoreProfiles + localFallbackSynthetic).distinctBy { it.userId }
                val ranked = OrynCompatibilityEngine.filterAndRank(account, myProfile, mergedPool, excluded)
                val syntheticMatchCount = ranked.count { OrynFakePoolSeedData.isFakePoolUser(it.userId) }

                UiState.Success(
                    DiscoverFeedBundle(
                        account = account,
                        myProfile = myProfile,
                        perspective = perspective,
                        includeSyntheticPool = includeSyn && (!isLocalSession || SyntheticDiscoverBridge.IS_AVAILABLE),
                        worldwideDiscoveryOverride = worldwideOverride,
                        totalPoolCount = mergedPool.size,
                        syntheticMatchCount = syntheticMatchCount,
                        demoMatchCount = (ranked.size - syntheticMatchCount).coerceAtLeast(0),
                        firestoreSyntheticCount = firestoreSyntheticCount,
                        totalSeedablePoolCount = seedableAppPoolIds.size,
                        isLiveFirestoreSession = !isLocalSession,
                        lastFakePoolSyncError = fakePoolSyncError,
                        candidates = ranked,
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

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _bannerActionMatchId = MutableStateFlow<String?>(null)
    val bannerActionMatchId: StateFlow<String?> = _bannerActionMatchId.asStateFlow()

    private var countdownJob: Job? = null

    init {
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
            syncFakePoolToFirestoreInternal(announceIfAlreadySynced = false)
        }
    }

    private fun seedLocalSession(persona: DemoPersona, draft: SignUpDraft?) {
        _activePersona.value = persona
        val profile = when (persona) {
            DemoPersona.MAYA -> OrynDemoSeedData.mayaProfile()
            DemoPersona.OMAR -> OrynDemoSeedData.omarProfile()
            DemoPersona.CUSTOM -> {
                val resolvedGender = draft?.gender?.takeIf { it.isNotBlank() } ?: "Woman"
                DiscoveryProfile(
                    userId = fallbackUid,
                    displayName = seededName,
                    age = (draft?.age ?: 28L).coerceIn(18L, 99L),
                    dateOfBirthIso = draft?.dateOfBirthIso ?: "1998-03-28",
                    gender = resolvedGender,
                    interestedIn = defaultInterestedInForGender(resolvedGender),
                    maritalStatus = draft?.relationshipStatus?.takeIf { it.isNotBlank() } ?: "Single",
                    faith = "Muslim",
                    faithBranch = "Sunni",
                    schoolOfThought = "Hanafi",
                    cityName = seededCity,
                    neighborhoodName = seededCoords.third,
                    latitude = seededCoords.first,
                    longitude = seededCoords.second,
                    photoUrl = if (resolvedGender.equals("Man", ignoreCase = true)) {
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
        seedLocalSession(persona, null)
        _bannerMessage.value = "Switched interactive demo to ${persona.displayLabel}"
    }

    fun clearBanner() {
        _bannerMessage.value = null
        _bannerActionMatchId.value = null
    }

    fun syncFakePoolToFirestoreNow() {
        if (isLocalSession || _isSyncingFakePool.value) return
        viewModelScope.launch {
            syncFakePoolToFirestoreInternal(announceIfAlreadySynced = true)
        }
    }

    private suspend fun syncFakePoolToFirestoreInternal(announceIfAlreadySynced: Boolean) {
        if (isLocalSession) return
        _isSyncingFakePool.value = true
        _lastFakePoolSyncError.value = null
        try {
            if ((accountState.value as? UiState.Success)?.data == null) {
                repository.ensureAccountInitialized(
                    seededEmail,
                    initialDisplayNameArg,
                    seededPhone,
                    initialSignUpDraft
                )
            }
            repository.seedFakePoolUsersToFirestore()
                .onSuccess { res ->
                    if (!res.lastError.isNullOrBlank() && res.failedCount > 0) {
                        _lastFakePoolSyncError.value = "Seeded ${res.seededCount}, failed ${res.failedCount}: ${res.lastError}"
                        _bannerMessage.value = "Synced ${res.seededCount}, failed ${res.failedCount}: ${res.lastError}"
                    } else if (res.seededCount > 0) {
                        _lastFakePoolSyncError.value = null
                        _bannerMessage.value = "Synced ${res.seededCount} app users to Firebase Firestore (${res.seededCount + res.alreadyPresentCount}/${res.totalCount})"
                    } else if (announceIfAlreadySynced) {
                        _lastFakePoolSyncError.value = null
                        _bannerMessage.value = "All ${res.alreadyPresentCount}/${res.totalCount} app users are already synced in Cloud Firestore"
                    }
                }
                .onFailure { err ->
                    val detail = err.localizedMessage ?: err::class.simpleName ?: "Permission or network error"
                    _lastFakePoolSyncError.value = detail
                    _bannerMessage.value = "Cloud Firestore sync error: $detail"
                }
        } finally {
            _isSyncingFakePool.value = false
        }
    }

    fun openMatchChat(matchId: String?) {
        _activeMatchId.value = matchId
        if (matchId != null) {
            _localMatches.update { list ->
                list.map { if (it.id == matchId) it.copy(unreadCount = 0) else it }
            }
            if (!_chessByMatch.value.containsKey(matchId)) {
                _chessByMatch.update { it + (matchId to ChessGameState()) }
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

    fun completeOnboarding(account: UserAccount, profile: DiscoveryProfile) {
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
        val effectiveDiscoverable = !updatedAccount.discreetMode && !updatedAccount.sanctuaryBreak
        val syncedProfile = updatedProfile.copy(discoverable = effectiveDiscoverable)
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
                                id = "msg_out_${System.currentTimeMillis()}",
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
                            id = "msg_in_${System.currentTimeMillis() + 1}",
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
                                    id = "msg_${System.currentTimeMillis()}",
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
                                id = "msg_greet_${System.currentTimeMillis() + 1}",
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
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        if (isLocalSession || isVirtualMatchId(match.id)) {
            val now = Timestamp(Date())
            val waveform = if (messageType == "voice_note") listOf(0.35f, 0.7f, 0.9f, 0.5f, 0.8f, 0.6f, 0.75f, 0.4f, 0.65f, 0.5f) else emptyList()
            val msg = ChatMessage(
                id = "msg_${System.currentTimeMillis()}",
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
                list.map { if (it.id == match.id) it.copy(lastMessage = cleanText, lastSenderUid = currentUserId, lastMessageAt = now) else it }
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
                id = "reply_${System.currentTimeMillis()}",
                senderUid = partnerUid,
                participantUids = match.participantUids,
                text = replyText,
                messageType = "text",
                createdAt = now
            )
            _localMessagesByMatch.update { cur -> cur + (match.id to (cur[match.id].orEmpty() + replyMsg)) }
            _localMatches.update { list ->
                list.map { if (it.id == match.id) it.copy(lastMessage = replyText, lastSenderUid = partnerUid, lastMessageAt = now) else it }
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
                id = "close_${System.currentTimeMillis()}",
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
