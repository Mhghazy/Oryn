package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MapboxLocationRepository
import com.example.data.OrynRepository
import com.example.data.PhoneNumberFormatter
import com.example.data.PhoneVerificationHelper
import com.example.domain.model.ChatMessage
import com.example.domain.model.ConnectionLike
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MapboxPlace
import com.example.domain.model.MatchThread
import com.example.domain.model.SignUpDraft
import com.example.domain.model.UiState
import com.example.domain.model.UserAccount
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

data class DiscoverFeedBundle(
    val account: UserAccount,
    val myProfile: DiscoveryProfile,
    val candidates: List<DiscoveryProfile>,
    val incomingLikesByUid: Map<String, ConnectionLike>
)

@OptIn(ExperimentalCoroutinesApi::class)
class OrynViewModel(
    private val repository: OrynRepository,
    val mapboxRepository: MapboxLocationRepository,
    private val phoneHelper: PhoneVerificationHelper,
    val currentUserId: String,
    val userEmail: String,
    initialDisplayName: String,
    private val userPhone: String = "",
    signUpDraft: SignUpDraft? = null,
    val isLocalSession: Boolean = false
) : ViewModel() {

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private fun resolveCityDefaults(city: String): Triple<Double, Double, String> =
        when (city.trim().lowercase()) {
            "new york" -> Triple(40.7233, -74.0030, "SoHo")
            "dubai" -> Triple(25.2116, 55.2816, "DIFC")
            "toronto" -> Triple(43.6709, -79.3933, "Yorkville")
            "istanbul" -> Triple(41.0522, 28.9939, "Nişantaşı")
            "chicago" -> Triple(41.9214, -87.6513, "Lincoln Park")
            else -> Triple(51.5074, -0.1278, "Marylebone")
        }

    private val seededCity = signUpDraft?.cityName?.trim()?.takeIf { it.isNotEmpty() } ?: "London"
    private val seededCoords = resolveCityDefaults(seededCity)
    private val seededName = signUpDraft?.displayName?.trim()?.takeIf { it.isNotEmpty() }
        ?: initialDisplayName.trim().ifBlank { "Oryn Member" }
    private val seededEmail = signUpDraft?.email?.trim()?.takeIf { it.isNotEmpty() } ?: userEmail.trim()
    private val seededPhone = signUpDraft?.phoneNumber?.trim()?.takeIf { it.isNotEmpty() } ?: userPhone.trim()

    private val _localAccount = MutableStateFlow<UserAccount?>(
        if (isLocalSession) {
            UserAccount(
                userId = currentUserId,
                email = seededEmail,
                phoneNumber = seededPhone,
                phoneVerified = seededPhone.isNotBlank(),
                latitude = seededCoords.first,
                longitude = seededCoords.second,
                cityName = seededCity,
                neighborhoodName = seededCoords.third,
                onboardingComplete = false
            )
        } else {
            null
        }
    )

    private val _localProfile = MutableStateFlow<DiscoveryProfile?>(
        if (isLocalSession) {
            DiscoveryProfile(
                userId = currentUserId,
                displayName = seededName,
                age = (signUpDraft?.age ?: 28L).coerceIn(18L, 99L),
                gender = signUpDraft?.gender?.trim()?.takeIf { it.isNotEmpty() } ?: "Woman",
                faith = "Muslim",
                cityName = seededCity,
                neighborhoodName = seededCoords.third,
                latitude = seededCoords.first,
                longitude = seededCoords.second,
                phoneVerified = seededPhone.isNotBlank(),
                discoverable = true
            )
        } else {
            null
        }
    )

    private val _localLikes = MutableStateFlow<List<ConnectionLike>>(emptyList())
    private val _localMatches = MutableStateFlow<List<MatchThread>>(emptyList())
    private val _localMessagesByMatch = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    private val _localCandidates = MutableStateFlow<List<DiscoveryProfile>>(emptyList())

    private fun <T> Flow<T>.toUiStateFlow(errorLabel: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: errorLabel))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val accountState: StateFlow<UiState<UserAccount?>> =
        if (isLocalSession) {
            _localAccount.toUiStateFlow("Unable to load account settings")
        } else {
            repository.observeMyAccount(currentUserId)
                .toUiStateFlow("Unable to load account settings")
        }

    val myProfileState: StateFlow<UiState<DiscoveryProfile?>> =
        if (isLocalSession) {
            _localProfile.toUiStateFlow("Unable to load your profile")
        } else {
            repository.observeMyProfile(currentUserId)
                .toUiStateFlow("Unable to load your profile")
        }

    val likesState: StateFlow<UiState<List<ConnectionLike>>> =
        if (isLocalSession) {
            _localLikes.toUiStateFlow("Unable to load likes")
        } else {
            repository.observeLikes(currentUserId)
                .toUiStateFlow("Unable to load likes")
        }

    val matchesState: StateFlow<UiState<List<MatchThread>>> =
        if (isLocalSession) {
            _localMatches.toUiStateFlow("Unable to load mindful connections")
        } else {
            repository.observeMatches(currentUserId)
                .toUiStateFlow("Unable to load mindful connections")
        }

    private val rawDiscoverableProfiles: Flow<List<DiscoveryProfile>> =
        if (isLocalSession) {
            _localCandidates
        } else {
            repository.observeDiscoverableProfiles(currentUserId)
        }

    val discoverBundleState: StateFlow<UiState<DiscoverFeedBundle>> = combine(
        accountState,
        myProfileState,
        rawDiscoverableProfiles,
        likesState
    ) { accState, profState, profiles, lkState ->
        when {
            accState is UiState.Error -> UiState.Error(accState.message)
            profState is UiState.Error -> UiState.Error(profState.message)
            lkState is UiState.Error -> UiState.Error(lkState.message)
            accState is UiState.Success && profState is UiState.Success && lkState is UiState.Success -> {
                val account = accState.data ?: UserAccount(userId = currentUserId, email = userEmail)
                val myProfile = profState.data ?: DiscoveryProfile(userId = currentUserId, displayName = "Oryn Member")
                val likes = lkState.data
                val sentToUids = likes.filter { it.fromUid == currentUserId }.map { it.toUid }.toSet()
                val incomingPendingMap = likes
                    .filter { it.toUid == currentUserId && it.status == "pending" }
                    .associateBy { it.fromUid }
                val passedSet = account.passedUids.toSet()

                val filtered = profiles.filter { candidate ->
                    if (candidate.userId == currentUserId) return@filter false
                    if (candidate.userId in passedSet) return@filter false
                    if (candidate.userId in sentToUids) return@filter false
                    val inAgeRange = candidate.age in account.minAge..account.maxAge
                    if (!inAgeRange) return@filter false
                    val distKm = candidate.distanceKmFrom(account.latitude, account.longitude)
                    when (account.reachMode) {
                        "worldwide" -> true
                        "regional" -> distKm <= account.maxDistanceKm.coerceAtLeast(150L)
                        else -> distKm <= account.maxDistanceKm
                    }
                }.sortedBy { it.distanceKmFrom(account.latitude, account.longitude) }

                UiState.Success(
                    DiscoverFeedBundle(
                        account = account,
                        myProfile = myProfile,
                        candidates = filtered,
                        incomingLikesByUid = incomingPendingMap
                    )
                )
            }
            else -> UiState.Loading
        }
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Unable to load Discover"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _activeMatchId = MutableStateFlow<String?>(null)
    val activeMatchId: StateFlow<String?> = _activeMatchId.asStateFlow()

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _activeMatchId
        .flatMapLatest { matchId ->
            if (matchId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else if (isLocalSession) {
                _localMessagesByMatch.map<Map<String, List<ChatMessage>>, UiState<List<ChatMessage>>> { byMatch ->
                    UiState.Success(byMatch[matchId].orEmpty())
                }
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
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _phoneOtpState = MutableStateFlow(PhoneOtpUiState())
    val phoneOtpState: StateFlow<PhoneOtpUiState> = _phoneOtpState.asStateFlow()

    private val _mapboxResults = MutableStateFlow(mapboxRepository.curatedZones)
    val mapboxResults: StateFlow<List<MapboxPlace>> = _mapboxResults.asStateFlow()

    private val _isSearchingPlaces = MutableStateFlow(false)
    val isSearchingPlaces: StateFlow<Boolean> = _isSearchingPlaces.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private var countdownJob: Job? = null

    init {
        if (!isLocalSession) {
            viewModelScope.launch {
                repository.ensureAccountInitialized(
                    email = userEmail,
                    displayName = initialDisplayName,
                    phoneNumber = userPhone,
                    signUpDraft = signUpDraft
                )
            }
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun openMatchChat(matchId: String?) {
        _activeMatchId.value = matchId
    }

    fun updatePhoneDraft(phone: String) {
        _phoneOtpState.update { it.copy(phoneNumber = phone, errorMessage = null) }
    }

    fun setFakeNumberTestingMode(enabled: Boolean) {
        _phoneOtpState.update { it.copy(allowFakeNumberTesting = enabled, errorMessage = null) }
    }

    fun updatePhoneChannel(channel: String) {
        _phoneOtpState.update { it.copy(channel = channel, errorMessage = null) }
    }

    fun updateOtpCode(code: String) {
        val digitsOnly = code.filter { it.isDigit() }.take(6)
        _phoneOtpState.update { it.copy(otpCode = digitsOnly, errorMessage = null) }
    }

    fun sendPhoneOtp(activity: Activity) {
        val current = _phoneOtpState.value
        val normalized = PhoneNumberFormatter.normalizeToE164(current.phoneNumber)
        if (normalized == null) {
            _phoneOtpState.update {
                it.copy(errorMessage = "Enter a valid phone or fake number (e.g. +1 650-555-3434, 555-0199, or 07700 900123).")
            }
            return
        }
        _phoneOtpState.update { it.copy(isSending = true, sandboxOtpHint = null, errorMessage = null) }
        phoneHelper.sendOtpCode(
            activity = activity,
            phoneNumber = normalized,
            resendToken = current.resendToken,
            bypassAppVerificationForTesting = current.allowFakeNumberTesting,
            forceSandboxMode = isLocalSession || current.allowFakeNumberTesting,
            onCodeSent = { verificationId, token ->
                _phoneOtpState.update {
                    it.copy(
                        isSending = false,
                        codeSent = true,
                        verificationId = verificationId,
                        resendToken = token,
                        sandboxOtpHint = null,
                        errorMessage = null
                    )
                }
                startCountdown()
            },
            onSandboxCodeSent = { verificationId, demoCode ->
                _phoneOtpState.update {
                    it.copy(
                        isSending = false,
                        codeSent = true,
                        verificationId = verificationId,
                        sandboxOtpHint = demoCode,
                        errorMessage = null
                    )
                }
                startCountdown()
            },
            onAutoVerified = { credential ->
                viewModelScope.launch {
                    val linkRes = phoneHelper.linkPhoneCredential(credential)
                    if (linkRes.isSuccess) {
                        repository.markPhoneVerified(normalized, current.channel)
                        _phoneOtpState.update {
                            it.copy(
                                isSending = false,
                                verified = true,
                                codeSent = true,
                                sandboxOtpHint = null,
                                errorMessage = null
                            )
                        }
                        _bannerMessage.value = "Phone verified automatically"
                    } else {
                        _phoneOtpState.update {
                            it.copy(
                                isSending = false,
                                errorMessage = linkRes.exceptionOrNull()?.localizedMessage ?: "Verification failed"
                            )
                        }
                    }
                }
            },
            onVerificationFailed = { err ->
                _phoneOtpState.update { it.copy(isSending = false, errorMessage = err) }
            }
        )
    }

    fun verifyOtpCode() {
        val state = _phoneOtpState.value
        val vId = state.verificationId
        if (vId.isNullOrBlank()) {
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
                val sandboxRes = phoneHelper.verifySandboxOtp(vId, state.otpCode)
                sandboxRes.onSuccess { verifiedPhone ->
                    if (isLocalSession) {
                        _localAccount.update { current ->
                            (current ?: UserAccount(userId = currentUserId, email = seededEmail)).copy(
                                phoneNumber = verifiedPhone,
                                phoneChannel = state.channel,
                                phoneVerified = true
                            )
                        }
                        _localProfile.update { current ->
                            current?.copy(phoneVerified = true)
                        }
                    } else {
                        repository.markPhoneVerified(verifiedPhone, state.channel)
                    }
                    _phoneOtpState.update {
                        it.copy(
                            isVerifying = false,
                            verified = true,
                            sandboxOtpHint = null,
                            errorMessage = null
                        )
                    }
                    _bannerMessage.value = "Test phone number verified ($verifiedPhone)"
                }.onFailure { err ->
                    _phoneOtpState.update {
                        it.copy(
                            isVerifying = false,
                            errorMessage = err.localizedMessage
                                ?: "Incorrect verification code. Please check and retry."
                        )
                    }
                }
                return@launch
            }

            val credential = PhoneAuthProvider.getCredential(vId, state.otpCode)
            val result = phoneHelper.linkPhoneCredential(credential)
            if (result.isSuccess) {
                repository.markPhoneVerified(normalized, state.channel)
                _phoneOtpState.update {
                    it.copy(isVerifying = false, verified = true, errorMessage = null)
                }
                _bannerMessage.value = "Phone number verified & secured"
            } else {
                _phoneOtpState.update {
                    it.copy(
                        isVerifying = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage
                            ?: "Incorrect verification code. Please check and retry."
                    )
                }
            }
        }
    }

    fun saveUnverifiedContactPhone(onSaved: () -> Unit = {}) {
        val state = _phoneOtpState.value
        val normalized = PhoneNumberFormatter.normalizeToE164(state.phoneNumber)
        if (normalized == null) {
            _phoneOtpState.update {
                it.copy(errorMessage = "Enter a valid or fake number first (e.g. +1 650-555-3434 or 555-0199).")
            }
            return
        }
        if (isLocalSession) {
            _localAccount.update { current ->
                (current ?: UserAccount(userId = currentUserId, email = seededEmail)).copy(
                    phoneNumber = normalized,
                    phoneChannel = state.channel,
                    phoneVerified = false
                )
            }
            _bannerMessage.value = "Saved $normalized (OTP verification pending)"
            onSaved()
            return
        }
        _phoneOtpState.update { it.copy(isSavingContact = true, errorMessage = null) }
        viewModelScope.launch {
            val res = repository.saveContactPhoneNumber(normalized, state.channel)
            _phoneOtpState.update { it.copy(isSavingContact = false, verified = false) }
            res.onSuccess {
                _bannerMessage.value = "Saved $normalized (OTP verification pending)"
                onSaved()
            }.onFailure { err ->
                _phoneOtpState.update {
                    it.copy(errorMessage = err.localizedMessage ?: "Unable to save phone number")
                }
            }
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
            res.onSuccess { place ->
                onResolved(place)
                _bannerMessage.value = "Zone centered on ${place.cityName}"
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Unable to fetch GPS coordinates"
            }
        }
    }

    fun completeOnboarding(account: UserAccount, profile: DiscoveryProfile) {
        if (isLocalSession) {
            val verifiedPhone = account.phoneVerified || _phoneOtpState.value.verified
            _localAccount.value = account.copy(
                phoneVerified = verifiedPhone,
                onboardingComplete = true
            )
            _localProfile.value = profile.copy(
                phoneVerified = verifiedPhone,
                discoverable = !account.discreetMode
            )
            _bannerMessage.value = "Welcome to Oryn. Your profile is ready."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val verifiedPhone = account.phoneVerified || _phoneOtpState.value.verified
            val res = repository.saveOnboardingProfile(
                account = account.copy(
                    phoneVerified = verifiedPhone,
                    onboardingComplete = true
                ),
                profile = profile.copy(
                    phoneVerified = verifiedPhone,
                    discoverable = !account.discreetMode
                )
            )
            _isSaving.value = false
            res.onSuccess {
                _bannerMessage.value = "Welcome to Oryn. Your intentional profile is live."
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    fun updatePreferencesAndZone(
        latitude: Double,
        longitude: Double,
        cityName: String,
        neighborhoodName: String,
        maxDistanceKm: Long,
        locationPrecision: String,
        reachMode: String,
        minAge: Long,
        maxAge: Long,
        discreetMode: Boolean
    ) {
        if (isLocalSession) {
            _localAccount.update { current ->
                (current ?: UserAccount(userId = currentUserId, email = seededEmail)).copy(
                    latitude = latitude,
                    longitude = longitude,
                    cityName = cityName,
                    neighborhoodName = neighborhoodName,
                    maxDistanceKm = maxDistanceKm,
                    locationPrecision = locationPrecision,
                    reachMode = reachMode,
                    minAge = minAge,
                    maxAge = maxAge,
                    discreetMode = discreetMode
                )
            }
            _localProfile.update { current ->
                (current ?: DiscoveryProfile(userId = currentUserId, displayName = seededName)).copy(
                    latitude = latitude,
                    longitude = longitude,
                    cityName = cityName,
                    neighborhoodName = neighborhoodName,
                    discoverable = !discreetMode
                )
            }
            _bannerMessage.value = "Discovery & privacy preferences updated"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.updateDiscoveryLocationAndPreferences(
                latitude = latitude,
                longitude = longitude,
                cityName = cityName,
                neighborhoodName = neighborhoodName,
                maxDistanceKm = maxDistanceKm,
                locationPrecision = locationPrecision,
                reachMode = reachMode,
                minAge = minAge,
                maxAge = maxAge,
                discreetMode = discreetMode
            )
            _isSaving.value = false
            res.onSuccess {
                _bannerMessage.value = "Discovery & privacy preferences updated"
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Could not save preferences"
            }
        }
    }

    fun passCandidate(targetUid: String, currentPassed: List<String>) {
        if (isLocalSession) {
            _localAccount.update { current ->
                val updated = (currentPassed + targetUid).distinct()
                current?.copy(passedUids = updated)
            }
            return
        }
        viewModelScope.launch {
            repository.passProfile(targetUid, currentPassed)
        }
    }

    fun connectWithIntention(
        myProfile: DiscoveryProfile,
        targetProfile: DiscoveryProfile,
        note: String,
        incomingLike: ConnectionLike?
    ) {
        if (isLocalSession) {
            val newLike = ConnectionLike(
                id = "${currentUserId}_${targetProfile.userId}",
                fromUid = currentUserId,
                toUid = targetProfile.userId,
                participantUids = listOf(currentUserId, targetProfile.userId),
                fromDisplayName = myProfile.displayName,
                fromAge = myProfile.age,
                fromCity = myProfile.cityName,
                fromPhotoUrl = myProfile.photoUrl,
                toDisplayName = targetProfile.displayName,
                toPhotoUrl = targetProfile.photoUrl,
                note = note,
                promptQuestion = targetProfile.promptQuestion,
                status = "pending"
            )
            _localLikes.update { it + newLike }
            _bannerMessage.value = "Thoughtful invitation sent to ${targetProfile.displayName}"
            return
        }
        viewModelScope.launch {
            val res = repository.sendLike(myProfile, targetProfile, note, incomingLike)
            res.onSuccess { matched ->
                _bannerMessage.value = if (matched) {
                    "Mutual connection with ${targetProfile.displayName}! Open Matches to chat."
                } else {
                    "Thoughtful invitation sent to ${targetProfile.displayName}"
                }
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Could not send connection"
            }
        }
    }

    fun respondToIncomingLike(like: ConnectionLike, accept: Boolean, myProfile: DiscoveryProfile) {
        if (isLocalSession) {
            _localLikes.update { likes ->
                likes.map { item ->
                    if (item.id == like.id) item.copy(status = if (accept) "accepted" else "passed") else item
                }
            }
            _bannerMessage.value = if (accept) "Connected with ${like.fromDisplayName}" else "Passed thoughtfully"
            return
        }
        viewModelScope.launch {
            val res = repository.respondToLike(like, accept, myProfile)
            res.onSuccess {
                _bannerMessage.value = if (accept) {
                    "Connected with ${like.fromDisplayName}"
                } else {
                    "Passed thoughtfully"
                }
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Action failed"
            }
        }
    }

    fun sendChatMessage(match: MatchThread, text: String, onSent: () -> Unit = {}) {
        if (isLocalSession) {
            val cleanText = text.trim()
            if (cleanText.isNotEmpty()) {
                val msg = ChatMessage(
                    id = "msg_${System.currentTimeMillis()}",
                    senderUid = currentUserId,
                    participantUids = match.participantUids,
                    text = cleanText,
                    messageType = "text"
                )
                _localMessagesByMatch.update { current ->
                    val existing = current[match.id].orEmpty()
                    current + (match.id to (existing + msg))
                }
                onSent()
            }
            return
        }
        viewModelScope.launch {
            val res = repository.sendMessage(match, text)
            res.onSuccess { onSent() }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Failed to send message"
                }
        }
    }
}
