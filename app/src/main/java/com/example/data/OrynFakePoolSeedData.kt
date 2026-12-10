package com.example.data

import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.model.DatingPreferenceCategory
import com.example.domain.model.DatingPreferences
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.PhotoStorySlot
import com.example.domain.model.PreferenceCategoryFilter
import com.example.domain.model.defaultInterestedInForGender
import com.google.firebase.firestore.FieldValue
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class FakePoolRecord(
    val profile: DiscoveryProfile,
    val seedBatchId: String,
    val scenario: String,
    val isSynthetic: Boolean,
    val preferredAgeMin: Int,
    val preferredAgeMax: Int,
    val preferredMaxDistanceKm: Int,
    val datingPreferences: DatingPreferences = profile.datingPreferences
) {
    fun toFirestoreMap(createdByUid: String): Map<String, Any> {
        val obfuscated = com.example.domain.location.LocationPrivacyEngine.obfuscateCoordinates(
            rawLatitude = profile.latitude,
            rawLongitude = profile.longitude,
            saltUserId = profile.userId,
            locationPrecision = profile.locationPrecision
        )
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
            "latitude" to obfuscated.latitude,
            "longitude" to obfuscated.longitude,
            "geohash" to obfuscated.geohash,
            "locationPrecision" to obfuscated.precision,
            "mapDiscoveryEnabled" to profile.mapDiscoveryEnabled,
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
            "datingIntentions" to profile.datingIntentions.take(60),
            "childrenStatus" to profile.childrenStatus.take(60),
            "familyPlans" to profile.familyPlans.take(60),
            "drugs" to profile.drugs.take(40),
            "smoking" to profile.smoking.take(40),
            "marijuana" to profile.marijuana.take(40),
            "drinking" to profile.drinking.take(40),
            "politics" to profile.politics.take(40),
            "datingPreferences" to datingPreferences.toFirestoreMap(),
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
                preferredMaxDistanceKm = 80,
                datingPreferences = candidate.datingPreferences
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
        val educations = listOf(
            "Master's Degree", "Bachelor's Degree", "MSc Architecture", "PhD Research Fellow",
            "BSc Computer Science", "MBA Finance", "High school diploma", "BA Literature"
        )
        val rng = Random((batchId + ":" + userId).hashCode())
        val heightCm = if (gender == "Man") {
            rng.nextInt(168, 195)
        } else {
            rng.nextInt(154, 180)
        }
        val education = when (scenario) {
            "high_compatibility" -> "Master's Degree"
            else -> educations[rng.nextInt(educations.size)]
        }

        val intentionsOptions = DatingPreferenceCategory.DATING_INTENTIONS.options
        val datingIntentions = when (scenario) {
            "high_compatibility" -> if (idx % 2 == 0) "Life partner" else "Long-term relationship"
            "incompatible_relationship_goals" -> if (idx % 2 == 0) "Short-term fun" else "Figuring out my dating goals"
            else -> intentionsOptions[rng.nextInt(intentionsOptions.size)]
        }
        val childrenStatus = if (age >= 36 && rng.nextInt(100) < 32) {
            "Have children"
        } else {
            "Don't have children"
        }
        val familyPlansOptions = DatingPreferenceCategory.FAMILY_PLANS.options
        val familyPlans = when (scenario) {
            "high_compatibility" -> if (idx % 2 == 0) "Want children" else "Open to children"
            else -> familyPlansOptions[rng.nextInt(familyPlansOptions.size)]
        }
        val drugs = pickWeighted(rng, listOf("No", "Sometimes", "Yes"), intArrayOf(82, 15, 3))
        val smoking = pickWeighted(rng, listOf("No", "Sometimes", "Yes"), intArrayOf(75, 18, 7))
        val marijuana = pickWeighted(rng, listOf("No", "Sometimes", "Yes"), intArrayOf(68, 24, 8))
        val drinking = when (scenario) {
            "high_compatibility" -> if (rng.nextInt(100) < 80) "No" else "Sometimes"
            else -> pickWeighted(rng, listOf("No", "Sometimes", "Yes"), intArrayOf(42, 46, 12))
        }
        val politicsOptions = DatingPreferenceCategory.POLITICS.options
        val politics = politicsOptions[rng.nextInt(politicsOptions.size)]

        val generatedDatingPrefs = generateRandomDatingPreferences(
            rng = rng,
            gender = gender,
            scenario = scenario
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
            heightCm = heightCm,
            occupation = occupations[idx % occupations.size],
            education = education,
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
            discoverable = true,
            datingIntentions = datingIntentions,
            childrenStatus = childrenStatus,
            familyPlans = familyPlans,
            drugs = drugs,
            smoking = smoking,
            marijuana = marijuana,
            drinking = drinking,
            politics = politics,
            datingPreferences = generatedDatingPrefs
        )

        return FakePoolRecord(
            profile = profile,
            seedBatchId = batchId,
            scenario = scenario,
            isSynthetic = true,
            preferredAgeMin = prefMin,
            preferredAgeMax = prefMax,
            preferredMaxDistanceKm = prefDist,
            datingPreferences = generatedDatingPrefs
        )
    }

    private fun pickWeighted(rng: Random, options: List<String>, weights: IntArray): String {
        val total = weights.sum().coerceAtLeast(1)
        var roll = rng.nextInt(total)
        for (i in options.indices) {
            roll -= weights[i]
            if (roll < 0) return options[i]
        }
        return options.first()
    }

    fun generateRandomDatingPreferences(
        rng: Random,
        gender: String,
        scenario: String = "general_pool"
    ): DatingPreferences {
        val heightOpen = rng.nextInt(100) < 35
        val (hMin, hMax) = if (heightOpen) {
            DatingPreferences.DEFAULT_MIN_HEIGHT_CM to DatingPreferences.DEFAULT_MAX_HEIGHT_CM
        } else if (gender == "Woman") {
            val min = rng.nextInt(168, 180)
            val max = (min + rng.nextInt(14, 28)).coerceAtMost(DatingPreferences.DEFAULT_MAX_HEIGHT_CM)
            min to max
        } else {
            val min = rng.nextInt(152, 165)
            val max = (min + rng.nextInt(14, 24)).coerceAtMost(DatingPreferences.DEFAULT_MAX_HEIGHT_CM)
            min to max
        }

        fun randomFilter(
            category: DatingPreferenceCategory,
            openChancePercent: Int = 30,
            maxSelect: Int = 2,
            dealbreakerChancePercent: Int = 35
        ): PreferenceCategoryFilter {
            if (rng.nextInt(100) < openChancePercent) {
                return PreferenceCategoryFilter(selectedValues = emptyList(), dealbreaker = false)
            }
            val pool = category.options
            val count = rng.nextInt(1, maxSelect.coerceAtMost(pool.size) + 1)
            val picked = pool.shuffled(rng).take(count)
            return PreferenceCategoryFilter(
                selectedValues = picked,
                dealbreaker = picked.isNotEmpty() && rng.nextInt(100) < dealbreakerChancePercent
            )
        }

        val intentionsFilter = when (scenario) {
            "high_compatibility" -> PreferenceCategoryFilter(
                selectedValues = listOf("Life partner", "Long-term relationship"),
                dealbreaker = true
            )
            "incompatible_relationship_goals" -> PreferenceCategoryFilter(
                selectedValues = listOf("Short-term fun", "Figuring out my dating goals"),
                dealbreaker = false
            )
            else -> randomFilter(DatingPreferenceCategory.DATING_INTENTIONS, openChancePercent = 20, maxSelect = 2, dealbreakerChancePercent = 45)
        }

        val familyFilter = when (scenario) {
            "high_compatibility" -> PreferenceCategoryFilter(
                selectedValues = listOf("Want children", "Open to children"),
                dealbreaker = false
            )
            else -> randomFilter(DatingPreferenceCategory.FAMILY_PLANS, openChancePercent = 25, maxSelect = 2, dealbreakerChancePercent = 35)
        }

        return DatingPreferences(
            heightOpenToAll = heightOpen,
            heightMinCm = hMin,
            heightMaxCm = hMax,
            heightDealbreaker = !heightOpen && rng.nextInt(100) < 30,
            datingIntentions = intentionsFilter,
            children = randomFilter(DatingPreferenceCategory.CHILDREN, openChancePercent = 35, maxSelect = 1, dealbreakerChancePercent = 30),
            familyPlans = familyFilter,
            drugs = if (rng.nextInt(100) < 65) {
                PreferenceCategoryFilter(selectedValues = listOf("No"), dealbreaker = rng.nextInt(100) < 55)
            } else {
                randomFilter(DatingPreferenceCategory.DRUGS, openChancePercent = 40, maxSelect = 2, dealbreakerChancePercent = 25)
            },
            smoking = if (rng.nextInt(100) < 60) {
                PreferenceCategoryFilter(selectedValues = listOf("No"), dealbreaker = rng.nextInt(100) < 45)
            } else {
                randomFilter(DatingPreferenceCategory.SMOKING, openChancePercent = 35, maxSelect = 2, dealbreakerChancePercent = 25)
            },
            marijuana = randomFilter(DatingPreferenceCategory.MARIJUANA, openChancePercent = 45, maxSelect = 2, dealbreakerChancePercent = 25),
            drinking = randomFilter(DatingPreferenceCategory.DRINKING, openChancePercent = 35, maxSelect = 2, dealbreakerChancePercent = 30),
            politics = randomFilter(DatingPreferenceCategory.POLITICS, openChancePercent = 45, maxSelect = 2, dealbreakerChancePercent = 20),
            education = randomFilter(DatingPreferenceCategory.EDUCATION, openChancePercent = 40, maxSelect = 2, dealbreakerChancePercent = 25)
        )
    }
}
