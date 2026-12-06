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

enum class DemoPersona(val displayLabel: String, val userId: String) {
    MAYA("Maya (28, London)", "demo_maya_28"),
    OMAR("Omar (30, London)", "demo_omar_30"),
    CUSTOM("Your Session", "local_custom")
}

enum class IdDocumentType(val label: String, val requiresBackSide: Boolean, val description: String) {
    NATIONAL_ID("National ID", true, "Front & back capture with corner alignment"),
    DRIVING_LICENSE("Driving License", true, "Front & back photocard scan"),
    PASSPORT("International Passport", false, "Bio page with live MRZ detection")
}

data class IdVerificationTelemetry(
    val documentType: IdDocumentType = IdDocumentType.NATIONAL_ID,
    val capturingBackSide: Boolean = false,
    val frontCaptured: Boolean = false,
    val backCaptured: Boolean = false,
    val selfieCaptured: Boolean = false,
    val lightingScore: Float = 0.94f,
    val glareScore: Float = 0.08f,
    val distanceAligned: Boolean = true,
    val mrzOrBarcodeDetected: Boolean = true,
    val simulateLowLightIssue: Boolean = false,
    val status: String = "unverified", // unverified | pending_review | verified
    val vaultHash: String = "e3b0c44298fc1c149afbf4c8996fb924"
)

data class PhotoStorySlot(
    val slotIndex: Int,
    val url: String = "",
    val caption: String = ""
)

data class ProfilePromptItem(
    val promptId: String,
    val question: String,
    val answer: String
)

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val phoneVerified: Boolean = false,
    val phoneChannel: String = "sms",
    val idVerified: Boolean = false,
    val verifiedDocType: String = "",
    val passkeyEnabled: Boolean = false,
    val countryIso3: String = "GBR",
    val countryName: String = "United Kingdom",
    val dialCode: String = "+44",
    val minAge: Long = 25L,
    val maxAge: Long = 38L,
    val maxDistanceKm: Long = 48L,
    val distanceMiles: Int = 30,
    val locationPrecision: String = "neighborhood", // neighborhood | city | commute
    val reachMode: String = "local", // local | regional | worldwide
    val priorityOrder: String = "local_first", // local_first | global_first
    val spiritualReach: Boolean = true,
    val targetCountries: List<String> = listOf("GBR", "CAN", "USA"),
    val targetSubregions: List<String> = listOf("London & South East"),
    val acceptedTraditions: List<String> = emptyList(),
    val acceptedBranches: List<String> = emptyList(),
    val openToAllTraditions: Boolean = true,
    val verifiedMembersOnly: Boolean = false,
    val readReceiptsEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val discreetMode: Boolean = false,
    val sanctuaryBreak: Boolean = false,
    val nonNegotiableBoundaries: Boolean = true,
    val presenceStatusEnabled: Boolean = false,
    val dailyDigestEnabled: Boolean = true,
    val digestTimeLabel: String = "9:00 AM",
    val dialogueNotificationsEnabled: Boolean = true,
    val quietHoursStart: String = "10:00 PM",
    val quietHoursEnd: String = "8:00 AM",
    val appLanguage: String = "English (UK)",
    val currencyCode: String = "GBP (£)",
    val dateCalendarFormat: String = "DD/MM/YYYY • Gregorian & Hijri rhythm notes",
    val masterKeyUpdatedLabel: String = "Last updated 4 months ago",
    val latitude: Double = 51.5203,
    val longitude: Double = -0.1554,
    val cityName: String = "London",
    val neighborhoodName: String = "Marylebone",
    val covenantAccepted: Boolean = true,
    val onboardingComplete: Boolean = false,
    val passedUids: List<String> = emptyList(),
    val blockedUids: List<String> = emptyList(),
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
            "locationPrecision" to when (locationPrecision) {
                "city" -> "city"
                "regional", "commute" -> "regional"
                else -> "neighborhood"
            },
            "reachMode" to reachMode.ifBlank { "local" },
            "discreetMode" to discreetMode,
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "cityName" to cityName.take(100),
            "onboardingComplete" to onboardingComplete,
            "passedUids" to passedUids.take(100),
            "blockedUids" to blockedUids.take(100),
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
    val dateOfBirthIso: String = "1998-03-28",
    val gender: String = "Woman",
    val interestedIn: List<String> = emptyList(),
    val maritalStatus: String = "Single",
    val bio: String = "",
    val faith: String = "Muslim",
    val faithBranch: String = "Sunni",
    val schoolOfThought: String = "Hanafi",
    val practiceLevel: String = "Practicing Regularly",
    val dietaryLiving: String = "Mindful & Conscious Dining",
    val reflectionHabit: String = "Morning reflection and gratitude",
    val customFaithWriteIn: String = "",
    val heightCm: Int = 172,
    val fitnessRhythm: String = "Active & Grounded",
    val heritage: String = "",
    val primaryNationality: String = "GBR",
    val dualNationality: String = "",
    val hometown: String = "",
    val occupation: String = "",
    val companyOrStudio: String = "",
    val education: String = "",
    val almaMater: String = "",
    val cityName: String = "London",
    val neighborhoodName: String = "Marylebone",
    val latitude: Double = 51.5203,
    val longitude: Double = -0.1554,
    val lifestyleTags: List<String> = emptyList(),
    val promptQuestion: String = "My non-negotiable on values and intentional life...",
    val promptAnswer: String = "",
    val secondaryPromptQuestion: String = "A typical weekend morning looks like...",
    val secondaryPromptAnswer: String = "",
    val voiceIntroLabel: String = "Morning studio rituals & city walks",
    val voiceIntroSeconds: Int = 24,
    val photoUrl: String = "",
    val galleryPhotos: List<PhotoStorySlot> = emptyList(),
    val phoneVerified: Boolean = false,
    val photoVerified: Boolean = false,
    val idVerified: Boolean = false,
    val discoverable: Boolean = true,
    val compatibilityHighlights: List<String> = emptyList(),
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

    fun faithHierarchyLabel(): String =
        listOf(faith, faithBranch, schoolOfThought)
            .filter { it.isNotBlank() && it != "Other" }
            .ifEmpty { listOf(customFaithWriteIn.ifBlank { faith }) }
            .distinct()
            .joinToString(" • ")

    fun completionPercent(): Int {
        val photoCount = (listOf(photoUrl).filter { it.isNotBlank() } + galleryPhotos.map { it.url }.filter { it.isNotBlank() }).distinct().size
        val checks = listOf(
            displayName.isNotBlank(),
            bio.isNotBlank(),
            faith.isNotBlank(),
            faithBranch.isNotBlank(),
            occupation.isNotBlank(),
            education.isNotBlank(),
            heritage.isNotBlank(),
            promptAnswer.isNotBlank(),
            lifestyleTags.isNotEmpty(),
            phoneVerified || idVerified,
            photoCount >= 1,
            heightCm in 135..220
        )
        return (checks.count { it } * 100) / checks.size
    }

    fun toCreateMap(): Map<String, Any> {
        val resolvedInterestedIn = interestedIn.ifEmpty { defaultInterestedInForGender(gender) }
        val map = mutableMapOf<String, Any>(
            "userId" to userId,
            "displayName" to displayName.ifBlank { "Oryn Member" }.take(60),
            "age" to age.coerceIn(18L, 99L),
            "gender" to when (gender.trim().lowercase()) {
                "man" -> "Man"
                "woman" -> "Woman"
                else -> "Woman"
            },
            "interestedIn" to resolvedInterestedIn.take(4),
            "faith" to faith.ifBlank { "Spiritual" }.take(60),
            "cityName" to cityName.ifBlank { "London" }.take(100),
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "phoneVerified" to phoneVerified,
            "photoVerified" to (photoVerified || idVerified),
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

fun defaultInterestedInForGender(gender: String): List<String> = when (gender.trim().lowercase()) {
    "man" -> listOf("Woman")
    "woman" -> listOf("Man")
    else -> emptyList()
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
    val fromFaithSummary: String = "",
    val fromVerified: Boolean = true,
    val fromPhotoUrl: String = "",
    val toDisplayName: String = "",
    val toPhotoUrl: String = "",
    val interactionType: String = "prompt_reply", // card_like | photo_comment | prompt_reply
    val note: String = "",
    val promptQuestion: String = "",
    val targetPhotoCaption: String = "",
    val status: String = "pending", // pending | accepted | passed | kind_closure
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
    val unreadCount: Int = 0,
    val activeGameType: String? = null, // chess | pong | alignment_quiz
    val activeGameStatus: String? = null, // in_progress | invitation_sent | completed
    val closedWithKindness: Boolean = false,
    val closureReason: String = "",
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
    val messageType: String = "text", // text | prompt_reply | voice_note | call_invite | game_invite | kind_closure
    val audioDurationSeconds: Int = 0,
    val audioWaveform: List<Float> = emptyList(),
    val callAccepted: Boolean = false,
    val replyToQuote: String = "",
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
    val dateOfBirthIso: String = "1998-03-28",
    val age: Long = 28L,
    val gender: String = "Woman",
    val relationshipStatus: String = "Single",
    val countryIso3: String = "GBR",
    val countryName: String = "United Kingdom",
    val dialCode: String = "+44",
    val cityName: String = "London",
    val email: String = "",
    val phoneNumber: String = "",
    val isVirtualEmailAlias: Boolean = false,
    val acceptedPledge: Boolean = false
)

enum class RecoveryStep {
    LOOKUP,
    OTP_CHANNEL,
    VOICE_CALL_SPOKEN,
    PASSKEY_BIOMETRIC,
    RESET_PASSWORD,
    RESTORED
}

data class AccountRecoveryState(
    val step: RecoveryStep = RecoveryStep.LOOKUP,
    val usePhoneMode: Boolean = true,
    val dialCode: String = "+44",
    val phoneInput: String = "+44 7700 900123",
    val emailInput: String = "maya.patel@privaterelay.oryn.app",
    val channel: String = "sms", // sms | whatsapp | voice | email
    val expectedCode: String = "482910",
    val otpInput: String = "",
    val countdownSeconds: Int = 0,
    val failedAttempts: Int = 0,
    val isLockedBriefly: Boolean = false,
    val spokenCallActive: Boolean = false,
    val spokenSpeakerOn: Boolean = true,
    val passkeyConfirmed: Boolean = false,
    val newPassword: String = "",
    val confirmPassword: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null
)
