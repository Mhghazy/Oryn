package com.example.debug

import com.example.data.OrynFakePoolSeedData
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.model.DatingPreferences
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import com.google.firebase.firestore.DocumentSnapshot

data class SyntheticRecordWrapper(
    val profile: DiscoveryProfile,
    val seedBatchId: String,
    val scenario: String,
    val isSynthetic: Boolean,
    val preferredAgeMin: Int,
    val preferredAgeMax: Int,
    val preferredMaxDistanceKm: Int,
    val datingPreferences: DatingPreferences = profile.datingPreferences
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
            preferredMaxDistanceKm = (doc.getLong("preferredMaxDistanceKm") ?: 80L).toInt(),
            datingPreferences = profile.datingPreferences
        )
    }

    fun generateLocalCohort(
        batchId: String = OrynFakePoolSeedData.DEFAULT_BATCH_ID,
        maleCount: Int = 50,
        femaleCount: Int = 50
    ): List<SyntheticRecordWrapper> =
        OrynFakePoolSeedData.generateCohort(batchId, maleCount, femaleCount).map { rec ->
            SyntheticRecordWrapper(
                profile = rec.profile,
                seedBatchId = rec.seedBatchId,
                scenario = rec.scenario,
                isSynthetic = rec.isSynthetic,
                preferredAgeMin = rec.preferredAgeMin,
                preferredAgeMax = rec.preferredAgeMax,
                preferredMaxDistanceKm = rec.preferredMaxDistanceKm,
                datingPreferences = rec.datingPreferences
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
            faith = "Islam",
            faithBranch = "Sunni",
            schoolOfThought = "Hanafi",
            practiceLevel = "Practicing Regularly",
            dietaryLiving = "Halal / Conscious Dining",
            hijabStatus = "Hijab",
            hasChildren = false,
            childrenCount = 0,
            willingToMarryWithChildren = "Open",
            nationalities = listOf("EGY", "GBR"),
            originGeo = com.example.domain.catalog.GeoAddressTier(
                region = "North Africa",
                countryIso3 = "EGY",
                countryName = "Egypt",
                adminDivision = "Cairo Governorate",
                city = "Cairo",
                district = "Maadi"
            ),
            residenceGeo = com.example.domain.catalog.GeoAddressTier(
                region = "Europe",
                countryIso3 = "GBR",
                countryName = "United Kingdom",
                adminDivision = "London & South East",
                city = "London",
                district = "Marylebone"
            ),
            nativeLanguage = "Arabic",
            spokenLanguages = listOf("Arabic", "English"),
            languagePreferences = listOf("Arabic", "English"),
            marriageIntention = "Seeking marriage within 1 year",
            datingIntentions = "Seeking marriage within 1 year",
            familyPlans = "Want children",
            education = "Master's Degree",
            smoking = "No",
            drinking = "No",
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
