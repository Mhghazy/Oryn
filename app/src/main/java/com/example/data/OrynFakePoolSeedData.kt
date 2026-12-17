package com.example.data

import com.example.domain.catalog.GeoAddressTier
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
            "heightCm" to profile.heightCm.coerceIn(135, 220),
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
            "hijabStatus" to profile.hijabStatus.take(32),
            "hasChildren" to (profile.hasChildren ?: false),
            "childrenCount" to profile.childrenCount.coerceIn(0, 20),
            "willingToMarryWithChildren" to profile.willingToMarryWithChildren.take(24),
            "nationalities" to profile.resolvedNationalities().take(8),
            "originGeo" to profile.resolvedOriginGeo().toFirestoreMap(),
            "residenceGeo" to profile.resolvedResidenceGeo().toFirestoreMap(),
            "nativeLanguage" to profile.nativeLanguage.take(40),
            "spokenLanguages" to profile.resolvedSpokenLanguages().take(10),
            "languagePreferences" to profile.resolvedSpokenLanguages().take(10),
            "marriageIntention" to profile.marriageIntention.ifBlank { profile.datingIntentions }.take(60),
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

    fun toFirestoreUpdateMap(): Map<String, Any> {
        val map = toFirestoreMap(createdByUid = "").toMutableMap()
        map.remove("userId")
        map.remove("createdByUid")
        map.remove("createdAt")
        map.remove("isSynthetic")
        return map
    }
}

object OrynFakePoolSeedData {

    const val DEFAULT_BATCH_ID = "oryn_dev_batch_01"
    const val DEMO_SHOWCASE_BATCH_ID = "oryn_demo_showcase_01"
    const val RANDOM_POOL_BATCH_ID = "oryn_random_1000"
    const val RANDOM_POOL_SIZE = 1000
    const val TOTAL_APP_POOL_COUNT = RANDOM_POOL_SIZE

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
                    isSynthetic = true,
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

    val randomPoolIds: Set<String> by lazy {
        (0 until RANDOM_POOL_SIZE).map { randomPoolUserId(it) }.toSet()
    }

    fun randomPoolUserId(indexZeroBased: Int): String =
        "syn_pool1000_${(indexZeroBased + 1).toString().padStart(4, '0')}"

    fun isFakePoolUser(userId: String): Boolean =
        userId.startsWith("syn_")

    fun isSeedableAppPoolUser(userId: String): Boolean =
        isFakePoolUser(userId) || userId.startsWith("demo_")

    fun scenarioFor(userId: String): String? =
        when {
            userId.startsWith("syn_pool1000_") -> "random_pool"
            userId.startsWith("syn_") -> scenarioByUserId[userId]
            else -> null
        }

    fun default100Records(): List<FakePoolRecord> = defaultRecords

    fun demoShowcaseRecords(): List<FakePoolRecord> = showcaseRecords

    fun allSeedableAppPoolRecords(seed: Long = Random.nextLong()): List<FakePoolRecord> =
        generateRandom1000Pool(count = RANDOM_POOL_SIZE, seed = seed)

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
            idx % 7 == 0 -> "Divorced"
            idx % 13 == 0 -> "Widowed"
            else -> "Single"
        }

        val focusedTraditions = listOf("Islam", "Christianity")
        var faith = focusedTraditions[(idx + (if (gender == "Man") 0 else 1)) % focusedTraditions.size]
        val branches = OrynFaithCatalog.branchesFor(faith).filter { it != "Other" && !it.startsWith("Other ") }
        var branch = branches[idx % branches.size]
        val schools = OrynFaithCatalog.schoolsFor(branch).filter { it != "Other" && it != "No particular school" }
            .ifEmpty { listOf("Traditional Practice") }
        var school = schools[idx % schools.size]
        var practice = OrynFaithCatalog.practiceCadences[idx % (OrynFaithCatalog.practiceCadences.size - 1)]
        var dietary = OrynFaithCatalog.dietaryOptions[idx % OrynFaithCatalog.dietaryOptions.size]
        var city = "London"
        var hood = "Marylebone"
        var lat = 51.5203 + (idx % 5) * 0.004
        var lon = -0.1554 + (idx % 5) * 0.004
        var tags = listOf(coreTags[idx % coreTags.size], coreTags[(idx + 3) % coreTags.size], coreTags[(idx + 6) % coreTags.size])
        var prefMin = max(18, age.toInt() - 5)
        var prefMax = min(77, age.toInt() + 7)
        var prefDist = 50
        var originGeo = when (idx % 5) {
            0 -> GeoAddressTier("North Africa", "EGY", "Egypt", "Cairo Governorate", "Cairo", "Nasr City")
            1 -> GeoAddressTier("Middle East", "SYR", "Syria", "Damascus Governorate", "Damascus", "Mazzeh")
            2 -> GeoAddressTier("North Africa", "MAR", "Morocco", "Casablanca-Settat", "Casablanca", "Maarif")
            3 -> GeoAddressTier("Middle East", "SAU", "Saudi Arabia", "Riyadh Province", "Riyadh", "Al Olaya")
            else -> GeoAddressTier("Europe", "GBR", "United Kingdom", "London & South East", "London", "Marylebone")
        }
        var residenceGeo = GeoAddressTier("Europe", "GBR", "United Kingdom", "London & South East", "London", "Marylebone")
        var natList = listOf(originGeo.countryIso3, "GBR").distinct()

        when (scenario) {
            "high_compatibility" -> {
                age = if (gender == "Man") 30L else 28L
                maritalStatus = "Single"
                faith = "Islam"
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
                originGeo = GeoAddressTier("North Africa", "EGY", "Egypt", "Cairo Governorate", "Cairo", "Maadi")
                residenceGeo = GeoAddressTier("Europe", "GBR", "United Kingdom", "London & South East", "London", "Marylebone")
                natList = listOf("EGY", "GBR")
            }
            "moderate_compatibility" -> {
                age = 33L
                maritalStatus = "Single"
                faith = "Christianity"
                branch = "Eastern Orthodox"
                school = "Greek Orthodox"
                hood = "Greenwich"
                lat = 51.4826
                lon = -0.0077
                tags = listOf("Architecture", "Travel", "Culinary Arts")
                residenceGeo = GeoAddressTier("Europe", "GBR", "United Kingdom", "London & South East", "London", "Greenwich")
            }
            "low_compatibility" -> {
                age = 36L
                maritalStatus = "Divorced"
                faith = "Other"
                branch = "Other"
                school = "Traditional Practice"
                practice = "Quiet & Personal"
                dietary = "No Specific Restriction"
                city = "Dubai"
                hood = "DIFC"
                lat = 25.2116
                lon = 55.2816
                tags = divergentTags.take(3)
                originGeo = GeoAddressTier("East Asia", "JPN", "Japan", "Tokyo", "Tokyo", "Shibuya")
                residenceGeo = GeoAddressTier("Middle East", "ARE", "United Arab Emirates", "Dubai", "Dubai", "DIFC")
                natList = listOf("JPN")
            }
            "incompatible_age" -> {
                age = if (idx % 2 == 0) 19L else 66L
            }
            "incompatible_relationship_goals" -> {
                age = 41L
                maritalStatus = if (idx % 2 == 0) "Widowed" else "Divorced"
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
                residenceGeo = GeoAddressTier("Europe", "ISL", "Iceland", "Capital Region", "Reykjavik", "101 Harbour")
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

        val marriageOptions = OrynFaithCatalog.marriageIntentionOptions
        val marriageIntention = when (scenario) {
            "high_compatibility" -> marriageOptions[0]
            "incompatible_relationship_goals", "low_compatibility" -> marriageOptions.last()
            else -> marriageOptions[rng.nextInt(marriageOptions.size)]
        }
        val hasChildBool = age >= 36 && rng.nextInt(100) < 28
        val childCount = if (hasChildBool) rng.nextInt(1, 3) else 0
        val childrenStatus = if (hasChildBool) "Yes" else "No"
        val willingWithChildren = if (hasChildBool || rng.nextInt(100) < 60) "Open" else "Yes"

        val hijabStatus = when {
            gender == "Man" -> ""
            faith == "Islam" && idx % 3 == 0 -> OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB
            faith == "Islam" -> OrynFaithCatalog.HIJAB_STATUS_HIJAB
            idx % 5 == 0 -> OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED
            else -> OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB
        }

        val familyPlansOptions = DatingPreferenceCategory.FAMILY_PLANS.options
        val familyPlans = when (scenario) {
            "high_compatibility" -> "Want children"
            "low_compatibility" -> "Don't want children"
            else -> familyPlansOptions[rng.nextInt(familyPlansOptions.size)]
        }
        val drugs = "No"
        val smoking = pickWeighted(rng, listOf("No", "Sometimes", "Yes"), intArrayOf(78, 16, 6))
        val marijuana = "No"
        val drinking = when {
            faith == "Islam" -> "No"
            scenario == "high_compatibility" -> "No"
            else -> pickWeighted(rng, listOf("No", "Sometimes", "Yes"), intArrayOf(55, 38, 7))
        }
        val politics = pickWeighted(rng, listOf("Moderate", "Traditional", "Community-Focused"), intArrayOf(50, 30, 20))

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

        val nativeLang = if (originGeo.countryIso3 in setOf("EGY", "SYR", "MAR", "SAU", "JOR")) "Arabic" else "English"
        val spokenLangs = if (nativeLang == "Arabic") listOf("Arabic", "English") else listOf("English", "Arabic")

        val heritage = when (originGeo.countryIso3) {
            "EGY" -> "Egyptian Arab & North African"
            "SYR" -> "Syrian Levantine Arab"
            "MAR" -> "Moroccan North African"
            "SAU" -> "Saudi Arab"
            "GBR" -> if (idx % 2 == 0) "White British" else "British Mixed"
            else -> "Mixed"
        }

        val profile = DiscoveryProfile(
            userId = userId,
            displayName = name,
            age = age,
            gender = gender,
            interestedIn = defaultInterestedInForGender(gender),
            maritalStatus = maritalStatus,
            bio = "Synthetic dev member in $hood, $city seeking sincere marriage compatibility and shared values.",
            faith = faith,
            faithBranch = branch,
            schoolOfThought = school,
            practiceLevel = practice,
            dietaryLiving = dietary,
            heightCm = heightCm,
            heritage = heritage,
            primaryNationality = natList.first(),
            dualNationality = natList.getOrElse(1) { "" },
            nationalities = natList,
            originGeo = originGeo,
            residenceGeo = residenceGeo,
            nativeLanguage = nativeLang,
            spokenLanguages = spokenLangs,
            languagePreferences = spokenLangs,
            hijabStatus = hijabStatus,
            hasChildren = hasChildBool,
            childrenCount = childCount,
            willingToMarryWithChildren = willingWithChildren,
            occupation = occupations[idx % occupations.size],
            education = education,
            cityName = city,
            neighborhoodName = hood,
            latitude = lat,
            longitude = lon,
            lifestyleTags = tags,
            promptQuestion = "Together, we could...",
            promptAnswer = "Build a marriage anchored in kindness, shared faith, and peaceful home life.",
            photoUrl = primaryPhoto,
            galleryPhotos = listOf(
                PhotoStorySlot(1, primaryPhoto, "Weekend walk near $hood, $city"),
                PhotoStorySlot(2, secondaryPhoto, "Quiet afternoon reflection in $city")
            ),
            phoneVerified = false,
            photoVerified = false,
            idVerified = false,
            isSynthetic = true,
            discoverable = true,
            marriageIntention = marriageIntention,
            datingIntentions = marriageIntention,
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
            if (rng.nextInt(100) < openChancePercent || category.options.isEmpty()) {
                return PreferenceCategoryFilter(selectedValues = emptyList(), dealbreaker = false)
            }
            val pool = category.options.filterNot {
                it.equals(DatingPreferences.OPEN_TO_ALL_OPTION, ignoreCase = true)
            }
            if (pool.isEmpty()) {
                return PreferenceCategoryFilter(selectedValues = emptyList(), dealbreaker = false)
            }
            val count = rng.nextInt(1, maxSelect.coerceAtMost(pool.size) + 1)
            val picked = pool.shuffled(rng).take(count)
            return PreferenceCategoryFilter(
                selectedValues = picked,
                dealbreaker = picked.isNotEmpty() && rng.nextInt(100) < dealbreakerChancePercent
            )
        }

        val familyFilter = when (scenario) {
            "high_compatibility" -> PreferenceCategoryFilter(
                selectedValues = listOf("Want children"),
                dealbreaker = false
            )
            else -> randomFilter(DatingPreferenceCategory.FAMILY_PLANS, openChancePercent = 25, maxSelect = 1, dealbreakerChancePercent = 35)
        }

        val allowDealbreakers = scenario != "asymmetric_mutual_preferences"
        val ethnicityFilter = if (rng.nextInt(100) < 20) {
            PreferenceCategoryFilter(
                selectedValues = listOf(DatingPreferences.OPEN_TO_ALL_OPTION),
                dealbreaker = false
            )
        } else {
            randomFilter(
                DatingPreferenceCategory.ETHNICITY,
                openChancePercent = 45,
                maxSelect = 3,
                dealbreakerChancePercent = if (allowDealbreakers) 20 else 0
            )
        }
        val basePrefs = DatingPreferences(
            heightOpenToAll = heightOpen,
            heightMinCm = hMin,
            heightMaxCm = hMax,
            heightDealbreaker = allowDealbreakers && !heightOpen && rng.nextInt(100) < 30,
            maritalStatus = randomFilter(DatingPreferenceCategory.MARITAL_STATUS, openChancePercent = 40, maxSelect = 2, dealbreakerChancePercent = if (allowDealbreakers) 25 else 0),
            children = randomFilter(DatingPreferenceCategory.CHILDREN, openChancePercent = 35, maxSelect = 1, dealbreakerChancePercent = if (allowDealbreakers) 30 else 0),
            familyPlans = familyFilter.let { if (allowDealbreakers) it else it.copy(dealbreaker = false) },
            smoking = if (rng.nextInt(100) < 60) {
                PreferenceCategoryFilter(selectedValues = listOf("No"), dealbreaker = allowDealbreakers && rng.nextInt(100) < 45)
            } else {
                randomFilter(DatingPreferenceCategory.SMOKING, openChancePercent = 35, maxSelect = 1, dealbreakerChancePercent = if (allowDealbreakers) 25 else 0)
            },
            drinking = randomFilter(DatingPreferenceCategory.DRINKING, openChancePercent = 35, maxSelect = 1, dealbreakerChancePercent = if (allowDealbreakers) 30 else 0),
            education = randomFilter(DatingPreferenceCategory.EDUCATION, openChancePercent = 40, maxSelect = 2, dealbreakerChancePercent = if (allowDealbreakers) 25 else 0),
            ethnicity = ethnicityFilter,
            preferredHijabStatus = if (gender == "Man") {
                randomFilter(DatingPreferenceCategory.HIJAB_PREFERENCE, openChancePercent = 45, maxSelect = 1, dealbreakerChancePercent = if (allowDealbreakers) 25 else 0)
            } else {
                PreferenceCategoryFilter()
            }
        )
        return if (basePrefs.configuredCount() >= 2) {
            basePrefs
        } else {
            basePrefs.copy(
                familyPlans = if (basePrefs.familyPlans.selectedValues.isEmpty()) {
                    PreferenceCategoryFilter(selectedValues = listOf("Want children"), dealbreaker = false)
                } else {
                    basePrefs.familyPlans
                },
                smoking = if (basePrefs.smoking.selectedValues.isEmpty()) {
                    PreferenceCategoryFilter(selectedValues = listOf("No"), dealbreaker = false)
                } else {
                    basePrefs.smoking
                }
            )
        }
    }

    private data class EthnicityGeoTemplate(
        val ethnicity: String,
        val heritage: String,
        val originGeo: GeoAddressTier,
        val nativeLang: String
    )

    private data class CityHubTemplate(
        val city: String,
        val neighborhoods: List<String>,
        val lat: Double,
        val lon: Double,
        val residenceGeo: GeoAddressTier
    )

    private val ethnicityOriginTemplates = listOf(
        EthnicityGeoTemplate("White", "White British", GeoAddressTier("Europe", "GBR", "United Kingdom", "London & South East", "London", "Marylebone"), "English"),
        EthnicityGeoTemplate("White", "White French", GeoAddressTier("Europe", "FRA", "France", "Île-de-France", "Paris", "Le Marais"), "French"),
        EthnicityGeoTemplate("Black", "Black Nigerian", GeoAddressTier("Sub-Saharan Africa", "NGA", "Nigeria", "Lagos State", "Lagos", "Victoria Island"), "English"),
        EthnicityGeoTemplate("Black", "Black Ethiopian", GeoAddressTier("East Africa", "ETH", "Ethiopia", "Addis Ababa", "Addis Ababa", "Bole"), "Amharic"),
        EthnicityGeoTemplate("Arab & North African", "Egyptian Arab & North African", GeoAddressTier("North Africa", "EGY", "Egypt", "Cairo Governorate", "Cairo", "Maadi"), "Arabic"),
        EthnicityGeoTemplate("Arab & North African", "Syrian Levantine Arab", GeoAddressTier("Middle East", "SYR", "Syria", "Damascus Governorate", "Damascus", "Mazzeh"), "Arabic"),
        EthnicityGeoTemplate("Arab & North African", "Moroccan North African", GeoAddressTier("North Africa", "MAR", "Morocco", "Casablanca-Settat", "Casablanca", "Maarif"), "Arabic"),
        EthnicityGeoTemplate("Arab & North African", "Saudi Arab", GeoAddressTier("Middle East", "SAU", "Saudi Arabia", "Riyadh Province", "Riyadh", "Al Olaya"), "Arabic"),
        EthnicityGeoTemplate("Asian", "Asian Malay", GeoAddressTier("Southeast Asia", "MYS", "Malaysia", "Kuala Lumpur", "Kuala Lumpur", "Mont Kiara"), "Malay"),
        EthnicityGeoTemplate("Asian", "Pakistani Asian", GeoAddressTier("South Asia", "PAK", "Pakistan", "Punjab", "Lahore", "Gulberg"), "Urdu"),
        EthnicityGeoTemplate("Asian", "Asian Indonesian", GeoAddressTier("Southeast Asia", "IDN", "Indonesia", "Jakarta", "Jakarta", "Kemang"), "Indonesian"),
        EthnicityGeoTemplate("Indian", "Indian", GeoAddressTier("South Asia", "IND", "India", "Maharashtra", "Mumbai", "Bandra"), "English"),
        EthnicityGeoTemplate("Latino", "Colombian Latino", GeoAddressTier("South America", "COL", "Colombia", "Bogotá", "Bogotá", "Chapinero"), "Spanish"),
        EthnicityGeoTemplate("Latino", "Mexican Latino", GeoAddressTier("North America", "MEX", "Mexico", "Mexico City", "Mexico City", "Roma Norte"), "Spanish"),
        EthnicityGeoTemplate("Mixed", "British Mixed", GeoAddressTier("Europe", "GBR", "United Kingdom", "London & South East", "London", "Kensington"), "English"),
        EthnicityGeoTemplate("Other", "Turkish Anatolian (Other)", GeoAddressTier("Middle East", "TUR", "Turkey", "Istanbul Province", "Istanbul", "Nişantaşı"), "Turkish")
    )

    private val residenceHubTemplates = listOf(
        CityHubTemplate("London", listOf("Marylebone", "Kensington", "Hampstead", "Greenwich", "Bloomsbury"), 51.5203, -0.1554, GeoAddressTier("Europe", "GBR", "United Kingdom", "London & South East", "London", "Marylebone")),
        CityHubTemplate("Cairo", listOf("Maadi", "Zamalek", "New Cairo", "Nasr City"), 30.0444, 31.2357, GeoAddressTier("North Africa", "EGY", "Egypt", "Cairo Governorate", "Cairo", "Maadi")),
        CityHubTemplate("Dubai", listOf("DIFC", "Jumeirah", "Downtown", "Marina"), 25.2116, 55.2816, GeoAddressTier("Middle East", "ARE", "United Arab Emirates", "Dubai", "Dubai", "DIFC")),
        CityHubTemplate("New York", listOf("SoHo", "Upper West Side", "Brooklyn Heights", "Tribeca"), 40.7233, -74.0030, GeoAddressTier("North America", "USA", "United States", "New York", "New York", "SoHo")),
        CityHubTemplate("Toronto", listOf("Yorkville", "Annex", "Rosedale", "Riverdale"), 43.6709, -79.3933, GeoAddressTier("North America", "CAN", "Canada", "Ontario", "Toronto", "Yorkville")),
        CityHubTemplate("Istanbul", listOf("Nişantaşı", "Kadıköy", "Bebek", "Cihangir"), 41.0522, 28.9939, GeoAddressTier("Middle East", "TUR", "Turkey", "Istanbul Province", "Istanbul", "Nişantaşı")),
        CityHubTemplate("Casablanca", listOf("Maarif", "Anfa", "Gauthier"), 33.5731, -7.5898, GeoAddressTier("North Africa", "MAR", "Morocco", "Casablanca-Settat", "Casablanca", "Maarif")),
        CityHubTemplate("Riyadh", listOf("Al Olaya", "Al Malqa", "Diplomatic Quarter"), 24.7136, 46.6753, GeoAddressTier("Middle East", "SAU", "Saudi Arabia", "Riyadh Province", "Riyadh", "Al Olaya")),
        CityHubTemplate("Kuala Lumpur", listOf("Mont Kiara", "Bangsar", "KLCC"), 3.1390, 101.6869, GeoAddressTier("Southeast Asia", "MYS", "Malaysia", "Kuala Lumpur", "Kuala Lumpur", "Mont Kiara")),
        CityHubTemplate("Paris", listOf("Le Marais", "Saint-Germain", "Batignolles"), 48.8566, 2.3522, GeoAddressTier("Europe", "FRA", "France", "Île-de-France", "Paris", "Le Marais"))
    )

    private val surnames = listOf(
        "Al-Mansoor", "Haddad", "Rahman", "Khoury", "El-Sayed", "Farooq", "Bennani", "Zaki",
        "Nassar", "Darwish", "Qureshi", "Okafor", "Benali", "Salazar", "Alvarez", "Patel",
        "Sharma", "Kaya", "Demir", "Sterling", "Bennett", "Lindqvist", "Moreau", "Suleiman",
        "Tadesse", "Hakim", "Habib", "Malik", "Tariq", "Ibrahim"
    )

    fun generateRandom1000Pool(
        count: Int = RANDOM_POOL_SIZE,
        seed: Long = Random.nextLong(),
        batchId: String = RANDOM_POOL_BATCH_ID
    ): List<FakePoolRecord> {
        val safeCount = count.coerceAtLeast(2)
        val rng = Random(seed)
        val occupations = listOf(
            "Architect", "Product Designer", "Pediatric Physician", "Environmental Economist",
            "Civil Engineer", "Literature Educator", "Urban Researcher", "Clinical Pharmacist",
            "Data Scientist", "Corporate Counsel", "Financial Analyst", "Professor"
        )
        val highSchoolEdus = listOf("High school diploma", "Secondary Certificate")
        val undergradEdus = listOf("Bachelor's Degree", "BSc Computer Science", "BA Literature", "BEng Civil Engineering")
        val postgradEdus = listOf("Master's Degree", "MSc Architecture", "PhD Research Fellow", "MBA Finance")
        val allEdus = highSchoolEdus + undergradEdus + postgradEdus

        val traditions = listOf("Islam", "Christianity", "Other")
        val traditionWeights = intArrayOf(64, 28, 8)
        val marriageOptions = OrynFaithCatalog.marriageIntentionOptions
        val politicsOptions = listOf("Moderate", "Traditional", "Community-Focused")

        return (0 until safeCount).map { idx ->
            val gender = if (idx % 2 == 0) "Man" else "Woman"
            val userId = randomPoolUserId(idx)
            val firstNames = if (gender == "Man") maleNames else femaleNames
            val displayName = "${firstNames[rng.nextInt(firstNames.size)]} ${surnames[rng.nextInt(surnames.size)]}"
                .take(60)

            // 1. Generate random preferences first so user attributes reflect realistic preference-driven variation
            val prefs = generateRandomDatingPreferences(
                rng = rng,
                gender = gender,
                scenario = "random_pool"
            )
            val prefMin = rng.nextInt(18, 46)
            val prefMax = (prefMin + rng.nextInt(6, 26)).coerceIn(prefMin, 77)
            val prefDistChoices = listOf(25, 50, 80, 150, 300, 500)
            val prefDist = prefDistChoices[rng.nextInt(prefDistChoices.size)]

            // 2. Age: ~55% anchored around preference window, ~45% across 18..72
            val age = if (rng.nextInt(100) < 55) {
                rng.nextInt(prefMin, (prefMax + 1).coerceAtMost(73)).toLong().coerceIn(18L, 77L)
            } else {
                rng.nextInt(18, 70).toLong()
            }

            // 3. Ethnicity & Origin Geo: ~55% aligned with random ethnicity preference (when specific), else uniform
            val specificEthPrefs = prefs.ethnicity.selectedValues.filterNot {
                it.equals(DatingPreferences.OPEN_TO_ALL_OPTION, ignoreCase = true)
            }
            val ethTemplate = if (specificEthPrefs.isNotEmpty() && rng.nextInt(100) < 55) {
                val targetEth = specificEthPrefs[rng.nextInt(specificEthPrefs.size)]
                val matching = ethnicityOriginTemplates.filter { it.ethnicity.equals(targetEth, ignoreCase = true) }
                if (matching.isNotEmpty()) matching[rng.nextInt(matching.size)]
                else ethnicityOriginTemplates[rng.nextInt(ethnicityOriginTemplates.size)]
            } else {
                ethnicityOriginTemplates[rng.nextInt(ethnicityOriginTemplates.size)]
            }

            // 4. Residence Hub: ~35% London (default active location) for local density + ~65% global cities
            val hub = if (rng.nextInt(100) < 35) {
                residenceHubTemplates.first()
            } else {
                residenceHubTemplates[rng.nextInt(residenceHubTemplates.size)]
            }
            val neighborhood = hub.neighborhoods[rng.nextInt(hub.neighborhoods.size)]
            val lat = (hub.lat + (rng.nextDouble() - 0.5) * 0.08).coerceIn(-89.0, 89.0)
            val lon = (hub.lon + (rng.nextDouble() - 0.5) * 0.08).coerceIn(-179.0, 179.0)
            val residenceGeo = hub.residenceGeo.copy(district = neighborhood)
            val natList = listOf(ethTemplate.originGeo.countryIso3, hub.residenceGeo.countryIso3).distinct()

            // 5. Marital status, Children, Family plans (preference-influenced)
            val maritalStatus = if (prefs.maritalStatus.selectedValues.isNotEmpty() && rng.nextInt(100) < 50) {
                prefs.maritalStatus.selectedValues[rng.nextInt(prefs.maritalStatus.selectedValues.size)]
            } else {
                pickWeighted(rng, OrynFaithCatalog.maritalStatusOptions, intArrayOf(74, 20, 6))
            }
            val hasChildBool = if (prefs.children.selectedValues.isNotEmpty() && rng.nextInt(100) < 50) {
                prefs.children.selectedValues.first().equals("Yes", ignoreCase = true)
            } else {
                age >= 32 && rng.nextInt(100) < 25
            }
            val childCount = if (hasChildBool) rng.nextInt(1, 3) else 0
            val childrenStatus = if (hasChildBool) "Yes" else "No"
            val willingWithChildren = if (hasChildBool || rng.nextInt(100) < 55) "Open" else "Yes"

            val familyPlans = if (prefs.familyPlans.selectedValues.isNotEmpty() && rng.nextInt(100) < 55) {
                prefs.familyPlans.selectedValues.first()
            } else {
                pickWeighted(rng, DatingPreferenceCategory.FAMILY_PLANS.options, intArrayOf(64, 12, 24))
            }

            // 6. Faith hierarchy
            val faith = pickWeighted(rng, traditions, traditionWeights)
            val branches = OrynFaithCatalog.branchesFor(faith).filter { it != "Other" && !it.startsWith("Other ") }
                .ifEmpty { listOf("Traditional") }
            val branch = branches[rng.nextInt(branches.size)]
            val schools = OrynFaithCatalog.schoolsFor(branch).filter { it != "Other" && it != "No particular school" }
                .ifEmpty { listOf("Traditional Practice") }
            val school = schools[rng.nextInt(schools.size)]
            val practice = OrynFaithCatalog.practiceCadences[rng.nextInt((OrynFaithCatalog.practiceCadences.size - 1).coerceAtLeast(1))]
            val dietary = OrynFaithCatalog.dietaryOptions[rng.nextInt(OrynFaithCatalog.dietaryOptions.size)]

            // 7. Substances & Education & Height & Hijab (preference-influenced)
            val smoking = if (prefs.smoking.selectedValues.isNotEmpty() && rng.nextInt(100) < 60) {
                prefs.smoking.selectedValues.first()
            } else {
                pickWeighted(rng, listOf("No", "Sometimes", "Yes"), intArrayOf(75, 18, 7))
            }
            val drinking = when {
                faith == "Islam" && rng.nextInt(100) < 92 -> "No"
                prefs.drinking.selectedValues.isNotEmpty() && rng.nextInt(100) < 55 -> prefs.drinking.selectedValues.first()
                else -> pickWeighted(rng, listOf("No", "Sometimes", "Yes"), intArrayOf(58, 34, 8))
            }
            val education = if (prefs.education.selectedValues.isNotEmpty() && rng.nextInt(100) < 55) {
                when (prefs.education.selectedValues[rng.nextInt(prefs.education.selectedValues.size)]) {
                    "High school" -> highSchoolEdus[rng.nextInt(highSchoolEdus.size)]
                    "Undergrad" -> undergradEdus[rng.nextInt(undergradEdus.size)]
                    else -> postgradEdus[rng.nextInt(postgradEdus.size)]
                }
            } else {
                allEdus[rng.nextInt(allEdus.size)]
            }
            val heightCm = if (gender == "Man") rng.nextInt(166, 197) else rng.nextInt(152, 181)
            val hijabStatus = when {
                gender == "Man" -> ""
                faith == "Islam" -> pickWeighted(
                    rng,
                    listOf(OrynFaithCatalog.HIJAB_STATUS_HIJAB, OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB, OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED),
                    intArrayOf(55, 35, 10)
                )
                else -> OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB
            }

            val marriageIntention = marriageOptions[rng.nextInt(marriageOptions.size)]
            val politics = politicsOptions[rng.nextInt(politicsOptions.size)]
            val tags = coreTags.shuffled(rng).take(3)
            val spokenLangs = listOf(ethTemplate.nativeLang, "English", if (hub.city == "Cairo" || hub.city == "Dubai" || hub.city == "Riyadh" || hub.city == "Casablanca") "Arabic" else "English")
                .distinct()
            val primaryPhoto = if (gender == "Man") {
                if (idx % 4 == 0) "drawable://img_omar_portrait" else "drawable://img_daniel_portrait"
            } else {
                if (idx % 4 == 1) "drawable://img_maya_portrait" else "drawable://img_soraya_portrait"
            }
            val secondaryPhoto = if (gender == "Man") {
                if (primaryPhoto.endsWith("omar_portrait")) "drawable://img_daniel_portrait" else "drawable://img_omar_portrait"
            } else {
                if (primaryPhoto.endsWith("maya_portrait")) "drawable://img_soraya_portrait" else "drawable://img_maya_portrait"
            }

            val profile = DiscoveryProfile(
                userId = userId,
                displayName = displayName,
                age = age,
                gender = gender,
                interestedIn = defaultInterestedInForGender(gender),
                maritalStatus = maritalStatus,
                bio = "${occupations[rng.nextInt(occupations.size)]} in $neighborhood, ${hub.city} seeking intentional marriage compatibility and shared values.",
                faith = faith,
                faithBranch = branch,
                schoolOfThought = school,
                practiceLevel = practice,
                dietaryLiving = dietary,
                heightCm = heightCm,
                heritage = ethTemplate.heritage,
                primaryNationality = natList.first(),
                dualNationality = natList.getOrElse(1) { "" },
                nationalities = natList,
                originGeo = ethTemplate.originGeo,
                residenceGeo = residenceGeo,
                nativeLanguage = ethTemplate.nativeLang,
                spokenLanguages = spokenLangs,
                languagePreferences = spokenLangs,
                hijabStatus = hijabStatus,
                hasChildren = hasChildBool,
                childrenCount = childCount,
                willingToMarryWithChildren = willingWithChildren,
                occupation = occupations[rng.nextInt(occupations.size)],
                education = education,
                cityName = hub.city,
                neighborhoodName = neighborhood,
                latitude = lat,
                longitude = lon,
                lifestyleTags = tags,
                promptQuestion = "Together, we could...",
                promptAnswer = "Build a marriage anchored in kindness, shared values, and peaceful home life.",
                photoUrl = primaryPhoto,
                galleryPhotos = listOf(
                    PhotoStorySlot(1, primaryPhoto, "Weekend walk near $neighborhood, ${hub.city}"),
                    PhotoStorySlot(2, secondaryPhoto, "Quiet afternoon reflection in ${hub.city}")
                ),
                phoneVerified = false,
                photoVerified = false,
                idVerified = false,
                isSynthetic = true,
                discoverable = true,
                marriageIntention = marriageIntention,
                datingIntentions = marriageIntention,
                childrenStatus = childrenStatus,
                familyPlans = familyPlans,
                drugs = "No",
                smoking = smoking,
                marijuana = "No",
                drinking = drinking,
                politics = politics,
                datingPreferences = prefs
            )

            FakePoolRecord(
                profile = profile,
                seedBatchId = batchId,
                scenario = "random_pool",
                isSynthetic = true,
                preferredAgeMin = prefMin,
                preferredAgeMax = prefMax,
                preferredMaxDistanceKm = prefDist,
                datingPreferences = prefs
            )
        }
    }
}
