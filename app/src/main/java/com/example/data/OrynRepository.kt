package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.model.ChatMessage
import com.example.domain.model.ConnectionLike
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MatchThread
import com.example.domain.model.SignUpDraft
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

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
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DiscoveryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
            .collect { emit(it) }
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
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun ensureAccountInitialized(
        email: String,
        displayName: String,
        phoneNumber: String = "",
        signUpDraft: SignUpDraft? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))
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
            ?: displayName.trim().ifBlank { "Oryn Member" }
        val resolvedAge = (signUpDraft?.age ?: 28L).coerceIn(18L, 99L)
        val resolvedGender = signUpDraft?.gender?.trim()?.takeIf { it.isNotEmpty() }?.take(40) ?: "Woman"
        val resolvedEmail = signUpDraft?.email?.trim()?.takeIf { it.isNotEmpty() }
            ?: email.trim()

        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val initialAccount = UserAccount(
                    userId = uid,
                    email = resolvedEmail,
                    phoneNumber = phoneNumber,
                    phoneVerified = phoneNumber.isNotBlank(),
                    latitude = defaultLat,
                    longitude = defaultLon,
                    cityName = resolvedCity,
                    neighborhoodName = defaultNeighborhood,
                    onboardingComplete = false
                )
                userRef.set(initialAccount.toCreateMap()).await()
            }
            val profileRef = db.collection("profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val initialProfile = DiscoveryProfile(
                    userId = uid,
                    displayName = resolvedName.take(60),
                    age = resolvedAge,
                    gender = resolvedGender,
                    interestedIn = defaultInterestedInForGender(resolvedGender),
                    faith = "Muslim",
                    cityName = resolvedCity,
                    neighborhoodName = defaultNeighborhood,
                    latitude = defaultLat,
                    longitude = defaultLon,
                    phoneVerified = phoneNumber.isNotBlank(),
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

    suspend fun saveOnboardingProfile(
        account: UserAccount,
        profile: DiscoveryProfile
    ): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(profile.displayName.isNotBlank()) { "Display name is required" }
            require(profile.age in 18L..99L) { "Age must be between 18 and 99" }

            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                userRef.set(account.copy(userId = uid).toCreateMap()).await()
            } else {
                val updateAccountMap = mutableMapOf<String, Any>(
                    "phoneVerified" to account.phoneVerified,
                    "phoneChannel" to account.phoneChannel.ifBlank { "sms" },
                    "minAge" to account.minAge.coerceIn(18L, 99L),
                    "maxAge" to account.maxAge.coerceIn(account.minAge.coerceIn(18L, 99L), 99L),
                    "maxDistanceKm" to account.maxDistanceKm.coerceIn(5L, 500L),
                    "locationPrecision" to account.locationPrecision.ifBlank { "neighborhood" },
                    "reachMode" to account.reachMode.ifBlank { "local" },
                    "discreetMode" to account.discreetMode,
                    "latitude" to account.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to account.longitude.coerceIn(-180.0, 180.0),
                    "cityName" to account.cityName.ifBlank { "London" }.take(100),
                    "onboardingComplete" to account.onboardingComplete,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (account.phoneNumber.isNotBlank()) {
                    updateAccountMap["phoneNumber"] = account.phoneNumber.take(32)
                }
                if (account.neighborhoodName.isNotBlank()) {
                    updateAccountMap["neighborhoodName"] = account.neighborhoodName.take(100)
                }
                userRef.update(updateAccountMap).await()
            }

            val profileRef = db.collection("profiles").document(uid)
            currentPath = profileRef.path
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                profileRef.set(profile.copy(userId = uid).toCreateMap()).await()
            } else {
                profileRef.update(profile.copy(userId = uid).toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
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
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            val userUpdates = mutableMapOf<String, Any>(
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "cityName" to cityName.ifBlank { "London" }.take(100),
                "maxDistanceKm" to maxDistanceKm.coerceIn(5L, 500L),
                "locationPrecision" to locationPrecision,
                "reachMode" to reachMode,
                "minAge" to minAge.coerceIn(18L, 99L),
                "maxAge" to maxAge.coerceIn(minAge.coerceIn(18L, 99L), 99L),
                "discreetMode" to discreetMode,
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
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "cityName" to cityName.ifBlank { "London" }.take(100),
                    "discoverable" to !discreetMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (neighborhoodName.isNotBlank()) {
                    profileUpdates["neighborhoodName"] = neighborhoodName.take(100)
                }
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

    suspend fun sendLike(
        myProfile: DiscoveryProfile,
        targetProfile: DiscoveryProfile,
        note: String,
        incomingLikeFromTarget: ConnectionLike?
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
                "toDisplayName" to targetProfile.displayName.ifBlank { "Oryn Member" }.take(60),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (myProfile.photoUrl.isNotBlank()) payload["fromPhotoUrl"] = myProfile.photoUrl.take(500)
            if (targetProfile.photoUrl.isNotBlank()) payload["toPhotoUrl"] = targetProfile.photoUrl.take(500)
            if (note.isNotBlank()) payload["note"] = note.trim().take(300)
            if (targetProfile.promptQuestion.isNotBlank()) {
                payload["promptQuestion"] = targetProfile.promptQuestion.take(120)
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
        messageType: String = "text"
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

            val msgPayload = mapOf(
                "senderUid" to uid,
                "participantUids" to match.participantUids,
                "text" to cleanText,
                "messageType" to messageType,
                "createdAt" to FieldValue.serverTimestamp()
            )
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
}
