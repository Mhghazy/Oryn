package com.example

import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.PhotoStorySlot
import com.example.domain.model.UserAccount
import com.google.firebase.firestore.FieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserDataSyncSerializationTest {

    private val userAccountAllowedKeys = setOf(
        "userId", "email", "phoneNumber", "phoneVerified", "phoneChannel",
        "idVerified", "verifiedDocType", "passkeyEnabled",
        "countryIso3", "countryName", "dialCode",
        "minAge", "maxAge", "maxDistanceKm", "distanceMiles",
        "locationPrecision", "reachMode", "priorityOrder", "spiritualReach",
        "targetCountries", "targetSubregions", "acceptedTraditions", "acceptedBranches",
        "acceptedSchools", "rejectedTraditions", "rejectedBranches", "rejectedSchools",
        "requiredBeliefs", "requiredPractices", "acceptedMarriageIntentions",
        "requireSameReligion", "requireSameBranch", "requireSameSchool",
        "acceptUnknownReligiousDetails", "allowPartialReligiousHierarchyMatch", "openToAllTraditions",
        "preferredHijabStatus", "hijabMandatory",
        "preferredNationalities", "nationalityMandatory",
        "preferredOriginLocations", "originLocationMandatory",
        "preferredResidenceLocations", "residenceLocationMandatory",
        "preferredCompoundGeoQueries", "compoundGeoMandatory",
        "preferredMaritalStatuses", "maritalStatusMandatory",
        "acceptedLanguages", "languageMandatory",
        "marriageIntentionMandatory", "childrenMandatory",
        "scoringWeights",
        "verifiedMembersOnly", "readReceiptsEnabled",
        "quietHoursEnabled", "discreetMode", "sanctuaryBreak", "nonNegotiableBoundaries",
        "presenceStatusEnabled", "dailyDigestEnabled", "digestTimeLabel",
        "dialogueNotificationsEnabled", "quietHoursStart", "quietHoursEnd",
        "appLanguage", "currencyCode", "dateCalendarFormat", "masterKeyUpdatedLabel",
        "latitude", "longitude", "cityName", "neighborhoodName",
        "mapDiscoveryEnabled", "mapThemeMode", "locationUpdatedAt", "locationExpiresAt",
        "datingPreferences", "favoriteVenues", "reportedUids",
        "covenantAccepted", "onboardingComplete", "passedUids", "blockedUids",
        "createdAt", "updatedAt"
    )

    private val userAccountRequiredKeys = setOf(
        "userId", "phoneVerified", "minAge", "maxAge", "maxDistanceKm",
        "locationPrecision", "reachMode", "discreetMode", "latitude", "longitude",
        "cityName", "onboardingComplete", "createdAt", "updatedAt"
    )

    private val discoveryProfileAllowedKeys = setOf(
        "userId", "displayName", "age", "dateOfBirthIso", "gender", "interestedIn",
        "maritalStatus", "bio", "faith", "faithBranch", "schoolOfThought", "practiceLevel",
        "dietaryLiving", "reflectionHabit", "customFaithWriteIn", "heightCm", "fitnessRhythm",
        "heritage", "primaryNationality", "dualNationality", "hometown",
        "occupation", "companyOrStudio", "education", "almaMater",
        "cityName", "neighborhoodName", "latitude", "longitude",
        "geohash", "locationPrecision", "mapDiscoveryEnabled", "locationExpiresAt",
        "lifestyleTags", "promptQuestion", "promptAnswer",
        "secondaryPromptQuestion", "secondaryPromptAnswer",
        "voiceIntroLabel", "voiceIntroSeconds", "photoUrl", "galleryPhotos",
        "phoneVerified", "photoVerified", "idVerified", "discoverable",
        "compatibilityHighlights",
        "datingIntentions", "childrenStatus", "familyPlans",
        "drugs", "smoking", "marijuana", "drinking", "politics", "datingPreferences",
        "hijabStatus", "hasChildren", "childrenCount", "willingToMarryWithChildren",
        "nationalities", "originGeo", "residenceGeo", "nativeLanguage", "spokenLanguages",
        "religionId", "branchId", "schoolId", "secondarySchoolIds",
        "beliefs", "religiousPractices", "religiousImportance", "marriageIntention",
        "familyExpectations", "languagePreferences", "isSynthetic",
        "cachedProfileEmbedding", "embeddingTextHash", "embeddingModelId",
        "createdAt", "updatedAt"
    )

    private val discoveryProfileRequiredKeys = setOf(
        "userId", "displayName", "age", "gender", "faith", "cityName",
        "latitude", "longitude", "phoneVerified", "photoVerified",
        "discoverable", "createdAt", "updatedAt"
    )

    @Test
    fun userAccountCreateAndUpdateMapsMatchFirestoreRulesAndPreserveAllFields() {
        val account = UserAccount(
            id = "doc_should_never_leak",
            userId = "uid_oryn_test_1",
            email = "maya@oryn.app",
            phoneNumber = "+44 7700 900123",
            phoneVerified = true,
            phoneChannel = "whatsapp",
            idVerified = true,
            verifiedDocType = "passport",
            passkeyEnabled = true,
            countryIso3 = "GBR",
            countryName = "United Kingdom",
            dialCode = "+44",
            minAge = 16L, // clamped to 18
            maxAge = 39L,
            maxDistanceKm = 120L,
            distanceMiles = 75,
            locationPrecision = "commute", // normalized to regional
            reachMode = "worldwide",
            priorityOrder = "global_first",
            spiritualReach = true,
            targetCountries = listOf("GBR", "ARE", "USA"),
            targetSubregions = listOf("London & South East"),
            acceptedTraditions = listOf("Muslim", "Spiritual"),
            acceptedBranches = listOf("Sunni", "Sufi"),
            openToAllTraditions = false,
            verifiedMembersOnly = true,
            readReceiptsEnabled = false,
            quietHoursEnabled = true,
            discreetMode = true,
            sanctuaryBreak = true,
            nonNegotiableBoundaries = true,
            presenceStatusEnabled = true,
            dailyDigestEnabled = false,
            digestTimeLabel = "8:30 AM",
            dialogueNotificationsEnabled = true,
            quietHoursStart = "11:00 PM",
            quietHoursEnd = "7:00 AM",
            appLanguage = "Arabic (العربية)",
            currencyCode = "AED (د.إ)",
            dateCalendarFormat = "DD/MM/YYYY • Hijri",
            masterKeyUpdatedLabel = "Updated today",
            latitude = 51.5074,
            longitude = -0.1278,
            cityName = "London",
            neighborhoodName = "Marylebone",
            covenantAccepted = true,
            onboardingComplete = true,
            mapDiscoveryEnabled = true,
            mapThemeMode = "dark",
            locationUpdatedAt = 1_700_000_000_000L,
            locationExpiresAt = 1_700_600_000_000L,
            passedUids = listOf("syn_1", "syn_2"),
            blockedUids = listOf("syn_9"),
            reportedUids = listOf("syn_10"),
            datingPreferences = com.example.domain.model.DatingPreferences()
                .withHeightUpdated(openToAll = false, minCm = 165, maxCm = 190, dealbreaker = true)
                .withCategoryUpdated(
                    com.example.domain.model.DatingPreferenceCategory.MARITAL_STATUS,
                    listOf("Single", "Divorced"),
                    dealbreaker = true
                )
                .withCategoryUpdated(
                    com.example.domain.model.DatingPreferenceCategory.ETHNICITY,
                    listOf("Arab & North African", "Mixed"),
                    dealbreaker = false
                )
        )

        val createMap = account.toCreateMap()
        assertFalse("@DocumentId 'id' must never be serialized", createMap.containsKey("id"))
        assertTrue(createMap.keys.containsAll(userAccountRequiredKeys))
        assertTrue(
            "Unexpected keys in UserAccount.toCreateMap(): ${createMap.keys - userAccountAllowedKeys}",
            userAccountAllowedKeys.containsAll(createMap.keys)
        )
        assertEquals(userAccountAllowedKeys, createMap.keys)

        assertEquals(18L, createMap["minAge"])
        assertEquals("regional", createMap["locationPrecision"])
        assertEquals("worldwide", createMap["reachMode"])
        assertEquals("global_first", createMap["priorityOrder"])
        assertEquals(true, createMap["sanctuaryBreak"])
        assertEquals(true, createMap["idVerified"])
        assertEquals("passport", createMap["verifiedDocType"])
        assertEquals(true, createMap["passkeyEnabled"])
        assertEquals(true, createMap["covenantAccepted"])
        assertEquals("Arabic (العربية)", createMap["appLanguage"])
        assertEquals(listOf("syn_1", "syn_2"), createMap["passedUids"])
        assertEquals(listOf("syn_9"), createMap["blockedUids"])
        @Suppress("UNCHECKED_CAST")
        val prefsMap = createMap["datingPreferences"] as Map<String, Any>
        assertEquals(false, prefsMap["heightOpenToAll"])
        assertEquals(165, prefsMap["heightMinCm"])
        assertEquals(190, prefsMap["heightMaxCm"])
        assertEquals(true, prefsMap["heightDealbreaker"])
        assertEquals(16, prefsMap.size)
        assertTrue(prefsMap.containsKey("ethnicity"))
        assertFalse(prefsMap.containsKey("datingIntentions"))
        assertTrue(createMap["createdAt"] is FieldValue)
        assertTrue(createMap["updatedAt"] is FieldValue)

        val updateMap = account.toUpdateMap()
        assertFalse("@DocumentId 'id' must never be serialized in update", updateMap.containsKey("id"))
        assertFalse("Immutable 'userId' must be stripped on update", updateMap.containsKey("userId"))
        assertFalse("Immutable 'createdAt' must be stripped on update", updateMap.containsKey("createdAt"))
        assertTrue(updateMap.containsKey("updatedAt"))
        assertTrue(userAccountAllowedKeys.containsAll(updateMap.keys))
    }

    @Test
    fun discoveryProfileCreateAndUpdateMapsMatchFirestoreRulesAndPreserveAllFields() {
        val profile = DiscoveryProfile(
            id = "doc_should_never_leak",
            userId = "uid_oryn_test_1",
            displayName = "Maya",
            age = 29L,
            dateOfBirthIso = "1997-04-12",
            gender = "Woman",
            interestedIn = listOf("Man"),
            maritalStatus = "Single",
            bio = "Architectural designer exploring intentional community.",
            faith = "Other",
            faithBranch = "Non-denominational",
            schoolOfThought = "Contemplative",
            practiceLevel = "Practicing Regularly",
            dietaryLiving = "Halal / Conscious Dining",
            reflectionHabit = "Dawn gratitude",
            customFaithWriteIn = "Unitarian Sufi",
            heightCm = 169,
            fitnessRhythm = "Pilates & Long Walks",
            heritage = "British Levantine",
            primaryNationality = "GBR",
            dualNationality = "LBN",
            hometown = "Beirut & London",
            occupation = "Architect",
            companyOrStudio = "Studio Noor",
            education = "Master's Degree",
            almaMater = "AA School of Architecture",
            cityName = "London",
            neighborhoodName = "Marylebone",
            latitude = 51.5203,
            longitude = -0.1554,
            lifestyleTags = listOf("Tea Rituals", "Architecture", "Bookshops"),
            promptQuestion = "Together, we could...",
            promptAnswer = "Host Sunday dinners and wander independent bookshops.",
            secondaryPromptQuestion = "A typical weekend morning looks like...",
            secondaryPromptAnswer = "Cardamom coffee and a Regent's Park walk.",
            voiceIntroLabel = "Morning sketchbooks & jazz",
            voiceIntroSeconds = 28,
            photoUrl = "drawable://img_maya_portrait",
            galleryPhotos = listOf(
                PhotoStorySlot(0, "drawable://img_maya_portrait", "Studio daylight"),
                PhotoStorySlot(1, "", "Empty URL skipped"),
                PhotoStorySlot(2, "drawable://img_soraya_portrait", "Gallery two")
            ),
            phoneVerified = true,
            photoVerified = false,
            idVerified = true,
            discoverable = true,
            compatibilityHighlights = listOf("Values aligned", "Warm communication"),
            datingIntentions = "Life partner",
            childrenStatus = "Don't have children",
            familyPlans = "Want children",
            drugs = "No",
            smoking = "No",
            marijuana = "No",
            drinking = "Sometimes",
            politics = "Moderate",
            religionId = "rel_islam",
            branchId = "branch_islam_sufi",
            schoolId = "school_islam_universal_reflection",
            beliefs = listOf("belief_monotheism"),
            religiousPractices = listOf("practice_contemplative_reflection"),
            marriageIntention = "Life partner",
            languagePreferences = listOf("English", "Arabic")
        )

        val createMap = profile.toCreateMap()
        assertFalse("@DocumentId 'id' must never be serialized", createMap.containsKey("id"))
        assertTrue(createMap.keys.containsAll(discoveryProfileRequiredKeys))
        assertTrue(
            "Unexpected keys in DiscoveryProfile.toCreateMap(): ${createMap.keys - discoveryProfileAllowedKeys}",
            discoveryProfileAllowedKeys.containsAll(createMap.keys)
        )
        assertEquals(discoveryProfileAllowedKeys, createMap.keys)

        assertEquals("Unitarian Sufi", createMap["customFaithWriteIn"])
        assertEquals("Halal / Conscious Dining", createMap["dietaryLiving"])
        assertEquals("Dawn gratitude", createMap["reflectionHabit"])
        assertEquals(169, createMap["heightCm"])
        assertEquals("AA School of Architecture", createMap["almaMater"])
        assertEquals("Studio Noor", createMap["companyOrStudio"])
        assertEquals(28, createMap["voiceIntroSeconds"])
        // idVerified=true automatically promotes photoVerified=true in toCreateMap()
        assertEquals(true, createMap["photoVerified"])
        assertEquals(true, createMap["idVerified"])

        @Suppress("UNCHECKED_CAST")
        val gallery = createMap["galleryPhotos"] as List<Map<String, Any>>
        assertEquals(2, gallery.size)
        assertEquals("drawable://img_maya_portrait", gallery[0]["url"])
        assertEquals("Studio daylight", gallery[0]["caption"])

        val updateMap = profile.toUpdateMap()
        assertFalse("@DocumentId 'id' must never be serialized in update", updateMap.containsKey("id"))
        assertFalse("Immutable 'userId' must be stripped on update", updateMap.containsKey("userId"))
        assertFalse("Immutable 'createdAt' must be stripped on update", updateMap.containsKey("createdAt"))
        assertTrue(updateMap.containsKey("updatedAt"))
        assertTrue(discoveryProfileAllowedKeys.containsAll(updateMap.keys))
    }
}
