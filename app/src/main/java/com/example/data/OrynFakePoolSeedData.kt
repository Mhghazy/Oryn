package com.example.data

import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.PhotoStorySlot
import com.example.domain.model.defaultInterestedInForGender
import com.google.firebase.firestore.FieldValue
import kotlin.math.max
import kotlin.math.min

data class FakePoolRecord(
    val profile: DiscoveryProfile,
    val seedBatchId: String,
    val scenario: String,
    val isSynthetic: Boolean,
    val preferredAgeMin: Int,
    val preferredAgeMax: Int,
    val preferredMaxDistanceKm: Int
) {
    fun toFirestoreMap(createdByUid: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to profile.userId,
            "displayName" to profile.displayName.take(60),
            "age" to profile.age.coerceIn(18L, 99L),
            "gender" to profile.gender,
            "interestedIn" to profile.interestedIn.ifEmpty { defaultInterestedInForGender(profile.gender) }.take(4),
            "maritalStatus" to profile.maritalStatus.take(60),
            "bio" to profile.bio.take(500),
            "faith" to profile.faith.take(60),
            "faithBranch" to profile.faithBranch.take(60),
            "schoolOfThought" to profile.schoolOfThought.take(60),
            "practiceLevel" to profile.practiceLevel.take(60),
            "dietaryLiving" to profile.dietaryLiving.take(80),
            "occupation" to profile.occupation.take(80),
            "education" to profile.education.take(80),
            "cityName" to profile.cityName.take(100),
            "neighborhoodName" to profile.neighborhoodName.take(100),
            "latitude" to profile.latitude.coerceIn(-90.0, 90.0),
            "longitude" to profile.longitude.coerceIn(-180.0, 180.0),
            "lifestyleTags" to profile.lifestyleTags.take(12),
            "promptQuestion" to profile.promptQuestion.take(120),
            "promptAnswer" to profile.promptAnswer.take(400),
            "photoUrl" to profile.photoUrl.take(500),
            "galleryPhotos" to profile.galleryPhotos.take(6).map { slot ->
                mapOf(
                    "slotIndex" to slot.slotIndex,
                    "url" to slot.url.take(500),
                    "caption" to slot.caption.take(160)
                )
            },
            // Safety invariant: synthetic pool users must never claim real identity verification
            "phoneVerified" to false,
            "photoVerified" to false,
            "idVerified" to false,
            "discoverable" to profile.discoverable,
            "isSynthetic" to true,
            "seedBatchId" to seedBatchId.take(64),
            "syntheticScenario" to scenario.take(64),
            "preferredAgeMin" to preferredAgeMin.coerceIn(18, 99),
            "preferredAgeMax" to preferredAgeMax.coerceIn(preferredAgeMin.coerceIn(18, 99), 99),
            "preferredMaxDistanceKm" to preferredMaxDistanceKm.coerceIn(5, 500),
            "createdByUid" to createdByUid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (profile.heritage.isNotBlank()) {
            map["heritage"] = profile.heritage.take(100)
        }
        return map
    }
}

object OrynFakePoolSeedData {

    const val DEFAULT_BATCH_ID = "oryn_dev_batch_01"
    const val DEMO_SHOWCASE_BATCH_ID = "oryn_demo_showcase_01"
    const val TOTAL_APP_POOL_COUNT = 106

    private val maleNames = listOf(
        "Kieran", "Rami", "Soren", "Idris", "Callum", "Zayd", "Mateo", "Nabil", "Tarek", "Alistair",
        "Faris", "Declan", "Yusuf", "Rowan", "Karim", "Hamza", "Lukas", "Samir", "Ewan", "Adnan",
        "Bram", "Kamil", "Malik", "Owen", "Haris", "Julian", "Faisal", "Rafael", "Noah", "Imran",
        "Darius", "Caleb", "Bilal", "Henrik", "Salman", "Jonas", "Toby", "Zaki", "Gideon", "Rashid",
        "Victor", "Hasan", "Arthur", "Waleed", "Theo", "Nadir", "Felix", "Mazin", "Sami", "Ansel"
    )

    private val femaleNames = listOf(
        "Nadia", "Linnea", "Layla", "Clara", "Amina", "Freya", "Hana", "Miriam", "Zara", "Maren",
        "Samira", "Tessa", "Leila", "Astrid", "Rania", "Sienna", "Yara", "Beatrice", "Dina", "Fiona",
        "Salma", "Camille", "Farah", "Naomi", "Khadija", "Iris", "Ayla", "Helena", "Yasmin", "Eleanor",
        "Noor", "Ananya", "Safa", "Juliet", "Mariam", "Daphne", "Laila", "Phoebe", "Noura", "Mei",
        "Hiba", "Margot", "Sana", "Sylvie", "Aaliyah", "Mina", "Zainab", "Sabine", "Imani", "Chloe"
    )

    private val coreTags = listOf(
        "Quiet Mornings", "Architecture", "Ceramics", "Tea Rituals", "Bookshops",
        "Nature Walks", "Community Service", "Chess", "Culinary Arts", "Travel"
    )

    private val divergentTags = listOf(
        "Ultramarathon", "Deep Sea Freediving", "Competitive Motorsport",
        "Astrophotography", "Glacier Trekking", "Modular Synthesizers"
    )

    private val defaultRecords: List<FakePoolRecord> by lazy {
        generateCohort(batchId = DEFAULT_BATCH_ID, maleCount = 50, femaleCount = 50)
    }

    private val showcaseRecords: List<FakePoolRecord> by lazy {
        OrynDemoSeedData.allDemoCandidates().map { candidate ->
            FakePoolRecord(
                profile = candidate.copy(
                    phoneVerified = false,
                    photoVerified = false,
                    idVerified = false,
                    discoverable = true
                ),
                seedBatchId = DEMO_SHOWCASE_BATCH_ID,
                scenario = "showcase_member",
                isSynthetic = true,
                preferredAgeMin = 24,
                preferredAgeMax = 38,
                preferredMaxDistanceKm = 80
            )
        }
    }

    private val scenarioByUserId: Map<String, String> by lazy {
        defaultRecords.associate { it.profile.userId to it.scenario }
    }

    fun isFakePoolUser(userId: String): Boolean =
        userId.startsWith("syn_") || scenarioByUserId.containsKey(userId)

    fun isSeedableAppPoolUser(userId: String): Boolean =
        isFakePoolUser(userId) || userId.startsWith("demo_")

    fun scenarioFor(userId: String): String? = scenarioByUserId[userId]

    fun default100Records(): List<FakePoolRecord> = defaultRecords

    fun demoShowcaseRecords(): List<FakePoolRecord> = showcaseRecords

    fun allSeedableAppPoolRecords(): List<FakePoolRecord> = showcaseRecords + defaultRecords

    fun generateCohort(
        batchId: String = DEFAULT_BATCH_ID,
        maleCount: Int = 50,
        femaleCount: Int = 50
    ): List<FakePoolRecord> {
        val list = mutableListOf<FakePoolRecord>()
        for (i in 0 until maleCount) {
            list += buildRecord("Man", i, maleCount, batchId)
        }
        for (i in 0 until femaleCount) {
            list += buildRecord("Woman", i, femaleCount, batchId)
        }
        return list
    }

    private fun scenarioForIndex(gender: String, idx: Int, total: Int): String = when {
        idx in 0..1 -> "high_compatibility"
        idx in 2..3 -> "moderate_compatibility"
        idx in 4..5 -> "low_compatibility"
        idx in 6..7 -> "incompatible_age"
        idx in 8..9 -> "incompatible_relationship_goals"
        idx in 10..11 -> "divergent_interests"
        idx in 12..13 -> "divergent_lifestyle"
        idx == 14 && gender == "Woman" -> "no_eligible_candidates"
        idx == 14 -> "divergent_lifestyle"
        idx == 15 && total > 15 -> "asymmetric_mutual_preferences"
        else -> "general_pool"
    }

    private fun buildRecord(
        gender: String,
        idx: Int,
        total: Int,
        batchId: String
    ): FakePoolRecord {
        val scenario = scenarioForIndex(gender, idx, total)
        val sexSlug = if (gender == "Man") "man" else "woman"
        val userId = "syn_${batchId}_${sexSlug}_${(idx + 1).toString().padStart(3, '0')}"
        val name = if (gender == "Man") maleNames[idx % maleNames.size] else femaleNames[idx % femaleNames.size]

        var age = (18 + ((idx * 13 + (if (gender == "Man") 3 else 7)) % 60)).toLong().coerceIn(18L, 77L)
        var maritalStatus = when {
            idx % 7 == 0 -> "Previously Partnered"
            idx % 13 == 0 -> "Widowed"
            else -> "Single"
        }

        val traditions = OrynFaithCatalog.tier1Traditions.filter { it != "Other" }
        var faith = traditions[(idx + (if (gender == "Man") 0 else 2)) % traditions.size]
        val branches = OrynFaithCatalog.branchesFor(faith).filter { it != "Other" }
        var branch = branches[idx % branches.size]
        val schools = OrynFaithCatalog.schoolsFor(branch).filter { it != "Other" }
        var school = schools[idx % schools.size]
        var practice = OrynFaithCatalog.practiceCadences[idx % OrynFaithCatalog.practiceCadences.size]
        var dietary = OrynFaithCatalog.dietaryOptions[idx % OrynFaithCatalog.dietaryOptions.size]
        var city = "London"
        var hood = "Marylebone"
        var lat = 51.5203 + (idx % 5) * 0.004
        var lon = -0.1554 + (idx % 5) * 0.004
        var tags = listOf(coreTags[idx % coreTags.size], coreTags[(idx + 3) % coreTags.size], coreTags[(idx + 6) % coreTags.size])
        var prefMin = max(18, age.toInt() - 5)
        var prefMax = min(77, age.toInt() + 7)
        var prefDist = 50

        when (scenario) {
            "high_compatibility" -> {
                age = if (gender == "Man") 30L else 28L
                maritalStatus = "Single"
                faith = "Muslim"
                branch = "Sunni"
                school = "Hanafi"
                practice = "Practicing Regularly"
                dietary = "Halal / Conscious Dining"
                city = "London"
                hood = "Marylebone"
                lat = 51.5214
                lon = -0.1512
                tags = listOf("Architecture", "Quiet Mornings", "Tea Rituals", "Bookshops")
                prefMin = 25
                prefMax = 38
                prefDist = 50
            }
            "moderate_compatibility" -> {
                age = 33L
                maritalStatus = "Single"
                faith = "Spiritual"
                branch = "Interfaith Roots"
                school = "Universal Reflection"
                hood = "Greenwich"
                lat = 51.4826
                lon = -0.0077
                tags = listOf("Architecture", "Travel", "Culinary Arts")
            }
            "low_compatibility" -> {
                age = 36L
                faith = "Atheist"
                branch = "Scientific Naturalism"
                school = "Philosophical Inquiry"
                practice = "Philosophical & Values-Focused"
                city = "Dubai"
                hood = "DIFC"
                lat = 25.2116
                lon = 55.2816
                tags = divergentTags.take(3)
            }
            "incompatible_age" -> {
                age = if (idx % 2 == 0) 19L else 66L
            }
            "incompatible_relationship_goals" -> {
                age = 41L
                maritalStatus = if (idx % 2 == 0) "Widowed" else "Previously Partnered"
            }
            "divergent_interests" -> {
                tags = listOf(
                    divergentTags[idx % divergentTags.size],
                    divergentTags[(idx + 1) % divergentTags.size],
                    divergentTags[(idx + 2) % divergentTags.size]
                )
            }
            "divergent_lifestyle" -> {
                dietary = "No Specific Restriction"
                practice = "Quiet & Personal"
            }
            "no_eligible_candidates" -> {
                age = 74L
                city = "Reykjavik"
                hood = "101 Harbour"
                lat = 64.1466
                lon = -21.9426
                prefMin = 72
                prefMax = 77
                prefDist = 10
            }
            "asymmetric_mutual_preferences" -> {
                lat = 51.5208
                lon = -0.1548
                if (gender == "Woman") {
                    age = 42L
                    prefMin = 28
                    prefMax = 45
                    prefDist = 50
                } else {
                    age = 31L
                    prefMin = 24
                    prefMax = 33
                    prefDist = 50
                }
            }
        }

        val occupations = listOf(
            "Architect", "Product Designer", "Pediatric Physician", "Environmental Economist",
            "Civil Engineer", "Literature Educator", "Urban Researcher", "Clinical Pharmacist"
        )
        val primaryPhoto = if (gender == "Man") {
            if (idx % 2 == 0) "drawable://img_omar_portrait" else "drawable://img_daniel_portrait"
        } else {
            if (idx % 2 == 0) "drawable://img_maya_portrait" else "drawable://img_soraya_portrait"
        }
        val secondaryPhoto = if (gender == "Man") {
            if (idx % 2 == 0) "drawable://img_daniel_portrait" else "drawable://img_omar_portrait"
        } else {
            if (idx % 2 == 0) "drawable://img_soraya_portrait" else "drawable://img_maya_portrait"
        }

        val profile = DiscoveryProfile(
            userId = userId,
            displayName = name,
            age = age,
            gender = gender,
            interestedIn = defaultInterestedInForGender(gender),
            maritalStatus = maritalStatus,
            bio = "Synthetic dev member in $hood, $city exploring mindful companionship and shared curiosity.",
            faith = faith,
            faithBranch = branch,
            schoolOfThought = school,
            practiceLevel = practice,
            dietaryLiving = dietary,
            occupation = occupations[idx % occupations.size],
            education = "Graduate Degree",
            cityName = city,
            neighborhoodName = hood,
            latitude = lat,
            longitude = lon,
            lifestyleTags = tags,
            promptQuestion = "Together, we could...",
            promptAnswer = "Share quiet morning walks and thoughtful bookshop conversations.",
            photoUrl = primaryPhoto,
            galleryPhotos = listOf(
                PhotoStorySlot(1, primaryPhoto, "Weekend walk near $hood, $city"),
                PhotoStorySlot(2, secondaryPhoto, "Quiet afternoon reflection in $city")
            ),
            phoneVerified = false,
            photoVerified = false,
            idVerified = false,
            discoverable = true
        )

        return FakePoolRecord(
            profile = profile,
            seedBatchId = batchId,
            scenario = scenario,
            isSynthetic = true,
            preferredAgeMin = prefMin,
            preferredAgeMax = prefMax,
            preferredMaxDistanceKm = prefDist
        )
    }
}
