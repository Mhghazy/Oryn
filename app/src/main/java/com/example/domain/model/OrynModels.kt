package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val phoneVerified: Boolean = false,
    val phoneChannel: String = "sms",
    val minAge: Long = 24L,
    val maxAge: Long = 38L,
    val maxDistanceKm: Long = 50L,
    val locationPrecision: String = "neighborhood",
    val reachMode: String = "local",
    val discreetMode: Boolean = false,
    val latitude: Double = 51.5074,
    val longitude: Double = -0.1278,
    val cityName: String = "London",
    val neighborhoodName: String = "Marylebone",
    val onboardingComplete: Boolean = false,
    val passedUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to userId,
            "phoneVerified" to phoneVerified,
            "phoneChannel" to phoneChannel.ifBlank { "sms" },
            "minAge" to minAge.coerceIn(18L, 99L),
            "maxAge" to maxAge.coerceIn(minAge.coerceIn(18L, 99L), 99L),
            "maxDistanceKm" to maxDistanceKm.coerceIn(5L, 500L),
            "locationPrecision" to locationPrecision.ifBlank { "neighborhood" },
            "reachMode" to reachMode.ifBlank { "local" },
            "discreetMode" to discreetMode,
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "cityName" to cityName.take(100),
            "onboardingComplete" to onboardingComplete,
            "passedUids" to passedUids.take(100),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (email.isNotBlank()) map["email"] = email.take(200)
        if (phoneNumber.isNotBlank()) map["phoneNumber"] = phoneNumber.take(32)
        if (neighborhoodName.isNotBlank()) map["neighborhoodName"] = neighborhoodName.take(100)
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class DiscoveryProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val age: Long = 28L,
    val gender: String = "Woman",
    val maritalStatus: String = "Never Married",
    val bio: String = "",
    val faith: String = "Muslim",
    val practiceLevel: String = "Practicing Regularly",
    val heritage: String = "",
    val occupation: String = "",
    val education: String = "",
    val cityName: String = "London",
    val neighborhoodName: String = "Marylebone",
    val latitude: Double = 51.5074,
    val longitude: Double = -0.1278,
    val lifestyleTags: List<String> = emptyList(),
    val promptQuestion: String = "Together, we could...",
    val promptAnswer: String = "",
    val photoUrl: String = "",
    val phoneVerified: Boolean = false,
    val photoVerified: Boolean = false,
    val discoverable: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun distanceKmFrom(otherLat: Double, otherLon: Double): Int {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(latitude - otherLat)
        val dLon = Math.toRadians(longitude - otherLon)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(otherLat)) * cos(Math.toRadians(latitude)) *
            sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadiusKm * c).toInt().coerceAtLeast(1)
    }

    fun completionPercent(): Int {
        val checks = listOf(
            displayName.isNotBlank(),
            bio.isNotBlank(),
            faith.isNotBlank(),
            occupation.isNotBlank(),
            heritage.isNotBlank(),
            promptAnswer.isNotBlank(),
            lifestyleTags.isNotEmpty(),
            phoneVerified,
            photoUrl.isNotBlank()
        )
        return (checks.count { it } * 100) / checks.size
    }

    fun toCreateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to userId,
            "displayName" to displayName.ifBlank { "Oryn Member" }.take(60),
            "age" to age.coerceIn(18L, 99L),
            "gender" to gender.ifBlank { "Prefer not to say" }.take(40),
            "faith" to faith.ifBlank { "Spiritual" }.take(60),
            "cityName" to cityName.ifBlank { "London" }.take(100),
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "phoneVerified" to phoneVerified,
            "photoVerified" to photoVerified,
            "discoverable" to discoverable,
            "lifestyleTags" to lifestyleTags.take(12),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (maritalStatus.isNotBlank()) map["maritalStatus"] = maritalStatus.take(60)
        if (bio.isNotBlank()) map["bio"] = bio.take(500)
        if (practiceLevel.isNotBlank()) map["practiceLevel"] = practiceLevel.take(60)
        if (heritage.isNotBlank()) map["heritage"] = heritage.take(100)
        if (occupation.isNotBlank()) map["occupation"] = occupation.take(80)
        if (education.isNotBlank()) map["education"] = education.take(80)
        if (neighborhoodName.isNotBlank()) map["neighborhoodName"] = neighborhoodName.take(100)
        if (promptQuestion.isNotBlank()) map["promptQuestion"] = promptQuestion.take(120)
        if (promptAnswer.isNotBlank()) map["promptAnswer"] = promptAnswer.take(400)
        if (photoUrl.isNotBlank()) map["photoUrl"] = photoUrl.take(500)
        return map
    }

    fun toUpdateMap(): Map<String, Any> = toCreateMap().toMutableMap().apply {
        remove("userId")
        remove("createdAt")
    }
}

@Keep
@IgnoreExtraProperties
data class ConnectionLike(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val participantUids: List<String> = emptyList(),
    val fromDisplayName: String = "",
    val fromAge: Long = 28L,
    val fromCity: String = "",
    val fromPhotoUrl: String = "",
    val toDisplayName: String = "",
    val toPhotoUrl: String = "",
    val note: String = "",
    val promptQuestion: String = "",
    val status: String = "pending",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchThread(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val userAId: String = "",
    val userAName: String = "",
    val userAPhoto: String = "",
    val userBId: String = "",
    val userBName: String = "",
    val userBPhoto: String = "",
    val icebreakerPrompt: String = "",
    val icebreakerNote: String = "",
    val lastMessage: String = "",
    val lastSenderUid: String = "",
    val lastMessageAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun partnerUid(myUid: String): String = if (userAId == myUid) userBId else userAId
    fun partnerName(myUid: String): String = if (userAId == myUid) userBName else userAName
    fun partnerPhoto(myUid: String): String = if (userAId == myUid) userBPhoto else userAPhoto
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "text",
    val createdAt: Timestamp? = null
)

data class MapboxPlace(
    val placeName: String,
    val cityName: String,
    val neighborhoodName: String,
    val latitude: Double,
    val longitude: Double
)

data class SignUpDraft(
    val displayName: String = "",
    val age: Long = 28L,
    val gender: String = "Woman",
    val cityName: String = "London",
    val email: String = "",
    val phoneNumber: String = "",
    val isVirtualEmailAlias: Boolean = false,
    val acceptedPledge: Boolean = false
)

