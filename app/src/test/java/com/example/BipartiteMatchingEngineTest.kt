package com.example

import com.example.domain.OrynCompatibilityEngine
import com.example.domain.matching.BinaryPartition
import com.example.domain.matching.BipartiteCompatibilityGraph
import com.example.domain.matching.BipartiteCohortMatcher
import com.example.domain.matching.BipartiteGraphBuilder
import com.example.domain.matching.CompatibilityEdge
import com.example.domain.matching.DimensionId
import com.example.domain.matching.DimensionSpec
import com.example.domain.matching.EligibilityFailureReason
import com.example.domain.matching.EligibilityPolicy
import com.example.domain.matching.GenderPartitioner
import com.example.domain.matching.MatchingAlgorithm
import com.example.domain.matching.MatchingParticipant
import com.example.domain.matching.MissingDataPolicy
import com.example.domain.matching.MutualEligibilityEvaluator
import com.example.domain.matching.ReciprocalAggregationMode
import com.example.domain.matching.ReciprocalCompatibilityAggregator
import com.example.domain.matching.ReciprocalCompatibilityScorer
import com.example.domain.matching.ScoringConfiguration
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class BipartiteMatchingEngineTest {

    private fun participant(
        id: String,
        gender: String,
        age: Int = 30,
        minAge: Int = 22,
        maxAge: Int = 45,
        interestedIn: List<String> = emptyList(),
        faith: String = "Muslim",
        branch: String = "Sunni",
        school: String = "Hanafi",
        practice: String = "Practicing Regularly",
        dietary: String = "Halal / Conscious Dining",
        reflection: String = "Daily stillness",
        tags: Set<String> = setOf("Architecture", "Tea Rituals", "Bookshops"),
        maritalStatus: String = "Single",
        education: String = "Master's Degree",
        occupation: String = "Designer",
        lat: Double = 51.5203,
        lon: Double = -0.1554,
        maxDistKm: Int = 60,
        reachMode: String = "local",
        priorityOrder: String = "local_first",
        openToAllTraditions: Boolean = true,
        acceptedTraditions: Set<String> = emptySet(),
        discoverable: Boolean = true,
        idVerified: Boolean = true,
        phoneVerified: Boolean = true,
        isSynthetic: Boolean = false,
        verifiedMembersOnly: Boolean = false,
        discreetMode: Boolean = false,
        sanctuaryBreak: Boolean = false,
        blockedUids: Set<String> = emptySet(),
        passedUids: Set<String> = emptySet(),
        likedByUids: Set<String> = emptySet(),
        acceptedLifeChapters: Set<String> = emptySet()
    ): MatchingParticipant = MatchingParticipant(
        userId = id,
        displayName = "Member $id",
        age = age,
        gender = gender,
        interestedIn = interestedIn,
        maritalStatus = maritalStatus,
        faith = faith,
        faithBranch = branch,
        schoolOfThought = school,
        practiceLevel = practice,
        dietaryLiving = dietary,
        reflectionHabit = reflection,
        lifestyleTags = tags,
        education = education,
        occupation = occupation,
        cityName = "London",
        neighborhoodName = "Marylebone",
        latitude = lat,
        longitude = lon,
        discoverable = discoverable,
        idVerified = if (isSynthetic) false else idVerified,
        phoneVerified = if (isSynthetic) false else phoneVerified,
        isSynthetic = isSynthetic,
        minAge = minAge,
        maxAge = maxAge,
        maxDistanceKm = maxDistKm,
        reachMode = reachMode,
        priorityOrder = priorityOrder,
        openToAllTraditions = openToAllTraditions,
        acceptedTraditions = acceptedTraditions,
        acceptedBranches = emptySet(),
        verifiedMembersOnly = verifiedMembersOnly,
        discreetMode = discreetMode,
        sanctuaryBreak = sanctuaryBreak,
        blockedUids = blockedUids,
        passedUids = passedUids,
        likedByUids = likedByUids,
        acceptedLifeChapters = acceptedLifeChapters
    )

    private fun syntheticGraphWithCustomEdges(
        manIds: List<String>,
        womanIds: List<String>,
        rawEdges: List<Triple<String, String, Double>>
    ): BipartiteCompatibilityGraph {
        val men = manIds.sorted().map { participant(it, "Man") }
        val women = womanIds.sorted().map { participant(it, "Woman") }
        val edges = rawEdges.map { (m, w, s) ->
            CompatibilityEdge(
                manId = m,
                womanId = w,
                score = s,
                scorePercent = s.toInt(),
                maleToFemaleScore = s,
                femaleToMaleScore = s,
                distanceKm = 5,
                reasons = listOf("Fixture"),
                scoringVersion = "test.v1"
            )
        }.sortedWith(compareByDescending<CompatibilityEdge> { it.score }.thenBy { it.manId }.thenBy { it.womanId })
        return BipartiteCompatibilityGraph(
            men = men,
            women = women,
            edges = edges,
            adjacencyByMan = edges.groupBy { it.manId },
            adjacencyByWoman = edges.groupBy { it.womanId },
            rejectedPairsDiagnostics = emptyMap(),
            excludedParticipants = emptyMap(),
            configuration = ScoringConfiguration()
        )
    }

    // A. Strict Bipartite Partitioning
    @Test
    fun `test A strict bipartite partitioning excludes non-binary blank and rejects Everyone bypass`() {
        val cohort = listOf(
            participant("m1", "Man"),
            participant("m2", " man "),
            participant("w1", "Woman"),
            participant("nb1", "Non-binary", interestedIn = listOf("Everyone")),
            participant("blank1", ""),
            participant("everyone_man", "Man", interestedIn = listOf("Everyone"))
        )

        val partitioned = GenderPartitioner.partition(cohort)
        assertEquals(setOf("m1", "m2", "everyone_man"), partitioned.men.map { it.userId }.toSet())
        assertEquals(setOf("w1"), partitioned.women.map { it.userId }.toSet())
        assertTrue(partitioned.excludedParticipants.containsKey("nb1"))
        assertTrue(partitioned.excludedParticipants.containsKey("blank1"))

        val graph = BipartiteGraphBuilder.build(cohort)
        // Only m1-w1 and m2-w1 have valid strict binary preferences; everyone_man is rejected.
        assertEquals(setOf("m1" to "w1", "m2" to "w1"), graph.edges.map { it.manId to it.womanId }.toSet())
        assertNull(graph.edgeBetween("everyone_man", "w1"))
        assertTrue(
            graph.rejectedPairsDiagnostics["everyone_man" to "w1"]
                ?.contains(EligibilityFailureReason.GENDER_PREFERENCE_MISMATCH) == true
        )
    }

    // B. Same-Gender Prevention
    @Test
    fun `test B same gender edges never exist even with malformed interestedIn`() {
        val m1 = participant("m1", "Man", interestedIn = listOf("Man", "Woman"))
        val m2 = participant("m2", "Man", interestedIn = listOf("Man"))
        val w1 = participant("w1", "Woman", interestedIn = listOf("Woman"))
        val w2 = participant("w2", "Woman", interestedIn = listOf("Woman"))

        val evalMM = MutualEligibilityEvaluator.evaluateMutual(m1, m2)
        assertFalse(evalMM.eligible)
        assertTrue(EligibilityFailureReason.SAME_PARTITION_FORBIDDEN in evalMM.combinedFailures)

        val graph = BipartiteGraphBuilder.build(listOf(m1, m2, w1, w2))
        assertTrue(graph.edges.isEmpty())
        assertTrue(graph.edges.none { it.manId == it.womanId })
        val menIds = graph.men.map { it.userId }.toSet()
        val womenIds = graph.women.map { it.userId }.toSet()
        assertTrue(menIds.intersect(womenIds).isEmpty())
        assertTrue(graph.edges.all { it.manId in menIds && it.womanId in womenIds })
    }

    // C. Asymmetric Mutual Preferences
    @Test
    fun `test C asymmetric mutual preferences prevent edge when one perspective fails`() {
        // Man (31) accepts Woman (24..45); Woman (42) rejects Man (31) because her minAge is 35.
        val man = participant("m_asym", "Man", age = 31, minAge = 24, maxAge = 45)
        val woman = participant("w_asym", "Woman", age = 42, minAge = 35, maxAge = 50)

        val result = MutualEligibilityEvaluator.evaluateMutual(man, woman)
        assertTrue(result.manToWoman.eligible)
        assertFalse(result.womanToMan.eligible)
        assertFalse(result.eligible)
        assertTrue(EligibilityFailureReason.AGE_OUT_OF_RANGE in result.combinedFailures)

        val graph = BipartiteGraphBuilder.build(listOf(man, woman))
        assertTrue(graph.edges.isEmpty())
    }

    // D. Age Bounds Exclusion
    @Test
    fun `test D out of range age fails mandatory filter despite perfect profile overlap`() {
        val man = participant("m_perfect", "Man", age = 19, minAge = 18, maxAge = 40)
        val woman = participant("w_strict", "Woman", age = 28, minAge = 25, maxAge = 38)

        val graph = BipartiteGraphBuilder.build(listOf(man, woman))
        assertTrue(graph.edges.isEmpty())
        assertTrue(
            graph.rejectedPairsDiagnostics["m_perfect" to "w_strict"]
                ?.contains(EligibilityFailureReason.AGE_OUT_OF_RANGE) == true
        )
    }

    // E. Mandatory Relationship Intent / Life Chapter Mismatch
    @Test
    fun `test E mandatory relationship intent mismatch prevents edge and never converts to score bonus`() {
        val man = participant("m_single", "Man", maritalStatus = "Single", acceptedLifeChapters = setOf("Single"))
        val woman = participant("w_prev", "Woman", maritalStatus = "Previously Partnered", acceptedLifeChapters = setOf("Single"))

        val strictPolicy = EligibilityPolicy(enforceLifeChapterDealbreaker = true)
        val strictEval = MutualEligibilityEvaluator.evaluateMutual(man, woman, strictPolicy)
        assertFalse(strictEval.eligible)
        assertTrue(EligibilityFailureReason.LIFE_CHAPTER_DEALBREAKER in strictEval.combinedFailures)

        val config = ScoringConfiguration(eligibilityPolicy = strictPolicy)
        val graph = BipartiteGraphBuilder.build(listOf(man, woman), config)
        assertTrue(graph.edges.isEmpty())
    }

    // F. Missing / Incomplete Profile Attributes
    @Test
    fun `test F incomplete profiles never score 100 and are strictly lower than complete aligned profiles`() {
        val blankMan = participant(
            "m_blank", "Man",
            faith = "", branch = "", school = "",
            practice = "", dietary = "", reflection = "",
            tags = emptySet(), maritalStatus = "", education = "", occupation = ""
        )
        val blankWoman = participant(
            "w_blank", "Woman",
            faith = "", branch = "", school = "",
            practice = "", dietary = "", reflection = "",
            tags = emptySet(), maritalStatus = "", education = "", occupation = ""
        )
        val fullMan = participant("m_full", "Man")
        val fullWoman = participant("w_full", "Woman")

        for (policy in MissingDataPolicy.entries) {
            val cfg = ScoringConfiguration(missingDataPolicy = policy)
            val incompleteScore = ReciprocalCompatibilityScorer.scoreReciprocal(blankMan, blankWoman, cfg)
            val completeScore = ReciprocalCompatibilityScorer.scoreReciprocal(fullMan, fullWoman, cfg)

            assertTrue("Policy $policy gave invalid score ${incompleteScore.score}", incompleteScore.score in 0.0..75.0)
            assertTrue("Complete profile should strictly outscore empty one under $policy", completeScore.score > incompleteScore.score)
        }
    }

    // G. Reciprocal Score Symmetry / Aggregation
    @Test
    fun `test G reciprocal aggregator supports geometric arithmetic weighted and minimum modes`() {
        val geo = ReciprocalCompatibilityAggregator.aggregate(90.0, 10.0, ReciprocalAggregationMode.GEOMETRIC_MEAN)
        val arith = ReciprocalCompatibilityAggregator.aggregate(90.0, 10.0, ReciprocalAggregationMode.ARITHMETIC_MEAN)
        val weighted = ReciprocalCompatibilityAggregator.aggregate(90.0, 10.0, ReciprocalAggregationMode.WEIGHTED_ARITHMETIC_MEAN, alpha = 0.75)
        val minimum = ReciprocalCompatibilityAggregator.aggregate(90.0, 10.0, ReciprocalAggregationMode.MINIMUM)

        assertEquals(30.0, geo, 0.001)
        assertEquals(50.0, arith, 0.001)
        assertEquals(70.0, weighted, 0.001)
        assertEquals(10.0, minimum, 0.001)
        assertTrue("Geometric mean must penalize asymmetry more strictly than arithmetic mean", geo < arith)

        // Asymmetric directional preferences inside real scoring: closed faith vs open faith
        val closedMan = participant("m_closed", "Man", faith = "Muslim", openToAllTraditions = false)
        val openWoman = participant("w_open", "Woman", faith = "Hindu", openToAllTraditions = true)
        val reciprocal = ReciprocalCompatibilityScorer.scoreReciprocal(closedMan, openWoman)
        assertNotEquals(reciprocal.maleToFemaleScore, reciprocal.femaleToMaleScore)
        assertTrue(abs(reciprocal.score - kotlin.math.sqrt(reciprocal.maleToFemaleScore * reciprocal.femaleToMaleScore)) < 0.05)
    }

    // H. Zero-Candidate / No-Edge Cohort Handling
    @Test
    fun `test H empty partitions or zero eligible edges return safe empty MatchingResult`() {
        val emptyGraph = BipartiteGraphBuilder.build(emptyList())
        val emptyRes = BipartiteCohortMatcher.match(emptyGraph)
        assertEquals(0, emptyRes.totalMatchedPairs)
        assertEquals(0.0, emptyRes.totalCompatibilityScore, 0.001)
        assertTrue(emptyRes.hallReport.hallSatisfied)

        val incompatibleCohort = listOf(
            participant("m1", "Man", age = 20, minAge = 20, maxAge = 22),
            participant("w1", "Woman", age = 45, minAge = 40, maxAge = 50)
        )
        val noEdgeGraph = BipartiteGraphBuilder.build(incompatibleCohort)
        assertTrue(noEdgeGraph.edges.isEmpty())
        val noEdgeRes = BipartiteCohortMatcher.match(noEdgeGraph)
        assertEquals(0, noEdgeRes.totalMatchedPairs)
        assertEquals(listOf("m1"), noEdgeRes.unmatchedMenIds)
        assertEquals(listOf("w1"), noEdgeRes.unmatchedWomenIds)
        assertFalse(noEdgeRes.hallReport.hallSatisfied)
        assertEquals(setOf("m1"), noEdgeRes.hallReport.blockingWitnessSetM)
        assertTrue(noEdgeRes.hallReport.blockingNeighborhoodW.isEmpty())
    }

    // I. Hall's Marriage Condition Violation Detection
    @Test
    fun `test I Hall feasibility analyzer finds exact blocking witness S with N(S) strictly smaller than S`() {
        // 3 men compete for 1 single woman w1 -> |S| = 3, |N(S)| = 1 < 3
        val graph = syntheticGraphWithCustomEdges(
            manIds = listOf("m1", "m2", "m3"),
            womanIds = listOf("w1", "w2"),
            rawEdges = listOf(
                Triple("m1", "w1", 92.0),
                Triple("m2", "w1", 88.0),
                Triple("m3", "w1", 80.0)
            )
        )
        val report = BipartiteCohortMatcher.analyzeHallFeasibility(graph)
        assertFalse(report.hallSatisfied)
        assertEquals(1, report.maxMatchableMen)
        assertEquals(3, report.totalMenCount)
        assertTrue(report.blockingNeighborhoodW.size < report.blockingWitnessSetM.size)
        assertEquals(setOf("m1", "m2", "m3"), report.blockingWitnessSetM)
        assertEquals(setOf("w1"), report.blockingNeighborhoodW)
    }

    // J. Greedy Failure vs Optimal Graph Matching
    @Test
    fun `test J greedy fails augmenting path while optimal max-cardinality max-weight achieves higher cardinality and weight`() {
        val graph = syntheticGraphWithCustomEdges(
            manIds = listOf("m1", "m2"),
            womanIds = listOf("w1", "w2"),
            rawEdges = listOf(
                Triple("m1", "w1", 90.0),
                Triple("m1", "w2", 85.0),
                Triple("m2", "w1", 85.0)
            )
        )

        val greedy = BipartiteCohortMatcher.match(graph, MatchingAlgorithm.GREEDY_BASELINE)
        val optimal = BipartiteCohortMatcher.match(graph, MatchingAlgorithm.MAX_CARDINALITY_MAX_WEIGHT)

        assertEquals(1, greedy.totalMatchedPairs)
        assertEquals(90.0, greedy.totalCompatibilityScore, 0.001)

        assertEquals(2, optimal.totalMatchedPairs)
        assertEquals(170.0, optimal.totalCompatibilityScore, 0.001)
        assertTrue(optimal.totalMatchedPairs > greedy.totalMatchedPairs)
        assertTrue(optimal.totalCompatibilityScore > greedy.totalCompatibilityScore)
    }

    // K. Max-Cardinality Matching (Kuhn vs Hopcroft-Karp Equivalence)
    @Test
    fun `test K Kuhn and Hopcroft-Karp return identical maximum cardinality across complex augmenting graph`() {
        val graph = syntheticGraphWithCustomEdges(
            manIds = listOf("m1", "m2", "m3", "m4", "m5"),
            womanIds = listOf("w1", "w2", "w3", "w4", "w5"),
            rawEdges = listOf(
                Triple("m1", "w1", 80.0), Triple("m1", "w2", 70.0),
                Triple("m2", "w1", 85.0),
                Triple("m3", "w2", 75.0), Triple("m3", "w3", 90.0),
                Triple("m4", "w3", 88.0), Triple("m4", "w4", 72.0),
                Triple("m5", "w4", 91.0), Triple("m5", "w5", 65.0)
            )
        )
        val kuhn = BipartiteCohortMatcher.match(graph, MatchingAlgorithm.KUHN_MAX_CARDINALITY)
        val hk = BipartiteCohortMatcher.match(graph, MatchingAlgorithm.HOPCROFT_KARP_MAX_CARDINALITY)

        assertEquals(5, hk.totalMatchedPairs)
        assertEquals(hk.totalMatchedPairs, kuhn.totalMatchedPairs)
        assertTrue(hk.hallReport.hallSatisfied)
    }

    // L. Max-Weight Bipartite Matching vs Max-Cardinality
    @Test
    fun `test L pure max-weight picks highest total score even with lower cardinality than max-cardinality-max-weight`() {
        val graph = syntheticGraphWithCustomEdges(
            manIds = listOf("m1", "m2"),
            womanIds = listOf("w1", "w2"),
            rawEdges = listOf(
                Triple("m1", "w1", 95.0),
                Triple("m1", "w2", 15.0),
                Triple("m2", "w1", 15.0)
            )
        )
        val maxWeight = BipartiteCohortMatcher.match(graph, MatchingAlgorithm.MAX_WEIGHT_BIPARTITE)
        val maxCardMaxWeight = BipartiteCohortMatcher.match(graph, MatchingAlgorithm.MAX_CARDINALITY_MAX_WEIGHT)

        assertEquals(1, maxWeight.totalMatchedPairs)
        assertEquals(95.0, maxWeight.totalCompatibilityScore, 0.001)

        assertEquals(2, maxCardMaxWeight.totalMatchedPairs)
        assertEquals(30.0, maxCardMaxWeight.totalCompatibilityScore, 0.001)
    }

    // M. Max-Cardinality-Max-Weight Optimization
    @Test
    fun `test M max-cardinality-max-weight selects highest score among all maximum-cardinality matchings`() {
        val graph = syntheticGraphWithCustomEdges(
            manIds = listOf("m1", "m2", "m3"),
            womanIds = listOf("w1", "w2", "w3"),
            rawEdges = listOf(
                Triple("m1", "w1", 60.0), Triple("m1", "w2", 92.0), Triple("m1", "w3", 50.0),
                Triple("m2", "w1", 91.0), Triple("m2", "w2", 62.0), Triple("m2", "w3", 55.0),
                Triple("m3", "w1", 58.0), Triple("m3", "w2", 52.0), Triple("m3", "w3", 94.0)
            )
        )
        val result = BipartiteCohortMatcher.match(graph, MatchingAlgorithm.MAX_CARDINALITY_MAX_WEIGHT)
        assertEquals(3, result.totalMatchedPairs)
        // Optimal matching: (m1, w2)=92, (m2, w1)=91, (m3, w3)=94 => 277.0
        assertEquals(277.0, result.totalCompatibilityScore, 0.001)
        assertEquals(setOf("m1" to "w2", "m2" to "w1", "m3" to "w3"), result.matchedEdges.map { it.manId to it.womanId }.toSet())
    }

    // N. Synthetic Profile Isolation
    @Test
    fun `test N synthetic profiles never claim genuine verification and fail verifiedMembersOnly gate`() {
        val realVerifiedSeeker = participant("real_woman", "Woman", verifiedMembersOnly = true)
        val syntheticTamperedMan = participant(
            "syn_man_1", "Man",
            idVerified = true, // Even if raw flags are set true, isSynthetic overrides to false
            phoneVerified = true,
            isSynthetic = true
        )
        assertFalse(syntheticTamperedMan.isGenuineVerifiedMember())

        val eval = MutualEligibilityEvaluator.evaluateMutual(syntheticTamperedMan, realVerifiedSeeker)
        assertFalse(eval.eligible)
        assertTrue(
            EligibilityFailureReason.VERIFICATION_REQUIRED_REJECTS_SYNTHETIC_OR_UNVERIFIED in eval.combinedFailures
        )
    }

    // O. Blocked / Deactivated / Undiscoverable User Exclusion
    @Test
    fun `test O blocked deactivated discreet and undiscoverable profiles are excluded from edges`() {
        val man = participant("m_active", "Man")
        val blockedWoman = participant("w_blocked", "Woman", blockedUids = setOf("m_active"))
        val hiddenWoman = participant("w_hidden", "Woman", discoverable = false)
        val pausedWoman = participant("w_paused", "Woman", sanctuaryBreak = true)
        val discreetWoman = participant("w_discreet", "Woman", discreetMode = true, likedByUids = emptySet())
        val discreetLikedWoman = participant("w_discreet_liked", "Woman", discreetMode = true, likedByUids = setOf("m_active"))

        val graph = BipartiteGraphBuilder.build(
            listOf(man, blockedWoman, hiddenWoman, pausedWoman, discreetWoman, discreetLikedWoman)
        )
        assertEquals(listOf("m_active" to "w_discreet_liked"), graph.edges.map { it.manId to it.womanId })
        assertTrue(graph.rejectedPairsDiagnostics["m_active" to "w_blocked"]?.contains(EligibilityFailureReason.SAFETY_BLOCKED) == true)
        assertTrue(graph.rejectedPairsDiagnostics["m_active" to "w_hidden"]?.contains(EligibilityFailureReason.NOT_DISCOVERABLE) == true)
        assertTrue(graph.rejectedPairsDiagnostics["m_active" to "w_paused"]?.contains(EligibilityFailureReason.ACCOUNT_PAUSED) == true)
        assertTrue(graph.rejectedPairsDiagnostics["m_active" to "w_discreet"]?.contains(EligibilityFailureReason.DISCREET_VISIBILITY_LOCKED) == true)
    }

    // P. global_first Ranking & Deterministic Tie-Breaking
    @Test
    fun `test P global_first preserves compatibility score ranking and breaks ties deterministically by userId`() {
        val seekerProfile = DiscoveryProfile(
            userId = "seeker_w",
            gender = "Woman",
            interestedIn = listOf("Man"),
            age = 29L,
            faith = "Muslim",
            faithBranch = "Sunni",
            schoolOfThought = "Hanafi",
            practiceLevel = "Practicing Regularly",
            dietaryLiving = "Halal / Conscious Dining",
            lifestyleTags = listOf("Architecture", "Tea Rituals", "Bookshops"),
            latitude = 51.5203,
            longitude = -0.1554
        )
        val seekerAccount = UserAccount(
            userId = "seeker_w",
            minAge = 24,
            maxAge = 45,
            maxDistanceKm = 50000,
            reachMode = "worldwide",
            priorityOrder = "global_first",
            openToAllTraditions = true,
            latitude = 51.5203,
            longitude = -0.1554
        )

        val nearbyLowCompat = DiscoveryProfile(
            userId = "m_near_low",
            gender = "Man",
            interestedIn = listOf("Woman"),
            age = 30L,
            faith = "Atheist",
            faithBranch = "Humanist",
            schoolOfThought = "",
            practiceLevel = "Rarely",
            dietaryLiving = "Everything",
            lifestyleTags = listOf("Motorsport"),
            latitude = 51.5204,
            longitude = -0.1555
        )
        val distantHighCompat = DiscoveryProfile(
            userId = "m_far_high",
            gender = "Man",
            interestedIn = listOf("Woman"),
            age = 30L,
            faith = "Muslim",
            faithBranch = "Sunni",
            schoolOfThought = "Hanafi",
            practiceLevel = "Practicing Regularly",
            dietaryLiving = "Halal / Conscious Dining",
            lifestyleTags = listOf("Architecture", "Tea Rituals", "Bookshops"),
            latitude = 40.7128,
            longitude = -74.0060
        )
        val identicalB = distantHighCompat.copy(userId = "m_tie_b")
        val identicalA = distantHighCompat.copy(userId = "m_tie_a")

        val ranked = OrynCompatibilityEngine.filterAndRank(
            account = seekerAccount,
            myProfile = seekerProfile,
            candidates = listOf(nearbyLowCompat, identicalB, distantHighCompat, identicalA),
            excludedUids = emptySet()
        )
        assertEquals(4, ranked.size)
        // Nearby low-compatibility candidate MUST rank LAST in global_first (never zeroing high scores)
        assertEquals("m_near_low", ranked.last().userId)
        // Exact equal distance + score ties break deterministically: m_far_high < m_tie_a < m_tie_b
        assertEquals(listOf("m_far_high", "m_tie_a", "m_tie_b", "m_near_low"), ranked.map { it.userId })
    }

    // Q. Negative Weight & Invalid Configuration Rejection
    @Test
    fun `test Q invalid scoring configurations throw IllegalArgumentException`() {
        assertThrowsIllegalArg {
            ScoringConfiguration(
                dimensionSpecs = listOf(
                    DimensionSpec(DimensionId.FAITH_ALIGN, "Faith", -0.2),
                    DimensionSpec(DimensionId.SHARED_INTERESTS, "Interests", 1.2)
                )
            )
        }
        assertThrowsIllegalArg {
            ScoringConfiguration(
                dimensionSpecs = listOf(DimensionSpec(DimensionId.FAITH_ALIGN, "Faith", 0.0))
            )
        }
        assertThrowsIllegalArg {
            ScoringConfiguration(
                dimensionSpecs = listOf(
                    DimensionSpec(DimensionId.FAITH_ALIGN, "Faith", 0.5),
                    DimensionSpec(DimensionId.FAITH_ALIGN, "Dup", 0.5)
                )
            )
        }
        assertThrowsIllegalArg { ScoringConfiguration(asymmetricAlpha = 1.5) }
        assertThrowsIllegalArg { ScoringConfiguration(distanceScaleKm = 0.0) }
    }

    // R. Concurrent Profile Mutation Snapshot Isolation
    @Test
    fun `test R mutating external lists after snapshot creation does not alter graph or matching result`() {
        val mutableTags = mutableListOf("Architecture", "Tea Rituals", "Bookshops")
        val mutablePassed = mutableListOf<String>()

        val manProfile = DiscoveryProfile(
            userId = "m_snap",
            gender = "Man",
            interestedIn = listOf("Woman"),
            age = 30L,
            lifestyleTags = mutableTags
        )
        val manAcc = UserAccount(userId = "m_snap", minAge = 22, maxAge = 45, passedUids = mutablePassed)

        val womanProfile = DiscoveryProfile(
            userId = "w_snap",
            gender = "Woman",
            interestedIn = listOf("Man"),
            age = 28L,
            lifestyleTags = listOf("Architecture", "Tea Rituals", "Bookshops")
        )
        val womanAcc = UserAccount(userId = "w_snap", minAge = 22, maxAge = 45)

        val snapM = MatchingParticipant.from(manAcc, manProfile)
        val snapW = MatchingParticipant.from(womanAcc, womanProfile)

        // Mutate caller's underlying mutable lists after snapshots were built
        mutableTags.clear()
        mutablePassed.add("w_snap")

        val graph = BipartiteGraphBuilder.build(listOf(snapM, snapW))
        assertEquals(1, graph.edges.size)
        val res = BipartiteCohortMatcher.match(graph)
        assertEquals(1, res.totalMatchedPairs)
    }

    // S. Cross-Run Score Reproducibility
    @Test
    fun `test S identical inputs across shuffled permutations yield identical scores and matchings`() {
        val baseCohort = (1..8).map { participant("m$it", "Man", age = 25 + it, lat = 51.50 + it * 0.003) } +
            (1..8).map { participant("w$it", "Woman", age = 24 + it, lat = 51.51 + it * 0.002) }

        val baselineGraph = BipartiteGraphBuilder.build(baseCohort)
        val baselineMatch = BipartiteCohortMatcher.match(baselineGraph, MatchingAlgorithm.MAX_CARDINALITY_MAX_WEIGHT)

        for (seed in listOf(7, 42, 99, 2026)) {
            val shuffled = baseCohort.shuffled(Random(seed))
            val runGraph = BipartiteGraphBuilder.build(shuffled)
            val runMatch = BipartiteCohortMatcher.match(runGraph, MatchingAlgorithm.MAX_CARDINALITY_MAX_WEIGHT)

            assertEquals(baselineGraph.edges, runGraph.edges)
            assertEquals(baselineMatch.totalMatchedPairs, runMatch.totalMatchedPairs)
            assertEquals(baselineMatch.totalCompatibilityScore, runMatch.totalCompatibilityScore, 0.0)
            assertEquals(baselineMatch.matchedEdges, runMatch.matchedEdges)
        }
    }

    // T. Deterministic Pagination Consistency
    @Test
    fun `test T deterministic pagination partitions full ranked list cleanly without duplicates or skips`() {
        val seekerProfile = DiscoveryProfile(
            userId = "seeker_pag",
            gender = "Woman",
            interestedIn = listOf("Man"),
            age = 29L,
            latitude = 51.5203,
            longitude = -0.1554
        )
        val seekerAccount = UserAccount(
            userId = "seeker_pag",
            minAge = 20,
            maxAge = 50,
            maxDistanceKm = 100,
            openToAllTraditions = true,
            latitude = 51.5203,
            longitude = -0.1554
        )
        val pool = (1..15).map { idx ->
            DiscoveryProfile(
                userId = "m_cand_${idx.toString().padStart(2, '0')}",
                displayName = "Cand $idx",
                gender = "Man",
                interestedIn = listOf("Woman"),
                age = (26 + (idx % 6)).toLong(),
                faith = if (idx % 2 == 0) "Muslim" else "Spiritual",
                latitude = 51.5203 + (idx % 3) * 0.005,
                longitude = -0.1554
            )
        }

        val full = OrynCompatibilityEngine.filterAndRank(seekerAccount, seekerProfile, pool, emptySet())
        assertEquals(15, full.size)

        val page0 = OrynCompatibilityEngine.rankPage(seekerAccount, seekerProfile, pool, page = 0, pageSize = 4)
        val page1 = OrynCompatibilityEngine.rankPage(seekerAccount, seekerProfile, pool, page = 1, pageSize = 4)
        val page2 = OrynCompatibilityEngine.rankPage(seekerAccount, seekerProfile, pool, page = 2, pageSize = 4)
        val page3 = OrynCompatibilityEngine.rankPage(seekerAccount, seekerProfile, pool, page = 3, pageSize = 4)
        val page4 = OrynCompatibilityEngine.rankPage(seekerAccount, seekerProfile, pool, page = 4, pageSize = 4)

        assertEquals(15, page0.totalEligibleCount)
        assertEquals(4, page0.totalPages)
        assertTrue(page4.items.isEmpty())

        val combinedIds = (page0.items + page1.items + page2.items + page3.items).map { it.profile.userId }
        assertEquals(full.map { it.userId }, combinedIds)
        assertEquals(combinedIds.size, combinedIds.toSet().size)
    }

    private fun assertThrowsIllegalArg(block: () -> Unit) {
        var threw = false
        try {
            block()
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected IllegalArgumentException to be thrown", threw)
    }
}
