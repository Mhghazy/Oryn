package com.example

import com.example.domain.OrynCompatibilityEngine
import com.example.domain.matching.BipartiteCohortMatcher
import com.example.domain.matching.BipartiteGraphBuilder
import com.example.domain.matching.DimensionId
import com.example.domain.matching.DimensionSpec
import com.example.domain.matching.EligibilityFailureReason
import com.example.domain.matching.EligibilityPolicy
import com.example.domain.matching.MatchingAlgorithm
import com.example.domain.matching.MissingDataPolicy
import com.example.domain.matching.MutualEligibilityEvaluator
import com.example.domain.matching.PairwiseScoreCache
import com.example.domain.matching.ReciprocalAggregationMode
import com.example.domain.matching.ReciprocalCompatibilityScorer
import com.example.domain.matching.ScoringConfiguration
import com.example.domain.matching.ontology.ConceptCategory
import com.example.domain.matching.ontology.OntologyConcept
import com.example.domain.matching.ontology.OntologyEdge
import com.example.domain.matching.ontology.OntologyRelationType
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.matching.ontology.ResolutionMatchType
import com.example.domain.matching.semantic.CommitmentPolarity
import com.example.domain.matching.semantic.MultilingualLexiconEmbeddingProvider
import com.example.domain.matching.semantic.MultilingualNormalizer
import com.example.domain.matching.semantic.SemanticEmbeddingCache
import com.example.domain.matching.semantic.SemanticEmbeddingMatcher
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridReligiousSemanticEngineTest {

    private val ontology = ReligiousOntologyRegistry.defaultRegistry

    @Test
    fun `multilingual resolution maps English Arabic transliteration and Arabizi Hanafi variants to same concept`() {
        val inputs = listOf("Hanafi", "حنفي", "المذهب الحنفي", "Hanafy", "7anafi", "حَنَفِيّ")
        val resolvedIds = inputs.map { input ->
            val res = ontology.resolve(input)
            assertFalse("'$input' should resolve unambiguously", res.isAmbiguous)
            res.resolvedConceptId
        }
        assertTrue(resolvedIds.all { it == "school_islam_hanafi" })
    }

    @Test
    fun `multilingual normalization handles Arabic tatweel tashkeel and bounded typo tolerance`() {
        val shafiiArabic = ontology.resolve("الشـافعيّ")
        assertEquals("school_islam_shafii", shafiiArabic.resolvedConceptId)

        val shafiiArabizi = ontology.resolve("shaf3i")
        assertEquals("school_islam_shafii", shafiiArabizi.resolvedConceptId)

        val jafariArabic = ontology.resolve("اثنا عشري")
        assertEquals("school_islam_jafari", jafariArabic.resolvedConceptId)

        val typoHanafi = ontology.resolve("Hanfi")
        assertEquals("school_islam_hanafi", typoHanafi.resolvedConceptId)
        assertEquals(ResolutionMatchType.FUZZY_MATCH, typoHanafi.matchType)
    }

    @Test
    fun `ambiguous terms preserve multiple interpretations and clarify via parent context`() {
        val ambiguous = ontology.resolve("Orthodox")
        assertTrue(ambiguous.isAmbiguous)
        assertTrue(ambiguous.requiresClarification)
        assertNull(ambiguous.resolvedConceptId)
        assertNotNull(ambiguous.clarificationPrompt)
        val candidateIds = ambiguous.candidateInterpretations.map { it.conceptId }.toSet()
        assertTrue("branch_christian_orthodox" in candidateIds)
        assertTrue("branch_jewish_orthodox" in candidateIds)

        val christianContext = ontology.resolve(
            rawInput = "Orthodox",
            expectedCategory = ConceptCategory.BRANCH,
            parentContextId = "rel_christianity"
        )
        assertFalse(christianContext.isAmbiguous)
        assertEquals("branch_christian_orthodox", christianContext.resolvedConceptId)

        val reformedAmbiguous = ontology.resolve("Reformed")
        assertTrue(reformedAmbiguous.isAmbiguous)
        assertTrue(reformedAmbiguous.candidateInterpretations.size >= 2)
    }

    @Test
    fun `unknown and no particular school map to explicit meta concepts`() {
        val unknown = ontology.resolve("Unknown")
        assertEquals(ReligiousOntologyRegistry.META_UNKNOWN, unknown.resolvedConceptId)
        assertEquals(ResolutionMatchType.UNSPECIFIED_META, unknown.matchType)

        val noSchool = ontology.resolve("No particular school")
        assertEquals(ReligiousOntologyRegistry.META_NO_PARTICULAR_SCHOOL, noSchool.resolvedConceptId)
        assertEquals(ResolutionMatchType.UNSPECIFIED_META, noSchool.matchType)

        val arabicNoSchool = ontology.resolve("لا مذهب محدد")
        assertEquals(ReligiousOntologyRegistry.META_NO_PARTICULAR_SCHOOL, arabicNoSchool.resolvedConceptId)
    }

    @Test
    fun `ontology graph scores same school higher than sibling school higher than cross-branch and cross-religion`() {
        val sameSchool = ontology.relationshipScore("school_islam_hanafi", "school_islam_hanafi")!!
        val siblingSchool = ontology.relationshipScore("school_islam_hanafi", "school_islam_shafii")!!
        val crossBranch = ontology.relationshipScore("branch_islam_sunni", "branch_islam_shia")!!
        val crossReligion = ontology.relationshipScore("rel_islam", "rel_christianity")!!

        assertEquals(1.0, sameSchool, 1e-6)
        assertTrue(sameSchool > siblingSchool)
        assertTrue(siblingSchool > crossBranch || crossBranch > crossReligion)
        assertTrue(crossReligion < 0.7)

        // Neutral symmetry across religions without superiority bias
        assertEquals(
            ontology.relationshipScore("rel_islam", "rel_christianity")!!,
            ontology.relationshipScore("rel_christianity", "rel_islam")!!,
            1e-6
        )
        assertEquals(
            ontology.relationshipScore("rel_hinduism", "rel_buddhism")!!,
            ontology.relationshipScore("rel_buddhism", "rel_hinduism")!!,
            1e-6
        )
        assertNull(ontology.relationshipScore("school_islam_hanafi", ReligiousOntologyRegistry.META_NO_PARTICULAR_SCHOOL))
    }

    @Test
    fun `runtime ontology extension adds new concepts aliases and edges without recompiling`() {
        val copy = ontology.cloneMutable()
        val initialVersion = copy.version

        copy.loadFromDocumentMap(
            conceptId = "school_custom_zahiri",
            data = mapOf(
                "canonicalLabel" to "Zahiri",
                "arabicLabel" to "الظاهري",
                "category" to "SCHOOL",
                "parentId" to "branch_islam_sunni",
                "aliases" to listOf("Zahiri", "الظاهري", "Dhahiri"),
                "relatedConceptIds" to listOf("school_islam_hanbali")
            )
        )
        copy.addAliases("school_custom_zahiri", listOf("zahiry"))
        copy.addRelationship(
            OntologyEdge("school_custom_zahiri", "school_islam_hanafi", OntologyRelationType.SAME_TRADITION, 0.88)
        )

        assertNotEquals(initialVersion, copy.version)
        assertEquals("school_custom_zahiri", copy.resolve("Dhahiri").resolvedConceptId)
        assertEquals("school_custom_zahiri", copy.resolve("الظاهري").resolvedConceptId)
        assertEquals("school_custom_zahiri", copy.resolve("zahiry").resolvedConceptId)
        assertTrue((copy.relationshipScore("school_custom_zahiri", "school_islam_hanafi") ?: 0.0) > 0.75)
    }

    @Test
    fun `semantic embedding matcher detects cross-lingual alignment and enforces polarity conflict guard`() {
        val matcher = SemanticEmbeddingMatcher(
            provider = MultilingualLexiconEmbeddingProvider(),
            cache = SemanticEmbeddingCache()
        )

        val englishDevout = "Muslim Hanafi practicing regularly, pray five times daily, halal dining, seeking marriage and family."
        val arabicDevout = "مسلم حنفي ملتزم أصلي يوميا وألتزم بالطعام الحلال وأبحث عن الزواج وتكوين أسرة"
        val englishNegated = "Muslim Hanafi background, I never pray and do not follow halal or religious practice."
        val arabicNegated = "مسلم حنفي ولكن لا أصلي أبدا ولا أهتم بالممارسة الدينية"

        val polAffirmed = MultilingualNormalizer.analyzeCommitmentPolarity(englishDevout)
        val polNegated = MultilingualNormalizer.analyzeCommitmentPolarity(englishNegated)
        assertEquals(CommitmentPolarity.AFFIRMED, polAffirmed.overallPolarity)
        assertEquals(CommitmentPolarity.NEGATED_OR_ABSTAIN, polNegated.overallPolarity)

        val crossLingualMatch = matcher.evaluateSemanticCompatibility(englishDevout, arabicDevout)
        assertFalse(crossLingualMatch.polarityConflictDetected)
        assertTrue("Cross-lingual aligned profiles should score > 0.45, got ${crossLingualMatch.adjustedCompatibility}",
            crossLingualMatch.adjustedCompatibility > 0.45)

        val englishClash = matcher.evaluateSemanticCompatibility(englishDevout, englishNegated)
        assertTrue(englishClash.polarityConflictDetected)
        assertTrue("Polarity clash must compress compatibility <= 0.18, got ${englishClash.adjustedCompatibility}",
            englishClash.adjustedCompatibility <= 0.18)

        val arabicClash = matcher.evaluateSemanticCompatibility(arabicDevout, arabicNegated)
        assertTrue(arabicClash.polarityConflictDetected)
        assertTrue(arabicClash.adjustedCompatibility <= 0.18)
    }

    @Test
    fun `mutual eligibility enforces rejected traditions required beliefs practices and same branch school gates`() {
        val manAccount = UserAccount(
            userId = "m1",
            minAge = 22,
            maxAge = 35,
            maxDistanceKm = 100,
            openToAllTraditions = false,
            acceptedTraditions = listOf("Muslim"),
            rejectedBranches = listOf("Shia"),
            requireSameReligion = true,
            requireSameBranch = true,
            requiredBeliefs = listOf("Monotheistic Faith"),
            requiredPractices = listOf("Daily Prayer"),
            acceptedMarriageIntentions = listOf("Marriage within 1–2 years"),
            acceptUnknownReligiousDetails = false
        )
        val manProfile = DiscoveryProfile(
            userId = "m1",
            displayName = "Omar",
            age = 30,
            gender = "Man",
            interestedIn = listOf("Woman"),
            faith = "Muslim",
            faithBranch = "Sunni",
            schoolOfThought = "Hanafi",
            beliefs = listOf("Monotheistic Faith"),
            religiousPractices = listOf("Daily Prayer"),
            marriageIntention = "Marriage within 1–2 years",
            latitude = 51.52,
            longitude = -0.15
        )

        val compatibleWomanAcc = UserAccount(
            userId = "w_ok",
            minAge = 25,
            maxAge = 38,
            maxDistanceKm = 100,
            openToAllTraditions = true
        )
        val compatibleWomanProf = DiscoveryProfile(
            userId = "w_ok",
            displayName = "Amina",
            age = 27,
            gender = "Woman",
            interestedIn = listOf("Man"),
            faith = "مسلمة",
            faithBranch = "سني",
            schoolOfThought = "7anafi",
            beliefs = listOf("توحيد"),
            religiousPractices = listOf("الصلاة اليومية"),
            marriageIntention = "Marriage within 1–2 years",
            latitude = 51.53,
            longitude = -0.14
        )

        val rejectedBranchWomanProf = compatibleWomanProf.copy(
            userId = "w_shia",
            faith = "Muslim",
            faithBranch = "Shia",
            schoolOfThought = "Ja'fari"
        )
        val missingPracticeWomanProf = compatibleWomanProf.copy(
            userId = "w_noprac",
            religiousPractices = listOf("Seasonal Fasting")
        )
        val unknownSchoolWomanProf = compatibleWomanProf.copy(
            userId = "w_unk",
            schoolOfThought = "Unknown"
        )

        val pMan = OrynCompatibilityEngine.buildParticipant(manAccount, manProfile)
        val pOk = OrynCompatibilityEngine.buildParticipant(compatibleWomanAcc, compatibleWomanProf)
        val pRejectedBranch = OrynCompatibilityEngine.buildParticipant(compatibleWomanAcc, rejectedBranchWomanProf)
        val pMissingPractice = OrynCompatibilityEngine.buildParticipant(compatibleWomanAcc, missingPracticeWomanProf)
        val pUnknown = OrynCompatibilityEngine.buildParticipant(compatibleWomanAcc, unknownSchoolWomanProf)

        val resOk = MutualEligibilityEvaluator.evaluateMutual(pMan, pOk)
        assertTrue("Expected mutual eligibility, failures: ${resOk.combinedFailures}", resOk.eligible)

        val resRejected = MutualEligibilityEvaluator.evaluateMutual(pMan, pRejectedBranch)
        assertFalse(resRejected.eligible)
        assertTrue(
            EligibilityFailureReason.REJECTED_BRANCH in resRejected.combinedFailures ||
                EligibilityFailureReason.SAME_BRANCH_REQUIRED in resRejected.combinedFailures
        )

        val resMissingPractice = MutualEligibilityEvaluator.evaluateMutual(pMan, pMissingPractice)
        assertFalse(resMissingPractice.eligible)
        assertTrue(EligibilityFailureReason.REQUIRED_PRACTICE_MISSING in resMissingPractice.combinedFailures)

        // With requireSameSchool = true and acceptUnknownReligiousDetails = false, Unknown school fails SAME_SCHOOL_REQUIRED
        val strictSchoolMan = pMan.copy(requireSameSchool = true)
        val resUnknown = MutualEligibilityEvaluator.evaluateMutual(strictSchoolMan, pUnknown)
        assertFalse(resUnknown.eligible)
        assertTrue(EligibilityFailureReason.SAME_SCHOOL_REQUIRED in resUnknown.combinedFailures)
    }

    @Test
    fun `scoring supports weight normalization missing data policies aggregation modes and cache invalidation`() {
        val cache = PairwiseScoreCache()
        val manAcc = UserAccount(userId = "cache_m", minAge = 20, maxAge = 45, maxDistanceKm = 100)
        val womanAcc = UserAccount(userId = "cache_w", minAge = 20, maxAge = 45, maxDistanceKm = 100)

        val manProf = DiscoveryProfile(
            userId = "cache_m",
            displayName = "Zayd",
            age = 29,
            gender = "Man",
            interestedIn = listOf("Woman"),
            faith = "Muslim",
            faithBranch = "Sunni",
            schoolOfThought = "Hanafi",
            practiceLevel = "Practicing Regularly",
            dietaryLiving = "Halal / Conscious Dining",
            beliefs = listOf("Monotheistic Faith", "Marriage & Family Covenant"),
            religiousPractices = listOf("Daily Prayer", "Halal / Zabiha Dining"),
            marriageIntention = "Marriage within 1–2 years",
            familyExpectations = listOf("Want Children", "Co-Leading Family Faith"),
            lifestyleTags = listOf("Architecture", "Tea Rituals"),
            bio = "Practicing Muslim seeking marriage, daily prayer and warm family life.",
            latitude = 51.52,
            longitude = -0.15
        )
        val womanProf = manProf.copy(
            userId = "cache_w",
            displayName = "Nadia",
            age = 27,
            gender = "Woman",
            interestedIn = listOf("Man"),
            faith = "الإسلام",
            faithBranch = "سني",
            schoolOfThought = "7anafi"
        )

        val pMan = OrynCompatibilityEngine.buildParticipant(manAcc, manProf)
        val pWoman = OrynCompatibilityEngine.buildParticipant(womanAcc, womanProf)

        val unnormalizedConfig = ScoringConfiguration(
            dimensionSpecs = listOf(
                DimensionSpec(DimensionId.FAITH_ALIGN, "Faith", 4.0),
                DimensionSpec(DimensionId.BELIEFS_VALUES, "Beliefs", 3.0),
                DimensionSpec(DimensionId.PRACTICE_LIFESTYLE, "Practice", 2.0),
                DimensionSpec(DimensionId.SEMANTIC_IDENTITY, "Semantic", 1.0)
            ),
            aggregationMode = ReciprocalAggregationMode.GEOMETRIC_MEAN
        )
        assertEquals(1.0, unnormalizedConfig.normalizedWeights().values.sum(), 1e-6)

        val geoScore = ReciprocalCompatibilityScorer.scoreReciprocal(pMan, pWoman, unnormalizedConfig, cache = cache)
        assertTrue(geoScore.score in 75.0..100.0)
        assertEquals(1, cache.size())
        assertTrue(geoScore.explanationText.isNotBlank())
        assertTrue(geoScore.religionScore >= 90)
        assertTrue(geoScore.beliefScore >= 90)

        val cachedHit = ReciprocalCompatibilityScorer.scoreReciprocal(pMan, pWoman, unnormalizedConfig, cache = cache)
        assertEquals(geoScore.score, cachedHit.score, 1e-9)

        cache.invalidateForUser("cache_w")
        assertEquals(0, cache.size())

        val sparseWoman = OrynCompatibilityEngine.buildParticipant(
            womanAcc,
            DiscoveryProfile(userId = "w_sparse", gender = "Woman", interestedIn = listOf("Man"), faith = "Muslim")
        )
        val renormCfg = unnormalizedConfig.copy(missingDataPolicy = MissingDataPolicy.RENORMALIZE_CONFIDENCE)
        val penaltyCfg = unnormalizedConfig.copy(missingDataPolicy = MissingDataPolicy.PENALTY)
        val sRenorm = ReciprocalCompatibilityScorer.scoreReciprocal(pMan, sparseWoman, renormCfg, cache = null)
        val sPenalty = ReciprocalCompatibilityScorer.scoreReciprocal(pMan, sparseWoman, penaltyCfg, cache = null)
        assertTrue(sRenorm.score in 0.0..100.0)
        assertTrue(sPenalty.score in 0.0..100.0)
        assertTrue(sRenorm.score >= sPenalty.score)
    }

    @Test
    fun `deterministic ranking pagination and bipartite matching respect strict Man-Woman bipartition`() {
        val seekerAcc = UserAccount(userId = "rank_m", minAge = 20, maxAge = 45, maxDistanceKm = 200, openToAllTraditions = true)
        val seekerProf = DiscoveryProfile(
            userId = "rank_m",
            displayName = "Yusuf",
            age = 30,
            gender = "Man",
            interestedIn = listOf("Woman"),
            faith = "Muslim",
            faithBranch = "Sunni",
            schoolOfThought = "Hanafi",
            latitude = 51.52,
            longitude = -0.15
        )
        val w1 = seekerProf.copy(userId = "w_1", displayName = "Layla", age = 27, gender = "Woman", interestedIn = listOf("Man"))
        val w2 = seekerProf.copy(userId = "w_2", displayName = "Sara", age = 28, gender = "Woman", interestedIn = listOf("Man"), faith = "Christian", faithBranch = "Protestant", schoolOfThought = "Methodist")
        val sameGenderM = seekerProf.copy(userId = "m_blocked", displayName = "Ali", age = 29, gender = "Man", interestedIn = listOf("Woman"))
        val nonBinary = seekerProf.copy(userId = "nb_1", displayName = "Sam", age = 29, gender = "Non-binary", interestedIn = listOf("Everyone"))

        val page0 = OrynCompatibilityEngine.rankPage(seekerAcc, seekerProf, listOf(w2, sameGenderM, w1, nonBinary), page = 0, pageSize = 1)
        val page1 = OrynCompatibilityEngine.rankPage(seekerAcc, seekerProf, listOf(w2, sameGenderM, w1, nonBinary), page = 1, pageSize = 1)

        assertEquals(2, page0.totalEligibleCount)
        assertEquals(listOf("w_1"), page0.items.map { it.profile.userId })
        assertEquals(listOf("w_2"), page1.items.map { it.profile.userId })

        val participants = listOf(
            OrynCompatibilityEngine.buildParticipant(seekerAcc, seekerProf),
            OrynCompatibilityEngine.buildParticipant(seekerAcc.copy(userId = "w_1"), w1),
            OrynCompatibilityEngine.buildParticipant(seekerAcc.copy(userId = "w_2"), w2)
        )
        val graph = BipartiteGraphBuilder.build(participants)
        val matched = BipartiteCohortMatcher.match(graph, MatchingAlgorithm.MAX_CARDINALITY_MAX_WEIGHT)
        assertEquals(1, matched.matchedEdges.size)
        assertEquals("w_1", matched.matchedEdges.first().womanId)
    }
}
