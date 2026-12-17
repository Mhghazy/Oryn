package com.example.domain.model

import androidx.annotation.Keep
import com.example.domain.catalog.CompoundGeoNationalityRule
import com.example.domain.catalog.GeoAddressTier
import com.example.domain.catalog.OrynFaithCatalog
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

@Keep
@IgnoreExtraProperties
data class PhotoStorySlot(
    val slotIndex: Int = 0,
    val url: String = "",
    val caption: String = ""
)

@Keep
@IgnoreExtraProperties
data class ProfilePromptItem(
    val promptId: String = "",
    val question: String = "",
    val answer: String = ""
)

@Keep
@IgnoreExtraProperties
data class SavedDateVenue(
    val venueId: String = "",
    val name: String = "",
    val category: String = "cafe",
    val address: String = "",
    val cityName: String = "London",
    val latitude: Double = 51.5203,
    val longitude: Double = -0.1554,
    val rating: Double = 4.7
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
    val acceptedSchools: List<String> = emptyList(),
    val rejectedTraditions: List<String> = emptyList(),
    val rejectedBranches: List<String> = emptyList(),
    val rejectedSchools: List<String> = emptyList(),
    val requiredBeliefs: List<String> = emptyList(),
    val requiredPractices: List<String> = emptyList(),
    val acceptedMarriageIntentions: List<String> = emptyList(),
    val requireSameReligion: Boolean = false,
    val requireSameBranch: Boolean = false,
    val requireSameSchool: Boolean = false,
    val acceptUnknownReligiousDetails: Boolean = false,
    val allowPartialReligiousHierarchyMatch: Boolean = true,
    val openToAllTraditions: Boolean = true,
    val preferredHijabStatus: String = OrynFaithCatalog.PREFERRED_HIJAB_NO_PREFERENCE,
    val hijabMandatory: Boolean = false,
    val preferredNationalities: List<String> = emptyList(),
    val nationalityMandatory: Boolean = false,
    val preferredOriginLocations: List<GeoAddressTier> = emptyList(),
    val originLocationMandatory: Boolean = false,
    val preferredResidenceLocations: List<GeoAddressTier> = emptyList(),
    val residenceLocationMandatory: Boolean = false,
    val preferredCompoundGeoQueries: List<CompoundGeoNationalityRule> = emptyList(),
    val compoundGeoMandatory: Boolean = false,
    val preferredMaritalStatuses: List<String> = emptyList(),
    val maritalStatusMandatory: Boolean = false,
    val acceptedLanguages: List<String> = emptyList(),
    val languageMandatory: Boolean = false,
    val marriageIntentionMandatory: Boolean = false,
    val childrenMandatory: Boolean = false,
    val scoringWeights: Map<String, Double> = emptyMap(),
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
    val mapDiscoveryEnabled: Boolean = true,
    val mapThemeMode: String = "auto", // auto | light | dark | immersive
    val locationUpdatedAt: Long = 0L,
    val locationExpiresAt: Long = 0L,
    val datingPreferences: DatingPreferences = DatingPreferences(),
    val favoriteVenues: List<SavedDateVenue> = emptyList(),
    val passedUids: List<String> = emptyList(),
    val blockedUids: List<String> = emptyList(),
    val reportedUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val clampedMinAge = minAge.coerceIn(18L, 99L)
        val clampedMaxAge = maxAge.coerceIn(clampedMinAge, 99L)
        val normalizedChannel = when (phoneChannel.trim().lowercase()) {
            "whatsapp" -> "whatsapp"
            "voice" -> "voice"
            else -> "sms"
        }
        val normalizedPrecision = when (locationPrecision.trim().lowercase()) {
            "city" -> "city"
            "regional", "commute" -> "regional"
            else -> "neighborhood"
        }
        val normalizedReach = when (reachMode.trim().lowercase()) {
            "regional" -> "regional"
            "worldwide" -> "worldwide"
            else -> "local"
        }
        val normalizedPriority = when (priorityOrder.trim().lowercase()) {
            "global_first" -> "global_first"
            else -> "local_first"
        }
        val sanitizedWeights = scoringWeights.entries
            .filter { it.key.isNotBlank() && it.value.isFinite() && it.value >= 0.0 }
            .take(12)
            .associate { it.key.trim().take(40) to it.value.coerceIn(0.0, 10.0) }
        return mutableMapOf<String, Any>(
            "userId" to userId,
            "email" to email.trim().take(200),
            "phoneNumber" to phoneNumber.trim().take(32),
            "phoneVerified" to phoneVerified,
            "phoneChannel" to normalizedChannel,
            "idVerified" to idVerified,
            "verifiedDocType" to verifiedDocType.trim().take(40),
            "passkeyEnabled" to passkeyEnabled,
            "countryIso3" to countryIso3.trim().ifBlank { "GBR" }.take(8),
            "countryName" to countryName.trim().ifBlank { "United Kingdom" }.take(80),
            "dialCode" to dialCode.trim().ifBlank { "+44" }.take(12),
            "minAge" to clampedMinAge,
            "maxAge" to clampedMaxAge,
            "maxDistanceKm" to maxDistanceKm.coerceIn(5L, 500L),
            "distanceMiles" to distanceMiles.coerceIn(3, 315),
            "locationPrecision" to normalizedPrecision,
            "reachMode" to normalizedReach,
            "priorityOrder" to normalizedPriority,
            "spiritualReach" to spiritualReach,
            "targetCountries" to targetCountries.map { it.trim().take(8) }.filter { it.isNotEmpty() }.distinct().take(25),
            "targetSubregions" to targetSubregions.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(25),
            "acceptedTraditions" to acceptedTraditions.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(15),
            "acceptedBranches" to acceptedBranches.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(20),
            "acceptedSchools" to acceptedSchools.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(20),
            "rejectedTraditions" to rejectedTraditions.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(15),
            "rejectedBranches" to rejectedBranches.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(20),
            "rejectedSchools" to rejectedSchools.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(20),
            "requiredBeliefs" to requiredBeliefs.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(15),
            "requiredPractices" to requiredPractices.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(15),
            "acceptedMarriageIntentions" to acceptedMarriageIntentions.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(10),
            "requireSameReligion" to requireSameReligion,
            "requireSameBranch" to requireSameBranch,
            "requireSameSchool" to requireSameSchool,
            "acceptUnknownReligiousDetails" to acceptUnknownReligiousDetails,
            "allowPartialReligiousHierarchyMatch" to allowPartialReligiousHierarchyMatch,
            "openToAllTraditions" to openToAllTraditions,
            "preferredHijabStatus" to when (preferredHijabStatus.trim()) {
                OrynFaithCatalog.PREFERRED_HIJAB_HIJAB,
                OrynFaithCatalog.PREFERRED_HIJAB_NO_HIJAB -> preferredHijabStatus.trim()
                else -> OrynFaithCatalog.PREFERRED_HIJAB_NO_PREFERENCE
            },
            "hijabMandatory" to hijabMandatory,
            "preferredNationalities" to preferredNationalities.map { it.trim().uppercase().take(12) }.filter { it.isNotEmpty() }.distinct().take(20),
            "nationalityMandatory" to nationalityMandatory,
            "preferredOriginLocations" to preferredOriginLocations.take(12).map { it.toFirestoreMap() },
            "originLocationMandatory" to originLocationMandatory,
            "preferredResidenceLocations" to preferredResidenceLocations.take(12).map { it.toFirestoreMap() },
            "residenceLocationMandatory" to residenceLocationMandatory,
            "preferredCompoundGeoQueries" to preferredCompoundGeoQueries.take(8).map { it.toFirestoreMap() },
            "compoundGeoMandatory" to compoundGeoMandatory,
            "preferredMaritalStatuses" to preferredMaritalStatuses.map { it.trim().take(48) }.filter { it.isNotEmpty() }.distinct().take(8),
            "maritalStatusMandatory" to maritalStatusMandatory,
            "acceptedLanguages" to acceptedLanguages.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(12),
            "languageMandatory" to languageMandatory,
            "marriageIntentionMandatory" to marriageIntentionMandatory,
            "childrenMandatory" to childrenMandatory,
            "scoringWeights" to sanitizedWeights,
            "verifiedMembersOnly" to verifiedMembersOnly,
            "readReceiptsEnabled" to readReceiptsEnabled,
            "quietHoursEnabled" to quietHoursEnabled,
            "discreetMode" to discreetMode,
            "sanctuaryBreak" to sanctuaryBreak,
            "nonNegotiableBoundaries" to nonNegotiableBoundaries,
            "presenceStatusEnabled" to presenceStatusEnabled,
            "dailyDigestEnabled" to dailyDigestEnabled,
            "digestTimeLabel" to digestTimeLabel.trim().ifBlank { "9:00 AM" }.take(32),
            "dialogueNotificationsEnabled" to dialogueNotificationsEnabled,
            "quietHoursStart" to quietHoursStart.trim().ifBlank { "10:00 PM" }.take(32),
            "quietHoursEnd" to quietHoursEnd.trim().ifBlank { "8:00 AM" }.take(32),
            "appLanguage" to appLanguage.trim().ifBlank { "English (UK)" }.take(60),
            "currencyCode" to currencyCode.trim().ifBlank { "GBP (£)" }.take(32),
            "dateCalendarFormat" to dateCalendarFormat.trim().ifBlank { "DD/MM/YYYY • Gregorian & Hijri rhythm notes" }.take(100),
            "masterKeyUpdatedLabel" to masterKeyUpdatedLabel.trim().take(80),
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "cityName" to cityName.trim().ifBlank { "London" }.take(100),
            "neighborhoodName" to neighborhoodName.trim().take(100),
            "covenantAccepted" to covenantAccepted,
            "onboardingComplete" to onboardingComplete,
            "mapDiscoveryEnabled" to mapDiscoveryEnabled,
            "mapThemeMode" to when (mapThemeMode.trim().lowercase()) {
                "light", "dark", "immersive" -> mapThemeMode.trim().lowercase()
                else -> "auto"
            },
            "locationUpdatedAt" to locationUpdatedAt.coerceAtLeast(0L),
            "locationExpiresAt" to locationExpiresAt.coerceAtLeast(0L),
            "datingPreferences" to datingPreferences.toFirestoreMap(),
            "favoriteVenues" to favoriteVenues.take(20).map { venue ->
                mapOf(
                    "venueId" to venue.venueId.take(128),
                    "name" to venue.name.take(120),
                    "category" to venue.category.take(32),
                    "address" to venue.address.take(200),
                    "cityName" to venue.cityName.take(100),
                    "latitude" to venue.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to venue.longitude.coerceIn(-180.0, 180.0),
                    "rating" to venue.rating.coerceIn(0.0, 5.0)
                )
            },
            "passedUids" to passedUids.map { it.trim() }.filter { it.isNotEmpty() }.distinct().takeLast(100),
            "blockedUids" to blockedUids.map { it.trim() }.filter { it.isNotEmpty() }.distinct().takeLast(100),
            "reportedUids" to reportedUids.map { it.trim() }.filter { it.isNotEmpty() }.distinct().takeLast(100),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toUpdateMap(): Map<String, Any> = toCreateMap().toMutableMap().apply {
        remove("userId")
        remove("createdAt")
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
    val faith: String = "Islam",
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
    val geohash: String = "",
    val locationPrecision: String = "neighborhood",
    val mapDiscoveryEnabled: Boolean = true,
    val locationExpiresAt: Long = 0L,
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
    val datingIntentions: String = "",
    val childrenStatus: String = "",
    val familyPlans: String = "",
    val drugs: String = "",
    val smoking: String = "",
    val marijuana: String = "",
    val drinking: String = "",
    val politics: String = "",
    val datingPreferences: DatingPreferences = DatingPreferences(),
    val hijabStatus: String = OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED, // Hijab | No Hijab | Undisclosed (female attribute)
    val hasChildren: Boolean? = null,
    val childrenCount: Int = 0,
    val willingToMarryWithChildren: String = "", // Yes | No | Open
    val nationalities: List<String> = emptyList(),
    val originGeo: GeoAddressTier = GeoAddressTier(),
    val residenceGeo: GeoAddressTier = GeoAddressTier(),
    val nativeLanguage: String = "",
    val spokenLanguages: List<String> = emptyList(),
    val religionId: String = "",
    val branchId: String = "",
    val schoolId: String = "",
    val secondarySchoolIds: List<String> = emptyList(),
    val beliefs: List<String> = emptyList(),
    val religiousPractices: List<String> = emptyList(),
    val religiousImportance: String = "",
    val marriageIntention: String = "",
    val familyExpectations: List<String> = emptyList(),
    val languagePreferences: List<String> = listOf("English"),
    val isSynthetic: Boolean = false,
    val cachedProfileEmbedding: List<Double> = emptyList(),
    val embeddingTextHash: String = "",
    val embeddingModelId: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun resolvedNationalities(): List<String> =
        nationalities.map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty {
            listOf(primaryNationality.trim(), dualNationality.trim()).filter { it.isNotEmpty() }
        }.distinct()

    fun resolvedSpokenLanguages(): List<String> =
        (listOf(nativeLanguage) + spokenLanguages + languagePreferences)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun resolvedChildrenYesNo(): String = when (hasChildren) {
        true -> "Yes"
        false -> "No"
        null -> DatingPreferences.normalizeChildrenStatusLabel(childrenStatus)
    }

    fun resolvedOriginGeo(): GeoAddressTier {
        if (originGeo.hasAny()) return originGeo
        val iso = primaryNationality.trim()
        return if (iso.isNotBlank() || hometown.isNotBlank()) {
            GeoAddressTier(
                countryIso3 = iso,
                city = hometown.substringBefore(',').trim()
            )
        } else GeoAddressTier()
    }

    fun resolvedResidenceGeo(): GeoAddressTier {
        if (residenceGeo.hasAny()) return residenceGeo
        return GeoAddressTier(
            city = cityName.trim(),
            district = neighborhoodName.trim()
        )
    }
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
        val resolvedGender = when (gender.trim().lowercase()) {
            "man", "male" -> "Man"
            else -> "Woman"
        }
        val resolvedInterestedIn = interestedIn.ifEmpty { defaultInterestedInForGender(resolvedGender) }.take(4)
        val resolvedHijab = when {
            resolvedGender == "Man" -> ""
            hijabStatus.equals(OrynFaithCatalog.HIJAB_STATUS_HIJAB, ignoreCase = true) -> OrynFaithCatalog.HIJAB_STATUS_HIJAB
            hijabStatus.equals(OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB, ignoreCase = true) -> OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB
            else -> OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED
        }
        val resolvedNatList = resolvedNationalities().map { it.uppercase().take(12) }.take(8)
        val effectiveHasChildren = hasChildren ?: when (DatingPreferences.normalizeChildrenStatusLabel(childrenStatus)) {
            "Yes" -> true
            "No" -> false
            else -> null
        }
        val effectiveChildrenCount = if (effectiveHasChildren == true) childrenCount.coerceIn(0, 20) else 0
        val resolvedMarriageIntention = marriageIntention.ifBlank { datingIntentions }.trim()
        val resolvedOrigin = resolvedOriginGeo()
        val resolvedResidence = resolvedResidenceGeo()
        val resolvedAllLanguages = resolvedSpokenLanguages().take(10)
        val normalizedGallery = galleryPhotos
            .filter { it.url.isNotBlank() }
            .take(6)
            .map { slot ->
                mapOf(
                    "slotIndex" to slot.slotIndex.coerceIn(0, 5),
                    "url" to slot.url.trim().take(500),
                    "caption" to slot.caption.trim().take(160)
                )
            }
        return mutableMapOf<String, Any>(
            "userId" to userId,
            "displayName" to displayName.trim().ifBlank { "Oryn Member" }.take(60),
            "age" to age.coerceIn(18L, 99L),
            "dateOfBirthIso" to dateOfBirthIso.trim().take(20),
            "gender" to resolvedGender,
            "interestedIn" to resolvedInterestedIn,
            "maritalStatus" to maritalStatus.trim().take(60),
            "bio" to bio.trim().take(500),
            "faith" to faith.trim().ifBlank { "Prefer not to disclose" }.take(60),
            "faithBranch" to faithBranch.trim().take(60),
            "schoolOfThought" to schoolOfThought.trim().take(60),
            "practiceLevel" to practiceLevel.trim().take(60),
            "dietaryLiving" to dietaryLiving.trim().take(80),
            "reflectionHabit" to reflectionHabit.trim().take(100),
            "customFaithWriteIn" to customFaithWriteIn.trim().take(80),
            "heightCm" to heightCm.coerceIn(135, 220),
            "fitnessRhythm" to fitnessRhythm.trim().take(80),
            "heritage" to heritage.trim().take(100),
            "primaryNationality" to primaryNationality.trim().take(8),
            "dualNationality" to dualNationality.trim().take(8),
            "hometown" to hometown.trim().take(100),
            "occupation" to occupation.trim().take(80),
            "companyOrStudio" to companyOrStudio.trim().take(80),
            "education" to education.trim().take(80),
            "almaMater" to almaMater.trim().take(80),
            "cityName" to cityName.trim().ifBlank { "London" }.take(100),
            "neighborhoodName" to if (locationPrecision.equals("city", ignoreCase = true) || locationPrecision.equals("regional", ignoreCase = true)) {
                ""
            } else {
                neighborhoodName.trim().take(100)
            },
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "geohash" to geohash.ifBlank {
                com.oryn.app.core.util.GeohashHelper.encode(
                    latitude.coerceIn(-90.0, 90.0),
                    longitude.coerceIn(-180.0, 180.0),
                    precision = 5
                )
            }.take(12),
            "locationPrecision" to when (locationPrecision.trim().lowercase()) {
                "city" -> "city"
                "regional", "commute" -> "regional"
                else -> "neighborhood"
            },
            "mapDiscoveryEnabled" to mapDiscoveryEnabled,
            "locationExpiresAt" to locationExpiresAt.coerceAtLeast(0L),
            "lifestyleTags" to lifestyleTags.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(12),
            "promptQuestion" to promptQuestion.trim().take(120),
            "promptAnswer" to promptAnswer.trim().take(400),
            "secondaryPromptQuestion" to secondaryPromptQuestion.trim().take(120),
            "secondaryPromptAnswer" to secondaryPromptAnswer.trim().take(400),
            "voiceIntroLabel" to voiceIntroLabel.trim().take(100),
            "voiceIntroSeconds" to voiceIntroSeconds.coerceIn(0, 180),
            "photoUrl" to photoUrl.trim().take(500),
            "galleryPhotos" to normalizedGallery,
            "phoneVerified" to phoneVerified,
            "photoVerified" to (photoVerified || idVerified),
            "idVerified" to idVerified,
            "discoverable" to discoverable,
            "compatibilityHighlights" to compatibilityHighlights.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(6),
            "datingIntentions" to datingIntentions.trim().take(60),
            "childrenStatus" to childrenStatus.trim().take(60),
            "familyPlans" to familyPlans.trim().take(60),
            "drugs" to drugs.trim().take(40),
            "smoking" to smoking.trim().take(40),
            "marijuana" to marijuana.trim().take(40),
            "drinking" to drinking.trim().take(40),
            "politics" to politics.trim().take(40),
            "datingPreferences" to datingPreferences.toFirestoreMap(),
            "hijabStatus" to resolvedHijab,
            "hasChildren" to (effectiveHasChildren ?: false),
            "childrenCount" to effectiveChildrenCount,
            "willingToMarryWithChildren" to willingToMarryWithChildren.trim().take(24),
            "nationalities" to resolvedNatList,
            "originGeo" to resolvedOrigin.toFirestoreMap(),
            "residenceGeo" to resolvedResidence.toFirestoreMap(),
            "nativeLanguage" to nativeLanguage.trim().take(40),
            "spokenLanguages" to spokenLanguages.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(10),
            "religionId" to religionId.trim().take(64),
            "branchId" to branchId.trim().take(64),
            "schoolId" to schoolId.trim().take(64),
            "secondarySchoolIds" to secondarySchoolIds.map { it.trim().take(64) }.filter { it.isNotEmpty() }.distinct().take(8),
            "beliefs" to beliefs.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(15),
            "religiousPractices" to religiousPractices.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(15),
            "religiousImportance" to religiousImportance.trim().take(48),
            "marriageIntention" to resolvedMarriageIntention.take(60),
            "familyExpectations" to familyExpectations.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(12),
            "languagePreferences" to resolvedAllLanguages,
            "isSynthetic" to isSynthetic,
            "cachedProfileEmbedding" to cachedProfileEmbedding.filter { it.isFinite() }.take(256),
            "embeddingTextHash" to embeddingTextHash.trim().take(80),
            "embeddingModelId" to embeddingModelId.trim().take(64),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toUpdateMap(): Map<String, Any> = toCreateMap().toMutableMap().apply {
        remove("userId")
        remove("createdAt")
    }
}

fun defaultInterestedInForGender(gender: String): List<String> = when (gender.trim().lowercase()) {
    "man", "male" -> listOf("Woman")
    "woman", "female" -> listOf("Man")
    else -> emptyList()
}

fun displayGenderLabel(gender: String): String = when (gender.trim().lowercase()) {
    "man", "male" -> "Male"
    "woman", "female" -> "Female"
    else -> gender.ifBlank { "Member" }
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
    fun partnerName(myUid: String): String =
        (if (userAId == myUid) userBName else userAName).ifBlank { "Oryn Member" }
    fun partnerPhoto(myUid: String): String = if (userAId == myUid) userBPhoto else userAPhoto
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "text", // text | prompt_reply | voice_note | call_invite | game_invite | kind_closure | date_plan
    val audioDurationSeconds: Int = 0,
    val audioWaveform: List<Float> = emptyList(),
    val callAccepted: Boolean = false,
    val replyToQuote: String = "",
    val datePlanVenueId: String = "",
    val datePlanVenueName: String = "",
    val datePlanVenueCategory: String = "",
    val datePlanAddress: String = "",
    val datePlanLat: Double = 0.0,
    val datePlanLon: Double = 0.0,
    val datePlanTimeLabel: String = "",
    val datePlanStatus: String = "", // proposed | accepted | alternative_suggested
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
    val hijabStatus: String = OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED,
    val nationalities: List<String> = listOf("GBR"),
    val originGeo: GeoAddressTier = GeoAddressTier(region = "Europe", countryIso3 = "GBR", countryName = "United Kingdom"),
    val residenceGeo: GeoAddressTier = GeoAddressTier(region = "Europe", countryIso3 = "GBR", countryName = "United Kingdom", city = "London"),
    val nativeLanguage: String = "English",
    val spokenLanguages: List<String> = emptyList(),
    val marriageIntention: String = OrynFaithCatalog.marriageIntentionOptions.first(),
    val hasChildren: Boolean = false,
    val childrenCount: Int = 0,
    val willingToMarryWithChildren: String = "Open",
    val countryIso3: String = "GBR",
    val countryName: String = "United Kingdom",
    val dialCode: String = "+44",
    val cityName: String = "London",
    val email: String = "",
    val phoneNumber: String = "",
    val isVirtualEmailAlias: Boolean = false,
    val acceptedPledge: Boolean = false,
    val minAge: Long = 25L,
    val maxAge: Long = 38L,
    val datingPreferences: DatingPreferences = DatingPreferences()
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
