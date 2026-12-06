package com.example.domain.matching

import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class BinaryPartition {
    MAN,
    WOMAN
}

enum class MissingDataPolicy {
    /** Applies a low-neutral baseline (0.35) so missing attributes neither reward nor zero out a profile. */
    NEUTRAL_CONFIDENCE,
    /** Penalizes missing attributes directly (0.05). */
    PENALTY,
    /** Renormalizes across observed dimensions and attenuates by a completeness factor. */
    RENORMALIZE_CONFIDENCE
}

enum class ReciprocalAggregationMode {
    GEOMETRIC_MEAN,
    ARITHMETIC_MEAN,
    WEIGHTED_ARITHMETIC_MEAN,
    MINIMUM
}

enum class DimensionId {
    FAITH_ALIGN,
    PRACTICE_LIFESTYLE,
    SHARED_INTERESTS,
    LIFE_CHAPTER,
    GEOGRAPHIC_PROXIMITY,
    BACKGROUND_DEPTH
}

data class DimensionSpec(
    val id: DimensionId,
    val label: String,
    val weight: Double
) {
    init {
        require(weight.isFinite() && weight >= 0.0) {
            "Dimension weight for $id must be finite and non-negative, got $weight"
        }
    }
}

data class EligibilityPolicy(
    val enforceSamePartitionRejection: Boolean = true,
    val requireMutualGenderPreference: Boolean = true,
    val enforceMutualAgeRange: Boolean = true,
    val enforceMutualDistanceReach: Boolean = true,
    val enforceMutualFaithFilters: Boolean = true,
    val enforceVerifiedMemberGate: Boolean = true,
    val enforceDiscoverableAndActive: Boolean = true,
    val enforceSafetyBlocks: Boolean = true,
    val enforceLifeChapterDealbreaker: Boolean = false
)

data class ScoringConfiguration(
    val version: String = "oryn.bipartite.v2",
    val dimensionSpecs: List<DimensionSpec> = defaultDimensions(),
    val aggregationMode: ReciprocalAggregationMode = ReciprocalAggregationMode.GEOMETRIC_MEAN,
    val asymmetricAlpha: Double = 0.5,
    val missingDataPolicy: MissingDataPolicy = MissingDataPolicy.NEUTRAL_CONFIDENCE,
    val distanceScaleKm: Double = 60.0,
    val eligibilityPolicy: EligibilityPolicy = EligibilityPolicy()
) {
    init {
        require(dimensionSpecs.isNotEmpty()) { "ScoringConfiguration must define at least one dimension." }
        val ids = dimensionSpecs.map { it.id }
        require(ids.toSet().size == ids.size) { "ScoringConfiguration contains duplicate dimension IDs." }
        val totalWeight = dimensionSpecs.sumOf { it.weight }
        require(totalWeight.isFinite() && totalWeight > 0.0) {
            "Total dimension weight must be > 0.0, got $totalWeight"
        }
        require(asymmetricAlpha.isFinite() && asymmetricAlpha in 0.0..1.0) {
            "asymmetricAlpha must be in [0.0, 1.0], got $asymmetricAlpha"
        }
        require(distanceScaleKm.isFinite() && distanceScaleKm > 0.0) {
            "distanceScaleKm must be > 0.0, got $distanceScaleKm"
        }
    }

    fun normalizedWeights(): Map<DimensionId, Double> {
        val total = dimensionSpecs.sumOf { it.weight }
        return dimensionSpecs.associate { it.id to (it.weight / total) }
    }

    companion object {
        fun defaultDimensions(): List<DimensionSpec> = listOf(
            DimensionSpec(DimensionId.FAITH_ALIGN, "Worldview & Tradition", 0.30),
            DimensionSpec(DimensionId.PRACTICE_LIFESTYLE, "Practice & Daily Rhythm", 0.20),
            DimensionSpec(DimensionId.SHARED_INTERESTS, "Shared Values & Interests", 0.20),
            DimensionSpec(DimensionId.GEOGRAPHIC_PROXIMITY, "Geographic Proximity", 0.12),
            DimensionSpec(DimensionId.LIFE_CHAPTER, "Life Chapter", 0.10),
            DimensionSpec(DimensionId.BACKGROUND_DEPTH, "Background & Profile Depth", 0.08)
        )
    }
}

/**
 * Immutable point-in-time participant snapshot used by eligibility, scoring,
 * and bipartite graph algorithms so external mutations never corrupt an active run.
 */
data class MatchingParticipant(
    val userId: String,
    val displayName: String,
    val age: Int,
    val gender: String,
    val interestedIn: List<String>,
    val maritalStatus: String,
    val faith: String,
    val faithBranch: String,
    val schoolOfThought: String,
    val practiceLevel: String,
    val dietaryLiving: String,
    val reflectionHabit: String,
    val lifestyleTags: Set<String>,
    val education: String,
    val occupation: String,
    val cityName: String,
    val neighborhoodName: String,
    val latitude: Double,
    val longitude: Double,
    val discoverable: Boolean,
    val idVerified: Boolean,
    val phoneVerified: Boolean,
    val isSynthetic: Boolean,
    val minAge: Int,
    val maxAge: Int,
    val maxDistanceKm: Int,
    val reachMode: String,
    val priorityOrder: String,
    val openToAllTraditions: Boolean,
    val acceptedTraditions: Set<String>,
    val acceptedBranches: Set<String>,
    val verifiedMembersOnly: Boolean,
    val discreetMode: Boolean,
    val sanctuaryBreak: Boolean,
    val blockedUids: Set<String>,
    val passedUids: Set<String>,
    val likedByUids: Set<String>,
    val acceptedLifeChapters: Set<String>
) {
    fun isGenuineVerifiedMember(): Boolean =
        !isSynthetic && (idVerified || phoneVerified)

    fun distanceKmTo(other: MatchingParticipant): Int =
        haversineKm(latitude, longitude, other.latitude, other.longitude)

    companion object {
        fun from(
            account: UserAccount,
            profile: DiscoveryProfile,
            isSynthetic: Boolean = profile.userId.startsWith("syn_"),
            likedByUids: Set<String> = emptySet(),
            acceptedLifeChapters: Set<String> = emptySet()
        ): MatchingParticipant = MatchingParticipant(
            userId = profile.userId.ifBlank { account.userId }.trim(),
            displayName = profile.displayName.trim(),
            age = profile.age.toInt(),
            gender = profile.gender.trim(),
            interestedIn = profile.interestedIn.map { it.trim() }.filter { it.isNotEmpty() }.toList(),
            maritalStatus = profile.maritalStatus.trim(),
            faith = profile.faith.trim(),
            faithBranch = profile.faithBranch.trim(),
            schoolOfThought = profile.schoolOfThought.trim(),
            practiceLevel = profile.practiceLevel.trim(),
            dietaryLiving = profile.dietaryLiving.trim(),
            reflectionHabit = profile.reflectionHabit.trim(),
            lifestyleTags = profile.lifestyleTags.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
            education = profile.education.trim(),
            occupation = profile.occupation.trim(),
            cityName = profile.cityName.ifBlank { account.cityName }.trim(),
            neighborhoodName = profile.neighborhoodName.ifBlank { account.neighborhoodName }.trim(),
            latitude = profile.latitude,
            longitude = profile.longitude,
            discoverable = profile.discoverable,
            idVerified = if (isSynthetic) false else profile.idVerified,
            phoneVerified = if (isSynthetic) false else profile.phoneVerified,
            isSynthetic = isSynthetic,
            minAge = account.minAge.toInt().coerceIn(18, 99),
            maxAge = account.maxAge.toInt().coerceIn(account.minAge.toInt().coerceIn(18, 99), 99),
            maxDistanceKm = account.maxDistanceKm.toInt().coerceAtLeast(1),
            reachMode = account.reachMode.trim().lowercase(),
            priorityOrder = account.priorityOrder.trim().lowercase(),
            openToAllTraditions = account.openToAllTraditions,
            acceptedTraditions = account.acceptedTraditions.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
            acceptedBranches = account.acceptedBranches.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
            verifiedMembersOnly = account.verifiedMembersOnly,
            discreetMode = account.discreetMode,
            sanctuaryBreak = account.sanctuaryBreak,
            blockedUids = account.blockedUids.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
            passedUids = account.passedUids.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
            likedByUids = likedByUids.toSet(),
            acceptedLifeChapters = acceptedLifeChapters.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )

        fun haversineKm(latA: Double, lonA: Double, latB: Double, lonB: Double): Int {
            val earthRadiusKm = 6371.0
            val dLat = Math.toRadians(latB - latA)
            val dLon = Math.toRadians(lonB - lonA)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(latA)) * cos(Math.toRadians(latB)) *
                sin(dLon / 2).pow(2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return (earthRadiusKm * c).toInt().coerceAtLeast(1)
        }
    }
}

enum class EligibilityFailureReason {
    INVALID_OR_NON_BINARY_GENDER,
    SAME_PARTITION_FORBIDDEN,
    SELF_MATCH,
    GENDER_PREFERENCE_MISMATCH,
    NOT_DISCOVERABLE,
    ACCOUNT_PAUSED,
    DISCREET_VISIBILITY_LOCKED,
    SAFETY_BLOCKED,
    USER_PASSED_OR_EXCLUDED,
    VERIFICATION_REQUIRED_REJECTS_SYNTHETIC_OR_UNVERIFIED,
    AGE_OUT_OF_RANGE,
    DISTANCE_EXCEEDED,
    TRADITION_FILTER_MISMATCH,
    BRANCH_FILTER_MISMATCH,
    LIFE_CHAPTER_DEALBREAKER
}

data class DirectionalEligibility(
    val eligible: Boolean,
    val failureReasons: List<EligibilityFailureReason>
)

data class MutualEligibilityResult(
    val eligible: Boolean,
    val manToWoman: DirectionalEligibility,
    val womanToMan: DirectionalEligibility,
    val combinedFailures: List<EligibilityFailureReason>
)

data class DirectionalScoreResult(
    val score: Double,
    val dimensionScores: Map<DimensionId, Double>,
    val reasons: List<String>,
    val completenessRatio: Double
)

data class ReciprocalScoreResult(
    val score: Double,
    val scorePercent: Int,
    val maleToFemaleScore: Double,
    val femaleToMaleScore: Double,
    val reasons: List<String>,
    val aggregationMode: ReciprocalAggregationMode,
    val scoringVersion: String
)

data class CompatibilityEdge(
    val manId: String,
    val womanId: String,
    val score: Double,
    val scorePercent: Int,
    val maleToFemaleScore: Double,
    val femaleToMaleScore: Double,
    val distanceKm: Int,
    val reasons: List<String>,
    val scoringVersion: String
)

data class PartitionResult(
    val men: List<MatchingParticipant>,
    val women: List<MatchingParticipant>,
    val excludedParticipants: Map<String, String>
)

data class BipartiteCompatibilityGraph(
    val men: List<MatchingParticipant>,
    val women: List<MatchingParticipant>,
    val edges: List<CompatibilityEdge>,
    val adjacencyByMan: Map<String, List<CompatibilityEdge>>,
    val adjacencyByWoman: Map<String, List<CompatibilityEdge>>,
    val rejectedPairsDiagnostics: Map<Pair<String, String>, List<EligibilityFailureReason>>,
    val excludedParticipants: Map<String, String>,
    val configuration: ScoringConfiguration
) {
    fun edgeBetween(manId: String, womanId: String): CompatibilityEdge? =
        adjacencyByMan[manId]?.firstOrNull { it.womanId == womanId }

    fun neighborsOfMan(manId: String): List<CompatibilityEdge> =
        adjacencyByMan[manId].orEmpty()

    fun neighborsOfWoman(womanId: String): List<CompatibilityEdge> =
        adjacencyByWoman[womanId].orEmpty()
}

data class RankedDiscoveryItem(
    val profile: DiscoveryProfile,
    val edgeScore: Double,
    val scorePercent: Int,
    val distanceKm: Int,
    val reasons: List<String>
)

data class PaginatedDiscoveryResult(
    val page: Int,
    val pageSize: Int,
    val totalEligibleCount: Int,
    val totalPages: Int,
    val items: List<RankedDiscoveryItem>
)

enum class MatchingAlgorithm {
    HOPCROFT_KARP_MAX_CARDINALITY,
    KUHN_MAX_CARDINALITY,
    MAX_WEIGHT_BIPARTITE,
    MAX_CARDINALITY_MAX_WEIGHT,
    GREEDY_BASELINE
}

data class HallFeasibilityReport(
    val hallSatisfied: Boolean,
    val maxMatchableMen: Int,
    val totalMenCount: Int,
    val blockingWitnessSetM: Set<String>,
    val blockingNeighborhoodW: Set<String>
)

data class MatchingDiagnostics(
    val algorithm: MatchingAlgorithm,
    val menCount: Int,
    val womenCount: Int,
    val eligibleEdgeCount: Int,
    val rejectedPairCount: Int,
    val excludedParticipantCount: Int,
    val augmentingPathsExplored: Int,
    val executionTimeNanos: Long
)

data class MatchingResult(
    val algorithm: MatchingAlgorithm,
    val matchedEdges: List<CompatibilityEdge>,
    val unmatchedMenIds: List<String>,
    val unmatchedWomenIds: List<String>,
    val totalMatchedPairs: Int,
    val cardinalityUtilizationRatio: Double,
    val totalCompatibilityScore: Double,
    val averageCompatibilityScore: Double,
    val hallReport: HallFeasibilityReport,
    val diagnostics: MatchingDiagnostics
)
