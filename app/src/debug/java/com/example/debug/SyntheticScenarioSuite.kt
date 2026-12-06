package com.example.debug

import com.example.domain.OrynCompatibilityEngine
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.PhotoStorySlot
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender
import com.google.firebase.firestore.DocumentSnapshot
import kotlin.math.max
import kotlin.math.min

data class SyntheticRecordWrapper(
    val profile: DiscoveryProfile,
    val seedBatchId: String,
    val scenario: String,
    val isSynthetic: Boolean,
    val preferredAgeMin: Int,
    val preferredAgeMax: Int,
    val preferredMaxDistanceKm: Int
)

data class ScenarioDiagnosticResult(
    val scenarioId: String,
    val title: String,
    val expectedOutcome: String,
    val observedOutcome: String,
    val passed: Boolean,
    val sampleCount: Int
)

object SyntheticScenarioSuite {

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

    fun fromSnapshot(doc: DocumentSnapshot): SyntheticRecordWrapper? {
        val profile = doc.toObject(
            DiscoveryProfile::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ) ?: return null
        val isSyn = doc.getBoolean("isSynthetic") ?: false
        if (!isSyn) return null
        return SyntheticRecordWrapper(
            profile = profile.copy(
                idVerified = false,
                photoVerified = false,
                phoneVerified = false
            ),
            seedBatchId = doc.getString("seedBatchId").orEmpty().ifBlank { "staging_live" },
            scenario = doc.getString("syntheticScenario").orEmpty().ifBlank { "general_pool" },
            isSynthetic = true,
            preferredAgeMin = (doc.getLong("preferredAgeMin") ?: 18L).toInt(),
            preferredAgeMax = (doc.getLong("preferredAgeMax") ?: 77L).toInt(),
            preferredMaxDistanceKm = (doc.getLong("preferredMaxDistanceKm") ?: 80L).toInt()
        )
    }

    fun generateLocalCohort(
        batchId: String = "oryn_dev_batch_01",
        maleCount: Int = 50,
        femaleCount: Int = 50
    ): List<SyntheticRecordWrapper> {
        val list = mutableListOf<SyntheticRecordWrapper>()
        for (i in 0 until maleCount) {
            list += buildRecord("Man", i, maleCount, batchId)
        }
        for (i in 0 until femaleCount) {
            list += buildRecord("Woman", i, femaleCount, batchId)
        }
        return list
    }

    private fun scenarioFor(gender: String, idx: Int, total: Int): String = when {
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
    ): SyntheticRecordWrapper {
        val scenario = scenarioFor(gender, idx, total)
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

        return SyntheticRecordWrapper(
            profile = profile,
            seedBatchId = batchId,
            scenario = scenario,
            isSynthetic = true,
            preferredAgeMin = prefMin,
            preferredAgeMax = prefMax,
            preferredMaxDistanceKm = prefDist
        )
    }

    fun evaluateAllScenarios(cohort: List<SyntheticRecordWrapper>): List<ScenarioDiagnosticResult> {
        val anchorAccount = UserAccount(
            userId = "scenario_anchor_woman",
            minAge = 25L,
            maxAge = 38L,
            maxDistanceKm = 50L,
            openToAllTraditions = true,
            latitude = 51.5203,
            longitude = -0.1554
        )
        val anchorProfile = DiscoveryProfile(
            userId = "scenario_anchor_woman",
            displayName = "Scenario Anchor",
            age = 29L,
            gender = "Woman",
            interestedIn = listOf("Man"),
            maritalStatus = "Single",
            faith = "Muslim",
            faithBranch = "Sunni",
            schoolOfThought = "Hanafi",
            practiceLevel = "Practicing Regularly",
            dietaryLiving = "Halal / Conscious Dining",
            cityName = "London",
            neighborhoodName = "Marylebone",
            latitude = 51.5203,
            longitude = -0.1554,
            lifestyleTags = listOf("Architecture", "Quiet Mornings", "Tea Rituals", "Bookshops", "Community Service")
        )

        fun pool(id: String) = cohort.filter { it.scenario == id }
        val allProfiles = cohort.map { it.profile }

        val highPool = pool("high_compatibility")
        val highRanked = OrynCompatibilityEngine.filterAndRank(
            anchorAccount, anchorProfile, highPool.map { it.profile }, emptySet()
        )
        val highTop = highRanked.maxOfOrNull {
            OrynCompatibilityEngine.evaluate(anchorAccount, anchorProfile, it).scorePercent
        } ?: 0

        val modPool = pool("moderate_compatibility")
        val modRanked = OrynCompatibilityEngine.filterAndRank(
            anchorAccount, anchorProfile, modPool.map { it.profile }, emptySet()
        )
        val modScore = modRanked.firstOrNull()?.let {
            OrynCompatibilityEngine.evaluate(anchorAccount, anchorProfile, it).scorePercent
        } ?: 0

        val lowPool = pool("low_compatibility")
        val lowCandidate = lowPool.firstOrNull { OrynCompatibilityEngine.isGenderCompatible(anchorProfile, it.profile) }
        val lowScore = lowCandidate?.let {
            OrynCompatibilityEngine.evaluate(anchorAccount, anchorProfile, it.profile).scorePercent
        } ?: 0

        val agePool = pool("incompatible_age")
        val ageRanked = OrynCompatibilityEngine.filterAndRank(
            anchorAccount, anchorProfile, agePool.map { it.profile }, emptySet()
        )

        val goalPool = pool("incompatible_relationship_goals")
        val goalMismatchCount = goalPool.count { it.profile.maritalStatus != anchorProfile.maritalStatus }

        val interestPool = pool("divergent_interests")
        val zeroSharedTags = interestPool.count {
            it.profile.lifestyleTags.intersect(anchorProfile.lifestyleTags.toSet()).isEmpty()
        }

        val lifestylePool = pool("divergent_lifestyle")
        val diffLifestyleCount = lifestylePool.count {
            it.profile.dietaryLiving != anchorProfile.dietaryLiving &&
                it.profile.practiceLevel != anchorProfile.practiceLevel
        }

        val isolated = pool("no_eligible_candidates").firstOrNull()
        val isolatedRanked = if (isolated != null) {
            val isoAcc = UserAccount(
                userId = isolated.profile.userId,
                minAge = isolated.preferredAgeMin.toLong(),
                maxAge = isolated.preferredAgeMax.toLong(),
                maxDistanceKm = isolated.preferredMaxDistanceKm.toLong(),
                openToAllTraditions = true,
                latitude = isolated.profile.latitude,
                longitude = isolated.profile.longitude
            )
            OrynCompatibilityEngine.filterAndRank(isoAcc, isolated.profile, allProfiles, emptySet())
        } else emptyList()

        val asymPool = pool("asymmetric_mutual_preferences")
        val asymWoman = asymPool.firstOrNull { it.profile.gender == "Woman" }
        val asymMan = asymPool.firstOrNull { it.profile.gender == "Man" }
        val asymPairResult = if (asymWoman != null && asymMan != null) {
            val wAcc = UserAccount(
                userId = asymWoman.profile.userId,
                minAge = asymWoman.preferredAgeMin.toLong(),
                maxAge = asymWoman.preferredAgeMax.toLong(),
                maxDistanceKm = asymWoman.preferredMaxDistanceKm.toLong(),
                openToAllTraditions = true,
                latitude = asymWoman.profile.latitude,
                longitude = asymWoman.profile.longitude
            )
            val mAcc = UserAccount(
                userId = asymMan.profile.userId,
                minAge = asymMan.preferredAgeMin.toLong(),
                maxAge = asymMan.preferredAgeMax.toLong(),
                maxDistanceKm = asymMan.preferredMaxDistanceKm.toLong(),
                openToAllTraditions = true,
                latitude = asymMan.profile.latitude,
                longitude = asymMan.profile.longitude
            )
            val aLikesB = OrynCompatibilityEngine.filterAndRank(wAcc, asymWoman.profile, listOf(asymMan.profile), emptySet()).isNotEmpty()
            val bLikesA = OrynCompatibilityEngine.filterAndRank(mAcc, asymMan.profile, listOf(asymWoman.profile), emptySet()).isNotEmpty()
            Triple(aLikesB, bLikesA, aLikesB != bLikesA)
        } else {
            Triple(false, false, false)
        }

        return listOf(
            ScenarioDiagnosticResult(
                scenarioId = "high_compatibility",
                title = "1. Highly compatible",
                expectedOutcome = "Eligible candidate with score >= 85%",
                observedOutcome = "${highRanked.size} eligible, peak score $highTop%",
                passed = highRanked.isNotEmpty() && highTop >= 85,
                sampleCount = highPool.size
            ),
            ScenarioDiagnosticResult(
                scenarioId = "moderate_compatibility",
                title = "2. Moderately compatible",
                expectedOutcome = "Eligible candidate scoring 45%–78% (< high)",
                observedOutcome = "Score $modScore% (${modRanked.size} eligible)",
                passed = modRanked.isNotEmpty() && modScore in 45..78 && modScore < highTop,
                sampleCount = modPool.size
            ),
            ScenarioDiagnosticResult(
                scenarioId = "low_compatibility",
                title = "3. Low compatibility",
                expectedOutcome = "Score <= 42% (< moderate) with 0 tag overlap",
                observedOutcome = "Score $lowScore%",
                passed = lowCandidate != null && lowScore in 0..42 && lowScore < modScore,
                sampleCount = lowPool.size
            ),
            ScenarioDiagnosticResult(
                scenarioId = "incompatible_age",
                title = "4. Incompatible age prefs",
                expectedOutcome = "Excluded by age window 25..38",
                observedOutcome = "${ageRanked.size} passed filter (${agePool.size} tested)",
                passed = agePool.isNotEmpty() && ageRanked.isEmpty(),
                sampleCount = agePool.size
            ),
            ScenarioDiagnosticResult(
                scenarioId = "incompatible_relationship_goals",
                title = "5. Incompatible goals",
                expectedOutcome = "Contrasting maritalStatus cues present",
                observedOutcome = "$goalMismatchCount divergent records",
                passed = goalPool.size >= 2 && goalMismatchCount >= 2,
                sampleCount = goalPool.size
            ),
            ScenarioDiagnosticResult(
                scenarioId = "divergent_interests",
                title = "6. Different interests",
                expectedOutcome = "Zero overlapping lifestyleTags",
                observedOutcome = "$zeroSharedTags/${interestPool.size} have 0 overlap",
                passed = interestPool.isNotEmpty() && zeroSharedTags == interestPool.size,
                sampleCount = interestPool.size
            ),
            ScenarioDiagnosticResult(
                scenarioId = "divergent_lifestyle",
                title = "7. Different lifestyle prefs",
                expectedOutcome = "Divergent diet and cadence",
                observedOutcome = "$diffLifestyleCount divergent profiles",
                passed = lifestylePool.size >= 2 && diffLifestyleCount >= 2,
                sampleCount = lifestylePool.size
            ),
            ScenarioDiagnosticResult(
                scenarioId = "no_eligible_candidates",
                title = "8. No eligible candidates",
                expectedOutcome = "0 eligible matches returned",
                observedOutcome = "${isolatedRanked.size} eligible matches",
                passed = isolated != null && isolatedRanked.isEmpty(),
                sampleCount = pool("no_eligible_candidates").size
            ),
            ScenarioDiagnosticResult(
                scenarioId = "asymmetric_mutual_preferences",
                title = "9. Asymmetric mutual prefs",
                expectedOutcome = "Strictly one-way match (A->B != B->A)",
                observedOutcome = "A->B=${asymPairResult.first}, B->A=${asymPairResult.second}",
                passed = asymPairResult.third,
                sampleCount = asymPool.size
            )
        )
    }
}
