package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.location.LocationPrivacyEngine
import com.example.domain.matching.MatchingParticipant
import com.example.domain.matching.PairwiseScoreCache
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.matching.semantic.SemanticEmbeddingMatcher
import com.example.domain.model.ChatMessage
import com.example.domain.model.ConnectionLike
import com.example.domain.model.DateVenue
import com.example.domain.model.DatingPreferences
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MatchThread
import com.example.domain.model.SavedDateVenue
import com.example.domain.model.SignUpDraft
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender
import com.oryn.app.core.util.GeohashHelper
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class FakePoolSeedResult(
    val totalCount: Int,
    val seededCount: Int,
    val alreadyPresentCount: Int,
    val failedCount: Int = 0,
    val lastError: String? = null
)

class OrynRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun normalizeLocationPrecision(raw: String): String = when (raw.trim().lowercase()) {
        "city" -> "city"
        "regional", "commute" -> "regional"
        else -> "neighborhood"
    }

    private fun normalizeReachMode(raw: String): String = when (raw.trim().lowercase()) {
        "regional" -> "regional"
        "worldwide" -> "worldwide"
        else -> "local"
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    fun observeMyAccount(userId: String): Flow<UserAccount?> = flow {
        val path = "users/$userId"
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(userId, OperationType.GET, path)
            .collect { emit(it) }
    }

    fun observeMyProfile(userId: String): Flow<DiscoveryProfile?> = flow {
        val path = "profiles/$userId"
        db.collection("profiles").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(DiscoveryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(userId, OperationType.GET, path)
            .collect { emit(it) }
    }

    fun observeDiscoverableProfiles(userId: String): Flow<List<DiscoveryProfile>> = flow {
        val path = "profiles"
        db.collection("profiles")
            .whereEqualTo("discoverable", true)
            .limit(1500)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DiscoveryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
            .collect { emit(it) }
    }

    /**
     * Bounded spatial viewport query using coarse geohash prefix bounds (`neighborsAndSelf`)
     * so map pans/zooms only fetch relevant regional candidates without downloading the whole DB.
     */
    suspend fun fetchDiscoverableProfilesNearGeohash(
        centerLat: Double,
        centerLon: Double,
        radiusKm: Int,
        limitPerCell: Long = 40L
    ): Result<List<DiscoveryProfile>> {
        val path = "profiles"
        return try {
            requireUserId()
            val prefixLen = GeohashHelper.prefixLengthForRadiusKm(radiusKm).coerceIn(2, 4)
            val prefixes = GeohashHelper.neighborsAndSelf(centerLat, centerLon, precision = prefixLen)
            val collected = linkedMapOf<String, DiscoveryProfile>()
            for (prefix in prefixes.take(9)) {
                val snap = db.collection("profiles")
                    .whereEqualTo("discoverable", true)
                    .whereGreaterThanOrEqualTo("geohash", prefix)
                    .whereLessThan("geohash", "$prefix\uf8ff")
                    .limit(limitPerCell)
                    .get()
                    .await()
                snap.toObjects(DiscoveryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .forEach { profile ->
                        if (profile.userId.isNotBlank()) {
                            collected[profile.userId] = profile
                        }
                    }
            }
            Result.success(collected.values.toList())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeLikes(userId: String): Flow<List<ConnectionLike>> = flow {
        val path = "likes"
        db.collection("likes")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ConnectionLike::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
            .collect { emit(it) }
    }

    fun observeMatches(userId: String): Flow<List<MatchThread>> = flow {
        val path = "matches"
        db.collection("matches")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(MatchThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastMessageAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
            .collect { emit(it) }
    }

    fun observeMessages(matchId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val path = "matches/$matchId/messages"
        db.collection("matches").document(matchId).collection("messages")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<ChatMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                            .thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE }
                            .thenBy { it.id }
                    )
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun ensureAccountInitialized(
        email: String,
        displayName: String,
        phoneNumber: String = "",
        signUpDraft: SignUpDraft? = null,
        firebasePhoneVerified: Boolean = !auth.currentUser?.phoneNumber.isNullOrBlank()
    ): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val uid = currentUser.uid
        val userPath = "users/$uid"
        val resolvedCity = signUpDraft?.cityName?.trim()?.takeIf { it.isNotEmpty() }?.take(100) ?: "London"
        val (defaultLat, defaultLon, defaultNeighborhood) = when (resolvedCity.lowercase()) {
            "new york" -> Triple(40.7233, -74.0030, "SoHo")
            "dubai" -> Triple(25.2116, 55.2816, "DIFC")
            "toronto" -> Triple(43.6709, -79.3933, "Yorkville")
            "istanbul" -> Triple(41.0522, 28.9939, "Nişantaşı")
            "chicago" -> Triple(41.9214, -87.6513, "Lincoln Park")
            else -> Triple(51.5074, -0.1278, "Marylebone")
        }
        val resolvedName = signUpDraft?.displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: displayName.trim().ifBlank { currentUser.displayName?.trim().orEmpty() }.ifBlank { "Oryn Member" }
        val resolvedAge = (signUpDraft?.age ?: 28L).coerceIn(18L, 99L)
        val resolvedGender = signUpDraft?.gender?.trim()?.takeIf { it.isNotEmpty() }?.take(40) ?: "Woman"
        val resolvedEmail = signUpDraft?.email?.trim()?.takeIf { it.isNotEmpty() }
            ?: email.trim().ifBlank { currentUser.email?.trim().orEmpty() }
        val resolvedPhone = phoneNumber.trim().ifBlank { signUpDraft?.phoneNumber?.trim().orEmpty() }.take(32)
        val isPhoneVerified = firebasePhoneVerified && resolvedPhone.isNotBlank()
        val resolvedCountryIso3 = signUpDraft?.countryIso3?.trim()?.takeIf { it.isNotEmpty() }?.take(8) ?: "GBR"
        val resolvedCountryName = signUpDraft?.countryName?.trim()?.takeIf { it.isNotEmpty() }?.take(80) ?: "United Kingdom"
        val resolvedDialCode = signUpDraft?.dialCode?.trim()?.takeIf { it.isNotEmpty() }?.take(12) ?: "+44"
        val resolvedDob = signUpDraft?.dateOfBirthIso?.trim()?.takeIf { it.isNotEmpty() }?.take(20) ?: "1998-03-28"
        val resolvedMaritalStatus = signUpDraft?.relationshipStatus?.trim()?.takeIf { it.isNotEmpty() }?.take(60) ?: "Single"
        val resolvedCovenantAccepted = signUpDraft?.acceptedPledge ?: true

        return try {
            val nowMs = System.currentTimeMillis()
            val expiresAtMs = nowMs + LocationPrivacyEngine.LOCATION_TTL_MILLIS
            val obfuscated = LocationPrivacyEngine.obfuscateCoordinates(
                rawLatitude = defaultLat,
                rawLongitude = defaultLon,
                saltUserId = uid,
                locationPrecision = "neighborhood"
            )
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val initialAccount = UserAccount(
                    userId = uid,
                    email = resolvedEmail,
                    phoneNumber = resolvedPhone,
                    phoneVerified = isPhoneVerified,
                    countryIso3 = resolvedCountryIso3,
                    countryName = resolvedCountryName,
                    dialCode = resolvedDialCode,
                    latitude = defaultLat,
                    longitude = defaultLon,
                    cityName = resolvedCity,
                    neighborhoodName = defaultNeighborhood,
                    locationUpdatedAt = nowMs,
                    locationExpiresAt = expiresAtMs,
                    minAge = (signUpDraft?.minAge ?: 25L).coerceIn(18L, 99L),
                    maxAge = (signUpDraft?.maxAge ?: 38L).coerceIn((signUpDraft?.minAge ?: 25L).coerceIn(18L, 99L), 99L),
                    datingPreferences = signUpDraft?.datingPreferences ?: DatingPreferences(),
                    covenantAccepted = resolvedCovenantAccepted,
                    onboardingComplete = false
                )
                userRef.set(initialAccount.toCreateMap()).await()
            }
            val profileRef = db.collection("profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val resolvedOrigin = signUpDraft?.originGeo?.takeIf { it.hasAny() }
                    ?: com.example.domain.catalog.GeoAddressTier(
                        countryIso3 = resolvedCountryIso3,
                        countryName = resolvedCountryName
                    )
                val resolvedResidence = signUpDraft?.residenceGeo?.takeIf { it.hasAny() }
                    ?: com.example.domain.catalog.GeoAddressTier(
                        countryIso3 = resolvedCountryIso3,
                        countryName = resolvedCountryName,
                        city = resolvedCity,
                        district = defaultNeighborhood
                    )
                val resolvedNationalities = signUpDraft?.nationalities?.filter { it.isNotBlank() }
                    ?.ifEmpty { listOf(resolvedCountryIso3) }
                    ?: listOf(resolvedCountryIso3)
                val resolvedNativeLang = signUpDraft?.nativeLanguage?.trim()?.takeIf { it.isNotEmpty() } ?: "English"
                val resolvedSpokenLangs = signUpDraft?.spokenLanguages?.filter { it.isNotBlank() }?.distinct().orEmpty()
                val resolvedMarriageIntention = signUpDraft?.marriageIntention?.trim()?.takeIf { it.isNotEmpty() }
                    ?: com.example.domain.catalog.OrynFaithCatalog.marriageIntentionOptions.first()
                val initialProfile = DiscoveryProfile(
                    userId = uid,
                    displayName = resolvedName.take(60),
                    age = resolvedAge,
                    dateOfBirthIso = resolvedDob,
                    gender = resolvedGender,
                    interestedIn = defaultInterestedInForGender(resolvedGender),
                    maritalStatus = resolvedMaritalStatus,
                    faith = "Islam",
                    faithBranch = "Sunni",
                    schoolOfThought = "Hanafi",
                    hijabStatus = if (resolvedGender.equals("Man", ignoreCase = true) || resolvedGender.equals("Male", ignoreCase = true)) {
                        ""
                    } else {
                        signUpDraft?.hijabStatus?.takeIf { it.isNotBlank() }
                            ?: com.example.domain.catalog.OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED
                    },
                    hasChildren = signUpDraft?.hasChildren ?: false,
                    childrenCount = if (signUpDraft?.hasChildren == true) (signUpDraft.childrenCount) else 0,
                    willingToMarryWithChildren = signUpDraft?.willingToMarryWithChildren?.ifBlank { "Open" } ?: "Open",
                    primaryNationality = resolvedNationalities.firstOrNull() ?: resolvedCountryIso3,
                    nationalities = resolvedNationalities,
                    originGeo = resolvedOrigin,
                    residenceGeo = resolvedResidence,
                    nativeLanguage = resolvedNativeLang,
                    spokenLanguages = resolvedSpokenLangs,
                    languagePreferences = (listOf(resolvedNativeLang) + resolvedSpokenLangs).distinct(),
                    marriageIntention = resolvedMarriageIntention,
                    datingIntentions = resolvedMarriageIntention,
                    cityName = resolvedCity,
                    neighborhoodName = defaultNeighborhood,
                    latitude = obfuscated.latitude,
                    longitude = obfuscated.longitude,
                    geohash = obfuscated.geohash,
                    locationPrecision = obfuscated.precision,
                    mapDiscoveryEnabled = true,
                    locationExpiresAt = expiresAtMs,
                    phoneVerified = isPhoneVerified,
                    discoverable = false
                )
                profileRef.set(initialProfile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun seedFakePoolUsersToFirestore(
        regenerateRandom: Boolean = false,
        randomSeed: Long = System.currentTimeMillis(),
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<FakePoolSeedResult> {
        val path = "profiles"
        return try {
            val uid = requireUserId()
            val records = withContext(Dispatchers.Default) {
                OrynFakePoolSeedData.allSeedableAppPoolRecords(seed = randomSeed)
            }
            val query = db.collection("profiles").whereEqualTo("discoverable", true)
            val existingSnap = try {
                query.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                query.get().await()
            }
            val existingCreatedByUid = existingSnap.documents.associate { doc ->
                doc.id to (doc.getString("createdByUid").orEmpty())
            }
            val syntheticExistingCount = records.count { it.profile.userId in existingCreatedByUid }

            val toWrite = if (regenerateRandom) {
                records.filter { rec ->
                    val existingOwner = existingCreatedByUid[rec.profile.userId]
                    existingOwner == null || existingOwner == uid
                }
            } else {
                records.filter { it.profile.userId !in existingCreatedByUid }
            }

            if (toWrite.isEmpty()) {
                return Result.success(
                    FakePoolSeedResult(
                        totalCount = records.size,
                        seededCount = 0,
                        alreadyPresentCount = syntheticExistingCount
                    )
                )
            }

            var seededNow = 0
            var alreadyPresent = if (regenerateRandom) {
                records.count { rec ->
                    val owner = existingCreatedByUid[rec.profile.userId]
                    owner != null && owner != uid
                }
            } else {
                syntheticExistingCount
            }
            var failedNow = 0
            var processedCount = alreadyPresent
            var firstError: Exception? = null
            onProgress(processedCount, records.size)

            toWrite.chunked(50).forEach { chunk ->
                try {
                    val batch = db.batch()
                    chunk.forEach { rec ->
                        val docRef = db.collection("profiles").document(rec.profile.userId)
                        if (rec.profile.userId in existingCreatedByUid) {
                            batch.update(docRef, rec.toFirestoreUpdateMap())
                        } else {
                            batch.set(docRef, rec.toFirestoreMap(createdByUid = uid))
                        }
                    }
                    batch.commit().await()
                    seededNow += chunk.size
                    processedCount += chunk.size
                    onProgress(processedCount.coerceAtMost(records.size), records.size)
                } catch (batchEx: CancellationException) {
                    throw batchEx
                } catch (batchEx: Exception) {
                    if (firstError == null) firstError = batchEx
                    handleFirestoreError(batchEx, OperationType.WRITE, path)
                    // Fallback per-document so a single doc mismatch never blocks remaining writes
                    chunk.forEach { rec ->
                        val docRef = db.collection("profiles").document(rec.profile.userId)
                        try {
                            val snap = docRef.get().await()
                            if (snap.exists()) {
                                val owner = snap.getString("createdByUid").orEmpty()
                                if (regenerateRandom && owner == uid) {
                                    docRef.update(rec.toFirestoreUpdateMap()).await()
                                    seededNow += 1
                                } else {
                                    alreadyPresent += 1
                                }
                            } else {
                                docRef.set(rec.toFirestoreMap(createdByUid = uid)).await()
                                seededNow += 1
                            }
                        } catch (docEx: CancellationException) {
                            throw docEx
                        } catch (docEx: Exception) {
                            failedNow += 1
                            if (firstError == null) firstError = docEx
                            handleFirestoreError(docEx, OperationType.CREATE, docRef.path)
                        } finally {
                            processedCount += 1
                        }
                    }
                    onProgress(processedCount.coerceAtMost(records.size), records.size)
                }
            }

            val failure = firstError
            if (seededNow == 0 && alreadyPresent < records.size && failure != null) {
                return Result.failure(failure)
            }

            Result.success(
                FakePoolSeedResult(
                    totalCount = records.size,
                    seededCount = seededNow,
                    alreadyPresentCount = alreadyPresent,
                    failedCount = failedNow,
                    lastError = firstError?.localizedMessage
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOnboardingProfile(
        account: UserAccount,
        profile: DiscoveryProfile
    ): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(profile.displayName.isNotBlank()) { "Display name is required" }
            require(profile.age in 18L..99L) { "Age must be between 18 and 99" }

            val nowMs = System.currentTimeMillis()
            val expiresAtMs = nowMs + LocationPrivacyEngine.LOCATION_TTL_MILLIS
            val effectiveDiscoverable = !account.discreetMode && !account.sanctuaryBreak
            val normalizedPrecision = normalizeLocationPrecision(account.locationPrecision)
            val obfuscated = LocationPrivacyEngine.obfuscateCoordinates(
                rawLatitude = account.latitude,
                rawLongitude = account.longitude,
                saltUserId = uid,
                locationPrecision = normalizedPrecision
            )
            val normalizedAccount = account.copy(
                userId = uid,
                locationPrecision = normalizedPrecision,
                locationUpdatedAt = if (account.locationUpdatedAt > 0L) account.locationUpdatedAt else nowMs,
                locationExpiresAt = if (account.locationExpiresAt > 0L) account.locationExpiresAt else expiresAtMs
            )
            val hierarchy = ReligiousOntologyRegistry.defaultRegistry.resolveWorldviewHierarchy(
                rawReligion = profile.faith,
                rawBranch = profile.faithBranch,
                rawSchool = profile.schoolOfThought
            )
            val resolvedRelId = profile.religionId.ifBlank { hierarchy.first.resolvedConceptId.orEmpty() }
            val resolvedBrId = profile.branchId.ifBlank { hierarchy.second.resolvedConceptId.orEmpty() }
            val resolvedSchId = profile.schoolId.ifBlank { hierarchy.third.resolvedConceptId.orEmpty() }
            val semanticText = MatchingParticipant.buildSemanticText(
                faith = profile.faith,
                branch = profile.faithBranch,
                school = profile.schoolOfThought,
                practiceLevel = profile.practiceLevel,
                dietaryLiving = profile.dietaryLiving,
                reflectionHabit = profile.reflectionHabit,
                beliefs = profile.beliefs,
                practices = profile.religiousPractices,
                familyExpectations = profile.familyExpectations,
                marriageIntention = profile.marriageIntention,
                datingIntentions = profile.datingIntentions,
                familyPlans = profile.familyPlans,
                bio = profile.bio,
                promptAnswer = profile.promptAnswer
            )
            val (embeddingVec, textHash) = SemanticEmbeddingMatcher.defaultMatcher.getOrComputeEmbedding(
                rawText = semanticText,
                cachedVector = profile.cachedProfileEmbedding,
                cachedTextHash = profile.embeddingTextHash,
                cachedModelId = profile.embeddingModelId
            )

            // Enforce privacy rule: public DiscoveryProfile NEVER receives raw GPS coordinates
            val normalizedProfile = profile.copy(
                userId = uid,
                latitude = obfuscated.latitude,
                longitude = obfuscated.longitude,
                geohash = obfuscated.geohash,
                locationPrecision = obfuscated.precision,
                neighborhoodName = if (normalizedPrecision == "neighborhood") profile.neighborhoodName else "",
                mapDiscoveryEnabled = normalizedAccount.mapDiscoveryEnabled && effectiveDiscoverable,
                locationExpiresAt = normalizedAccount.locationExpiresAt,
                discoverable = effectiveDiscoverable,
                religionId = resolvedRelId,
                branchId = resolvedBrId,
                schoolId = resolvedSchId,
                cachedProfileEmbedding = embeddingVec,
                embeddingTextHash = textHash,
                embeddingModelId = SemanticEmbeddingMatcher.defaultMatcher.provider.modelId
            )

            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                userRef.set(normalizedAccount.toCreateMap()).await()
            } else {
                userRef.update(normalizedAccount.toUpdateMap()).await()
            }

            val profileRef = db.collection("profiles").document(uid)
            currentPath = profileRef.path
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                profileRef.set(normalizedProfile.toCreateMap()).await()
            } else {
                profileRef.update(normalizedProfile.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun updateVerificationStatus(
        idVerified: Boolean,
        verifiedDocType: String,
        photoVerified: Boolean
    ): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            if (userRef.get().await().exists()) {
                userRef.update(
                    mapOf(
                        "idVerified" to idVerified,
                        "verifiedDocType" to verifiedDocType.trim().take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val profileRef = db.collection("profiles").document(uid)
            currentPath = profileRef.path
            if (profileRef.get().await().exists()) {
                profileRef.update(
                    mapOf(
                        "idVerified" to idVerified,
                        "photoVerified" to (photoVerified || idVerified),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun markPhoneVerified(phoneNumber: String, channel: String): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanPhone = phoneNumber.trim().take(32)
            require(cleanPhone.length >= 6) { "Enter a valid phone number" }
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            userRef.update(
                mapOf(
                    "phoneNumber" to cleanPhone,
                    "phoneVerified" to true,
                    "phoneChannel" to channel.ifBlank { "sms" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val profileRef = db.collection("profiles").document(uid)
            currentPath = profileRef.path
            if (profileRef.get().await().exists()) {
                profileRef.update(
                    mapOf(
                        "phoneVerified" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun saveContactPhoneNumber(phoneNumber: String, channel: String): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanPhone = phoneNumber.trim().take(32)
            require(cleanPhone.length >= 6) { "Enter a valid phone number" }
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            userRef.update(
                mapOf(
                    "phoneNumber" to cleanPhone,
                    "phoneVerified" to false,
                    "phoneChannel" to channel.ifBlank { "sms" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val profileRef = db.collection("profiles").document(uid)
            currentPath = profileRef.path
            if (profileRef.get().await().exists()) {
                profileRef.update(
                    mapOf(
                        "phoneVerified" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun updateDiscoveryLocationAndPreferences(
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
    ): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val nowMs = System.currentTimeMillis()
            val expiresAtMs = nowMs + LocationPrivacyEngine.LOCATION_TTL_MILLIS
            val normalizedPrecision = normalizeLocationPrecision(locationPrecision)
            val obfuscated = LocationPrivacyEngine.obfuscateCoordinates(
                rawLatitude = latitude,
                rawLongitude = longitude,
                saltUserId = uid,
                locationPrecision = normalizedPrecision
            )

            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            val userUpdates = mutableMapOf<String, Any>(
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "cityName" to cityName.ifBlank { "London" }.take(100),
                "maxDistanceKm" to maxDistanceKm.coerceIn(5L, 500L),
                "locationPrecision" to normalizedPrecision,
                "reachMode" to normalizeReachMode(reachMode),
                "minAge" to minAge.coerceIn(18L, 99L),
                "maxAge" to maxAge.coerceIn(minAge.coerceIn(18L, 99L), 99L),
                "discreetMode" to discreetMode,
                "locationUpdatedAt" to nowMs,
                "locationExpiresAt" to expiresAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (neighborhoodName.isNotBlank()) {
                userUpdates["neighborhoodName"] = neighborhoodName.take(100)
            }
            userRef.update(userUpdates).await()

            val profileRef = db.collection("profiles").document(uid)
            currentPath = profileRef.path
            if (profileRef.get().await().exists()) {
                val profileUpdates = mutableMapOf<String, Any>(
                    "latitude" to obfuscated.latitude,
                    "longitude" to obfuscated.longitude,
                    "geohash" to obfuscated.geohash,
                    "locationPrecision" to obfuscated.precision,
                    "cityName" to cityName.ifBlank { "London" }.take(100),
                    "neighborhoodName" to if (normalizedPrecision == "neighborhood") neighborhoodName.take(100) else "",
                    "discoverable" to !discreetMode,
                    "locationExpiresAt" to expiresAtMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.update(profileUpdates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun updateMapDiscoverySettings(
        mapDiscoveryEnabled: Boolean,
        mapThemeMode: String
    ): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val normalizedTheme = when (mapThemeMode.trim().lowercase()) {
                "light", "dark", "immersive" -> mapThemeMode.trim().lowercase()
                else -> "auto"
            }
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            userRef.update(
                mapOf(
                    "mapDiscoveryEnabled" to mapDiscoveryEnabled,
                    "mapThemeMode" to normalizedTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val profileRef = db.collection("profiles").document(uid)
            currentPath = profileRef.path
            if (profileRef.get().await().exists()) {
                profileRef.update(
                    mapOf(
                        "mapDiscoveryEnabled" to mapDiscoveryEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun saveFavoriteVenues(venues: List<SavedDateVenue>): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            val serialized = venues.distinctBy { it.venueId }.take(20).map { v ->
                mapOf(
                    "venueId" to v.venueId.take(128),
                    "name" to v.name.take(120),
                    "category" to v.category.take(32),
                    "address" to v.address.take(200),
                    "cityName" to v.cityName.take(100),
                    "latitude" to v.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to v.longitude.coerceIn(-180.0, 180.0),
                    "rating" to v.rating.coerceIn(0.0, 5.0)
                )
            }
            userRef.update(
                mapOf(
                    "favoriteVenues" to serialized,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun saveDatingPreferences(
        datingPreferences: DatingPreferences,
        minAge: Long? = null,
        maxAge: Long? = null
    ): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            val payload = mutableMapOf<String, Any>(
                "datingPreferences" to datingPreferences.toFirestoreMap(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (minAge != null && maxAge != null) {
                val safeMin = minAge.coerceIn(18L, 99L)
                val safeMax = maxAge.coerceIn(safeMin, 99L)
                payload["minAge"] = safeMin
                payload["maxAge"] = safeMax
            }
            userRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun reportAndBlockProfile(
        targetUid: String,
        currentBlocked: List<String>,
        currentReported: List<String>
    ): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            userRef.update(
                mapOf(
                    "blockedUids" to (currentBlocked + targetUid).distinct().takeLast(100),
                    "reportedUids" to (currentReported + targetUid).distinct().takeLast(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun sendDatePlanMessage(
        match: MatchThread,
        venue: DateVenue,
        proposedTimeLabel: String,
        note: String,
        planStatus: String = "proposed"
    ): Result<Unit> {
        var currentPath = "matches/${match.id}/messages"
        return try {
            val uid = requireUserId()
            require(uid in match.participantUids) { "Not a participant of this match." }
            val normalizedStatus = when (planStatus.trim().lowercase()) {
                "accepted" -> "accepted"
                "alternative_suggested" -> "alternative_suggested"
                else -> "proposed"
            }
            val summaryText = note.trim().ifBlank {
                "Suggested a public meet-up at ${venue.name} ($proposedTimeLabel)"
            }.take(1000)

            val matchRef = db.collection("matches").document(match.id)
            val msgRef = matchRef.collection("messages").document()
            currentPath = msgRef.path

            val msgPayload = mapOf(
                "senderUid" to uid,
                "participantUids" to match.participantUids,
                "text" to summaryText,
                "messageType" to "date_plan",
                "datePlanVenueId" to venue.id.take(128),
                "datePlanVenueName" to venue.name.take(120),
                "datePlanVenueCategory" to venue.category.key.take(32),
                "datePlanAddress" to venue.address.take(200),
                "datePlanLat" to venue.latitude.coerceIn(-90.0, 90.0),
                "datePlanLon" to venue.longitude.coerceIn(-180.0, 180.0),
                "datePlanTimeLabel" to proposedTimeLabel.trim().take(80),
                "datePlanStatus" to normalizedStatus,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val matchUpdate = mapOf(
                "lastMessage" to "Date plan: ${venue.name}".take(500),
                "lastSenderUid" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(matchRef, matchUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun passProfile(targetUid: String, currentPassed: List<String>): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val updated = (currentPassed + targetUid).distinct().takeLast(100)
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            userRef.update(
                mapOf(
                    "passedUids" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun unpassProfile(targetUid: String, currentPassed: List<String>): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val updated = currentPassed.filterNot { it == targetUid }.distinct().takeLast(100)
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            userRef.update(
                mapOf(
                    "passedUids" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun sendLike(
        myProfile: DiscoveryProfile,
        targetProfile: DiscoveryProfile,
        note: String,
        incomingLikeFromTarget: ConnectionLike?,
        interactionType: String = "prompt_reply",
        promptQuestion: String = targetProfile.promptQuestion,
        targetPhotoCaption: String = ""
    ): Result<Boolean> {
        var currentPath = "likes"
        return try {
            val uid = requireUserId()
            require(targetProfile.userId.isNotBlank() && targetProfile.userId != uid)

            if (incomingLikeFromTarget != null && incomingLikeFromTarget.status == "pending") {
                respondToLike(incomingLikeFromTarget, accept = true, myProfile = myProfile)
                    .getOrThrow()
                return Result.success(true)
            }

            val normalizedType = when (interactionType.trim().lowercase()) {
                "card_like" -> "card_like"
                "photo_comment" -> "photo_comment"
                else -> "prompt_reply"
            }
            val likeId = "${uid}__${targetProfile.userId}"
            val likeRef = db.collection("likes").document(likeId)
            currentPath = likeRef.path
            val payload = mutableMapOf<String, Any>(
                "fromUid" to uid,
                "toUid" to targetProfile.userId,
                "participantUids" to listOf(uid, targetProfile.userId),
                "fromDisplayName" to myProfile.displayName.ifBlank { "Oryn Member" }.take(60),
                "fromAge" to myProfile.age.coerceIn(18L, 99L),
                "fromCity" to myProfile.cityName.ifBlank { "London" }.take(100),
                "fromFaithSummary" to myProfile.faithHierarchyLabel().take(140),
                "fromVerified" to (myProfile.idVerified || myProfile.phoneVerified),
                "toDisplayName" to targetProfile.displayName.ifBlank { "Oryn Member" }.take(60),
                "interactionType" to normalizedType,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (myProfile.photoUrl.isNotBlank()) payload["fromPhotoUrl"] = myProfile.photoUrl.take(500)
            if (targetProfile.photoUrl.isNotBlank()) payload["toPhotoUrl"] = targetProfile.photoUrl.take(500)
            if (note.isNotBlank()) payload["note"] = note.trim().take(300)
            if (promptQuestion.isNotBlank()) {
                payload["promptQuestion"] = promptQuestion.trim().take(120)
            }
            if (targetPhotoCaption.isNotBlank()) {
                payload["targetPhotoCaption"] = targetPhotoCaption.trim().take(160)
            }

            likeRef.set(payload).await()
            Result.success(false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun respondToLike(
        like: ConnectionLike,
        accept: Boolean,
        myProfile: DiscoveryProfile
    ): Result<Unit> {
        var currentPath = "likes/${like.id}"
        return try {
            val uid = requireUserId()
            require(like.toUid == uid) { "Only the recipient can respond to a connection request." }
            val newStatus = if (accept) "accepted" else "passed"
            val likeRef = db.collection("likes").document(like.id)

            if (!accept) {
                likeRef.update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(Unit)
            }

            val sortedPair = listOf(like.fromUid, uid).sorted()
            val matchId = "${sortedPair[0]}__${sortedPair[1]}"
            val matchRef = db.collection("matches").document(matchId)
            currentPath = matchRef.path

            val isUserA = sortedPair[0] == like.fromUid
            val userAName = if (isUserA) like.fromDisplayName else myProfile.displayName.ifBlank { "Oryn Member" }
            val userAPhoto = if (isUserA) like.fromPhotoUrl else myProfile.photoUrl
            val userBName = if (isUserA) myProfile.displayName.ifBlank { "Oryn Member" } else like.fromDisplayName
            val userBPhoto = if (isUserA) myProfile.photoUrl else like.fromPhotoUrl

            val matchPayload = mutableMapOf<String, Any>(
                "participantUids" to sortedPair,
                "createdByUid" to uid,
                "userAId" to sortedPair[0],
                "userAName" to userAName.take(60),
                "userBId" to sortedPair[1],
                "userBName" to userBName.take(60),
                "lastMessage" to (like.note.ifBlank { "You connected with intention. Say salaam or hello!" }).take(500),
                "lastSenderUid" to like.fromUid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (userAPhoto.isNotBlank()) matchPayload["userAPhoto"] = userAPhoto.take(500)
            if (userBPhoto.isNotBlank()) matchPayload["userBPhoto"] = userBPhoto.take(500)
            if (like.promptQuestion.isNotBlank()) matchPayload["icebreakerPrompt"] = like.promptQuestion.take(120)
            if (like.note.isNotBlank()) matchPayload["icebreakerNote"] = like.note.take(300)

            val batch = db.batch()
            batch.update(
                likeRef,
                mapOf(
                    "status" to "accepted",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(matchRef, matchPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        match: MatchThread,
        text: String,
        messageType: String = "text",
        audioDurationSeconds: Int = 0
    ): Result<Unit> {
        var currentPath = "matches/${match.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 1000) {
                "Message must be between 1 and 1000 characters."
            }
            require(uid in match.participantUids) { "Not a participant of this match." }

            val matchRef = db.collection("matches").document(match.id)
            val msgRef = matchRef.collection("messages").document()
            currentPath = msgRef.path

            val msgPayload = mutableMapOf<String, Any>(
                "senderUid" to uid,
                "participantUids" to match.participantUids,
                "text" to cleanText,
                "messageType" to messageType,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (audioDurationSeconds > 0) {
                msgPayload["audioDurationSeconds"] = audioDurationSeconds.coerceIn(0, 600)
            }
            val matchUpdate = mapOf(
                "lastMessage" to cleanText.take(500),
                "lastSenderUid" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(matchRef, matchUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun markMatchRead(matchId: String): Result<Unit> {
        val currentPath = "matches/$matchId"
        return try {
            requireUserId()
            db.collection("matches").document(matchId)
                .update(
                    mapOf(
                        "unreadCount" to 0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun updateMatchGameState(
        match: MatchThread,
        gameType: String,
        gameStatus: String
    ): Result<Unit> {
        val currentPath = "matches/${match.id}"
        return try {
            val uid = requireUserId()
            require(uid in match.participantUids) { "Not a participant of this match." }
            db.collection("matches").document(match.id)
                .update(
                    mapOf(
                        "activeGameType" to gameType.trim().take(32),
                        "activeGameStatus" to gameStatus.trim().take(32),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun closeMatchWithKindness(
        match: MatchThread,
        reasonText: String
    ): Result<Unit> {
        var currentPath = "matches/${match.id}"
        return try {
            val uid = requireUserId()
            require(uid in match.participantUids) { "Not a participant of this match." }
            val cleanReason = reasonText.trim().ifBlank { "Wishing you sincerity and peace ahead." }.take(1000)

            val matchRef = db.collection("matches").document(match.id)
            val msgRef = matchRef.collection("messages").document()
            currentPath = msgRef.path

            val closureMsg = mapOf(
                "senderUid" to uid,
                "participantUids" to match.participantUids,
                "text" to cleanReason,
                "messageType" to "kind_closure",
                "createdAt" to FieldValue.serverTimestamp()
            )
            val matchUpdate = mapOf(
                "closedWithKindness" to true,
                "closureReason" to cleanReason.take(300),
                "lastMessage" to "Closed with kindness",
                "lastSenderUid" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(msgRef, closureMsg)
            batch.update(matchRef, matchUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMyAccountAndProfile(): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            if (userRef.get().await().exists()) {
                userRef.delete().await()
            }
            val profileRef = db.collection("profiles").document(uid)
            currentPath = profileRef.path
            if (profileRef.get().await().exists()) {
                profileRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun loadOntologyOverlay(): Result<Int> {
        val path = "religious_ontology"
        return try {
            requireUserId()
            val snap = db.collection(path).get().await()
            var loaded = 0
            for (doc in snap.documents) {
                val data = doc.data ?: continue
                ReligiousOntologyRegistry.defaultRegistry.loadFromDocumentMap(doc.id, data)
                loaded++
            }
            if (loaded > 0) {
                PairwiseScoreCache.shared.invalidateAll()
            }
            Result.success(loaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
