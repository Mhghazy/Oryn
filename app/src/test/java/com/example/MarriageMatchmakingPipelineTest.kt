package com.example

import com.example.domain.OrynCompatibilityEngine
import com.example.domain.ai.AiProfileMemory
import com.example.domain.ai.AiRecommendationCoordinator
import com.example.domain.catalog.CompoundGeoNationalityRule
import com.example.domain.catalog.GeoAddressTier
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.matching.BipartiteCohortMatcher
import com.example.domain.matching.BipartiteGraphBuilder
import com.example.domain.matching.EligibilityFailureReason
import com.example.domain.matching.MatchingAlgorithm
import com.example.domain.matching.MatchingParticipant
import com.example.domain.matching.MutualEligibilityEvaluator
import com.example.domain.matching.MutualMatchStatus
import com.example.domain.matching.ontology.ConceptCategory
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarriageMatchmakingPipelineTest {

    private fun baseManAccount(uid: String = "man_1"): UserAccount = UserAccount(
        userId = uid,
        minAge = 22L,
        maxAge = 40L,
        maxDistanceKm = 500L,
        reachMode = "worldwide",
        openToAllTraditions = true,
        latitude = 30.0444,
        longitude = 31.2357
    )

    private fun baseManProfile(uid: String = "man_1"): DiscoveryProfile = DiscoveryProfile(
        userId = uid,
        displayName = "Tariq",
        age = 31L,
        gender = "Male",
        interestedIn = listOf("Woman"),
        maritalStatus = "Single",
        faith = "Islam",
        faithBranch = "Sunni",
        schoolOfThought = "Hanafi",
        marriageIntention = "Seeking marriage within 1 year",
        datingIntentions = "Seeking marriage within 1 year",
        nationalities = listOf("EGY"),
        originGeo = GeoAddressTier("Middle East", "EGY", "Egypt", "Cairo Governorate", "Cairo", "Zamalek"),
        residenceGeo = GeoAddressTier("Middle East", "EGY", "Egypt", "Cairo Governorate", "Cairo", "Maadi"),
        nativeLanguage = "Arabic",
        spokenLanguages = listOf("Arabic", "English"),
        cityName = "Cairo",
        latitude = 30.0444,
        longitude = 31.2357,
        discoverable = true
    )

    private fun baseWomanProfile(
        uid: String = "woman_1",
        hijabStatus: String = OrynFaithCatalog.HIJAB_STATUS_HIJAB,
        nationalities: List<String> = listOf("SYR"),
        originGeo: GeoAddressTier = GeoAddressTier("Middle East", "SYR", "Syria", "Damascus Governorate", "Damascus", "Mazzeh"),
        residenceGeo: GeoAddressTier = GeoAddressTier("Middle East", "EGY", "Egypt", "Cairo Governorate", "Cairo", "Maadi"),
        faith: String = "Islam",
        faithBranch: String = "Sunni",
        schoolOfThought: String = "Hanafi",
        marriageIntention: String = "Seeking marriage within 1 year"
    ): DiscoveryProfile = DiscoveryProfile(
        userId = uid,
        displayName = "Salma",
        age = 27L,
        gender = "Female",
        interestedIn = listOf("Man"),
        maritalStatus = "Single",
        hijabStatus = hijabStatus,
        faith = faith,
        faithBranch = faithBranch,
        schoolOfThought = schoolOfThought,
        marriageIntention = marriageIntention,
        datingIntentions = marriageIntention,
        nationalities = nationalities,
        originGeo = originGeo,
        residenceGeo = residenceGeo,
        nativeLanguage = "Arabic",
        spokenLanguages = listOf("Arabic", "English"),
        cityName = residenceGeo.city.ifBlank { "Cairo" },
        latitude = 30.0444,
        longitude = 31.2357,
        discoverable = true
    )

    @Test
    fun `hijab mandatory filter excludes No Hijab and Undisclosed and NEVER infers hijab from religion or photo`() {
        val seekerProfile = baseManProfile()
        val seekerAccount = baseManAccount().copy(
            preferredHijabStatus = OrynFaithCatalog.PREFERRED_HIJAB_HIJAB,
            hijabMandatory = true
        )

        val hijabiWoman = baseWomanProfile(uid = "w_hijab", hijabStatus = OrynFaithCatalog.HIJAB_STATUS_HIJAB)
        val noHijabWoman = baseWomanProfile(uid = "w_no_hijab", hijabStatus = OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB)
        // Even with Muslim faith, Sunni Hanafi branch, and a photo URL hinting at hijab, Undisclosed must NEVER be inferred
        val undisclosedWoman = baseWomanProfile(
            uid = "w_undisclosed",
            hijabStatus = OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED,
            faith = "Islam",
            faithBranch = "Sunni",
            schoolOfThought = "Hanafi"
        ).copy(photoUrl = "https://example.com/hijab_portrait.jpg")

        val ranked = OrynCompatibilityEngine.filterAndRank(
            account = seekerAccount,
            myProfile = seekerProfile,
            candidates = listOf(hijabiWoman, noHijabWoman, undisclosedWoman),
            excludedUids = emptySet()
        )
        assertEquals(listOf("w_hijab"), ranked.map { it.userId })

        val undisclosedEval = MutualEligibilityEvaluator.evaluateDirectional(
            seeker = MatchingParticipant.from(seekerAccount, seekerProfile),
            candidate = MatchingParticipant.from(UserAccount(userId = "w_undisclosed"), undisclosedWoman)
        )
        assertFalse(undisclosedEval.eligible)
        assertTrue(EligibilityFailureReason.HIJAB_UNDISCLOSED_EXCLUDED in undisclosedEval.failureReasons)
    }

    @Test
    fun `casual dating and hookup intentions are strictly rejected without fallback or relaxation`() {
        val seekerProfile = baseManProfile()
        val seekerAccount = baseManAccount()

        val marriageWoman = baseWomanProfile(uid = "w_marriage", marriageIntention = "Seeking marriage within 1–2 years")
        val casualWoman = baseWomanProfile(uid = "w_casual", marriageIntention = "Casual dating")
        val hookupWoman = baseWomanProfile(uid = "w_hookup", marriageIntention = "Something casual / hookup")

        val ranked = OrynCompatibilityEngine.filterAndRank(
            account = seekerAccount,
            myProfile = seekerProfile,
            candidates = listOf(marriageWoman, casualWoman, hookupWoman),
            excludedUids = emptySet()
        )
        assertEquals(listOf("w_marriage"), ranked.map { it.userId })

        // Zero fallback when only incompatible candidates exist
        val emptyOnStrictMismatch = OrynCompatibilityEngine.filterAndRank(
            account = seekerAccount,
            myProfile = seekerProfile,
            candidates = listOf(casualWoman, hookupWoman),
            excludedUids = emptySet()
        )
        assertTrue(emptyOnStrictMismatch.isEmpty())
    }

    @Test
    fun `compound nationality and 5-tier adaptive geo rules match Syrian or Moroccan residing in Cairo and reject mismatches`() {
        val seekerProfile = baseManProfile()
        val cairoEgypt = GeoAddressTier(
            region = "Middle East",
            countryIso3 = "EGY",
            countryName = "Egypt",
            adminDivision = "Cairo Governorate",
            city = "Cairo",
            district = ""
        )
        val compoundRule = CompoundGeoNationalityRule(
            nationalities = listOf("SYR", "MAR"),
            targetLocations = listOf(cairoEgypt),
            locationScope = "residence"
        )
        val seekerAccount = baseManAccount().copy(
            preferredCompoundGeoQueries = listOf(compoundRule),
            compoundGeoMandatory = true
        )

        val syrianInCairo = baseWomanProfile(
            uid = "w_syr_cairo",
            nationalities = listOf("SYR"),
            originGeo = GeoAddressTier("Middle East", "SYR", "Syria", "Damascus Governorate", "Damascus", "Mazzeh"),
            residenceGeo = GeoAddressTier("Middle East", "EGY", "Egypt", "Cairo Governorate", "Cairo", "Maadi")
        )
        val moroccanInCairo = baseWomanProfile(
            uid = "w_mar_cairo",
            nationalities = listOf("MAR"),
            originGeo = GeoAddressTier("North Africa", "MAR", "Morocco", "Casablanca-Settat", "Casablanca", "Maarif"),
            residenceGeo = GeoAddressTier("Middle East", "EGY", "Egypt", "Cairo Governorate", "Cairo", "Zamalek")
        )
        val syrianInRiyadh = baseWomanProfile(
            uid = "w_syr_riyadh",
            nationalities = listOf("SYR"),
            residenceGeo = GeoAddressTier("Middle East", "SAU", "Saudi Arabia", "Riyadh Province", "Riyadh", "Al Olaya")
        )
        val egyptianInCairo = baseWomanProfile(
            uid = "w_egy_cairo",
            nationalities = listOf("EGY"),
            residenceGeo = GeoAddressTier("Middle East", "EGY", "Egypt", "Cairo Governorate", "Cairo", "Maadi")
        )
        // Missing adminDivision must fail-closed when rule specifies Cairo Governorate
        val syrianMissingAdmin = baseWomanProfile(
            uid = "w_syr_missing_gov",
            nationalities = listOf("SYR"),
            residenceGeo = GeoAddressTier("Middle East", "EGY", "Egypt", "", "Cairo", "")
        )

        val ranked = OrynCompatibilityEngine.filterAndRank(
            account = seekerAccount,
            myProfile = seekerProfile,
            candidates = listOf(syrianInCairo, moroccanInCairo, syrianInRiyadh, egyptianInCairo, syrianMissingAdmin),
            excludedUids = emptySet()
        )
        assertEquals(setOf("w_syr_cairo", "w_mar_cairo"), ranked.map { it.userId }.toSet())
    }

    @Test
    fun `missing religion when mandatory excludes Prefer not to disclose fail-closed`() {
        val seekerProfile = baseManProfile()
        val seekerAccount = baseManAccount().copy(
            openToAllTraditions = false,
            requireSameReligion = true,
            acceptUnknownReligiousDetails = false
        )

        val undisclosedFaithWoman = baseWomanProfile(
            uid = "w_unknown_faith",
            faith = "Prefer not to disclose",
            faithBranch = "Prefer not to disclose",
            schoolOfThought = "Prefer not to disclose"
        )
        val islamWoman = baseWomanProfile(uid = "w_islam", faith = "Islam", faithBranch = "Sunni", schoolOfThought = "Shafi'i")

        val ranked = OrynCompatibilityEngine.filterAndRank(
            account = seekerAccount,
            myProfile = seekerProfile,
            candidates = listOf(undisclosedFaithWoman, islamWoman),
            excludedUids = emptySet()
        )
        assertEquals(listOf("w_islam"), ranked.map { it.userId })
    }

    @Test
    fun `bilingual Arabic and English MH-SMA ontology resolves Islam and Christianity branches symmetrically`() {
        val registry = ReligiousOntologyRegistry.defaultRegistry

        val arIslam = registry.resolve("الإسلام", ConceptCategory.RELIGION)
        val enIslam = registry.resolve("Islam", ConceptCategory.RELIGION)
        assertNotNull(arIslam.resolvedConceptId)
        assertEquals(enIslam.resolvedConceptId, arIslam.resolvedConceptId)

        val arSunni = registry.resolve("أهل السنة", ConceptCategory.BRANCH, arIslam.resolvedConceptId)
        val enSunni = registry.resolve("Sunni", ConceptCategory.BRANCH, enIslam.resolvedConceptId)
        assertNotNull(arSunni.resolvedConceptId)
        assertEquals(enSunni.resolvedConceptId, arSunni.resolvedConceptId)

        val arOriental = registry.resolve("أرثوذكس مشرقيون", ConceptCategory.BRANCH)
        val enOriental = registry.resolve("Oriental Orthodox", ConceptCategory.BRANCH)
        assertNotNull(arOriental.resolvedConceptId)
        assertEquals(enOriental.resolvedConceptId, arOriental.resolvedConceptId)
    }

    @Test
    fun `stage 5 distinguishes ONE_WAY_ELIGIBLE RECIPROCAL_COMPATIBLE and MUTUAL_MATCH cleanly`() {
        val seekerProfile = baseManProfile()
        val seekerAccount = baseManAccount()
        val wRecip = baseWomanProfile(uid = "w_recip")
        val wOneWay = baseWomanProfile(uid = "w_one_way")
        val wMutual = baseWomanProfile(uid = "w_mutual")

        val ranked = OrynCompatibilityEngine.filterAndRankDetailed(
            account = seekerAccount,
            myProfile = seekerProfile,
            candidates = listOf(wRecip, wOneWay, wMutual),
            excludedUids = emptySet(),
            partnerAccounts = mapOf(
                "w_recip" to UserAccount(userId = "w_recip", minAge = 25, maxAge = 40, openToAllTraditions = true),
                "w_mutual" to UserAccount(userId = "w_mutual", minAge = 25, maxAge = 40, openToAllTraditions = true)
            ),
            likedByCandidateUids = emptySet(),
            mutualMatchedUids = setOf("w_mutual")
        )
        val byId = ranked.associateBy { it.profile.userId }
        assertEquals(MutualMatchStatus.RECIPROCAL_COMPATIBLE, byId["w_recip"]?.mutualStatus)
        assertEquals(MutualMatchStatus.ONE_WAY_ELIGIBLE, byId["w_one_way"]?.mutualStatus)
        assertEquals(MutualMatchStatus.MUTUAL_MATCH, byId["w_mutual"]?.mutualStatus)
    }

    @Test
    fun `live production AI recommendations strictly exclude synthetic and demo profiles`() {
        val seekerProfile = baseManProfile()
        val seekerAccount = baseManAccount()
        val realWoman = baseWomanProfile(uid = "real_woman_prod_1")
        val synWoman = baseWomanProfile(uid = "syn_woman_001").copy(isSynthetic = true)
        val demoWoman = baseWomanProfile(uid = "demo_maya_28").copy(isSynthetic = false)

        val liveResults = AiRecommendationCoordinator.computeGroundedCandidates(
            account = seekerAccount,
            myProfile = seekerProfile,
            rawPool = listOf(realWoman, synWoman, demoWoman),
            memory = AiProfileMemory(userId = seekerProfile.userId),
            isLiveProduction = true
        )
        assertEquals(listOf("real_woman_prod_1"), liveResults.map { it.profile.userId })
    }

    @Test
    fun `bipartite cohort matcher verifies Hall feasibility across strict marriage partitions`() {
        val m1 = MatchingParticipant.from(baseManAccount("m1"), baseManProfile("m1"))
        val m2 = MatchingParticipant.from(baseManAccount("m2"), baseManProfile("m2"))
        val w1 = MatchingParticipant.from(
            UserAccount(userId = "w1", minAge = 25, maxAge = 40, openToAllTraditions = true),
            baseWomanProfile("w1")
        )
        val graph = BipartiteGraphBuilder.build(listOf(m1, m2, w1))
        val matching = BipartiteCohortMatcher.match(graph, MatchingAlgorithm.MAX_CARDINALITY_MAX_WEIGHT)
        assertEquals(1, matching.totalMatchedPairs)
        assertFalse(matching.hallReport.hallSatisfied)
        assertEquals(setOf("m1", "m2"), matching.hallReport.blockingWitnessSetM)
        assertEquals(setOf("w1"), matching.hallReport.blockingNeighborhoodW)
    }
}
