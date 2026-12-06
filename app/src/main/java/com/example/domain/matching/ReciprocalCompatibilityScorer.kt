package com.example.domain.matching

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ReciprocalCompatibilityAggregator {

    fun round2Unclamped(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return round(value * 100.0) / 100.0
    }

    fun round2(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return round(value.coerceIn(0.0, 100.0) * 100.0) / 100.0
    }

    fun aggregate(
        maleToFemaleScore: Double,
        femaleToMaleScore: Double,
        mode: ReciprocalAggregationMode,
        alpha: Double = 0.5
    ): Double {
        val m = if (maleToFemaleScore.isFinite()) maleToFemaleScore.coerceIn(0.0, 100.0) else 0.0
        val w = if (femaleToMaleScore.isFinite()) femaleToMaleScore.coerceIn(0.0, 100.0) else 0.0
        val raw = when (mode) {
            ReciprocalAggregationMode.GEOMETRIC_MEAN -> sqrt(m * w)
            ReciprocalAggregationMode.ARITHMETIC_MEAN -> (m + w) * 0.5
            ReciprocalAggregationMode.WEIGHTED_ARITHMETIC_MEAN -> {
                val clampedAlpha = alpha.coerceIn(0.0, 1.0)
                clampedAlpha * m + (1.0 - clampedAlpha) * w
            }
            ReciprocalAggregationMode.MINIMUM -> min(m, w)
        }
        return round2(raw)
    }
}

object ReciprocalCompatibilityScorer {

    private data class DimensionEvaluation(
        val id: DimensionId,
        val observed: Boolean,
        val rawScore: Double,
        val reason: String?
    )

    fun scoreDirection(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant,
        config: ScoringConfiguration = ScoringConfiguration()
    ): DirectionalScoreResult {
        val evaluations = config.dimensionSpecs.map { spec ->
            evaluateDimension(spec.id, seeker, candidate, config)
        }
        val weights = config.normalizedWeights()
        val dimensionScores = linkedMapOf<DimensionId, Double>()

        var weightedSum = 0.0
        var activeWeightSum = 0.0
        var observedWeightSum = 0.0

        for (eval in evaluations) {
            val weight = weights[eval.id] ?: 0.0
            if (eval.observed) {
                observedWeightSum += weight
            }
            val effectiveValue = if (eval.observed) {
                eval.rawScore.coerceIn(0.0, 1.0)
            } else {
                when (config.missingDataPolicy) {
                    MissingDataPolicy.NEUTRAL_CONFIDENCE -> 0.35
                    MissingDataPolicy.PENALTY -> 0.05
                    MissingDataPolicy.RENORMALIZE_CONFIDENCE -> Double.NaN
                }
            }

            if (!effectiveValue.isNaN()) {
                val clamped = effectiveValue.coerceIn(0.0, 1.0)
                dimensionScores[eval.id] = ReciprocalCompatibilityAggregator.round2(clamped * 100.0)
                weightedSum += weight * clamped
                activeWeightSum += weight
            } else {
                dimensionScores[eval.id] = 0.0
            }
        }

        val completenessRatio = observedWeightSum.coerceIn(0.0, 1.0)
        val rawNormalized = when (config.missingDataPolicy) {
            MissingDataPolicy.RENORMALIZE_CONFIDENCE -> {
                if (activeWeightSum <= 0.0) {
                    0.0
                } else {
                    val base = weightedSum / activeWeightSum
                    val confidenceScale = 0.70 + 0.30 * completenessRatio
                    base * confidenceScale
                }
            }
            MissingDataPolicy.NEUTRAL_CONFIDENCE,
            MissingDataPolicy.PENALTY -> {
                if (activeWeightSum <= 0.0) 0.0 else (weightedSum / activeWeightSum)
            }
        }

        val finalScore = ReciprocalCompatibilityAggregator.round2(rawNormalized * 100.0)
        val reasons = evaluations.mapNotNull { it.reason }.distinct().take(4)

        return DirectionalScoreResult(
            score = finalScore,
            dimensionScores = dimensionScores,
            reasons = reasons,
            completenessRatio = ReciprocalCompatibilityAggregator.round2(completenessRatio)
        )
    }

    fun scoreReciprocal(
        man: MatchingParticipant,
        woman: MatchingParticipant,
        config: ScoringConfiguration = ScoringConfiguration()
    ): ReciprocalScoreResult {
        val mToW = scoreDirection(man, woman, config)
        val wToM = scoreDirection(woman, man, config)
        val aggregated = ReciprocalCompatibilityAggregator.aggregate(
            maleToFemaleScore = mToW.score,
            femaleToMaleScore = wToM.score,
            mode = config.aggregationMode,
            alpha = config.asymmetricAlpha
        )
        val mergedReasons = (mToW.reasons + wToM.reasons).distinct().take(4)
        return ReciprocalScoreResult(
            score = aggregated,
            scorePercent = aggregated.roundToInt().coerceIn(0, 100),
            maleToFemaleScore = mToW.score,
            femaleToMaleScore = wToM.score,
            reasons = mergedReasons,
            aggregationMode = config.aggregationMode,
            scoringVersion = config.version
        )
    }

    private fun evaluateDimension(
        id: DimensionId,
        seeker: MatchingParticipant,
        candidate: MatchingParticipant,
        config: ScoringConfiguration
    ): DimensionEvaluation = when (id) {
        DimensionId.FAITH_ALIGN -> evaluateFaith(seeker, candidate)
        DimensionId.PRACTICE_LIFESTYLE -> evaluatePracticeLifestyle(seeker, candidate)
        DimensionId.SHARED_INTERESTS -> evaluateInterests(seeker, candidate)
        DimensionId.LIFE_CHAPTER -> evaluateLifeChapter(seeker, candidate)
        DimensionId.GEOGRAPHIC_PROXIMITY -> evaluateProximity(seeker, candidate, config.distanceScaleKm)
        DimensionId.BACKGROUND_DEPTH -> evaluateBackgroundDepth(seeker, candidate)
    }

    private fun evaluateFaith(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        if (seeker.faith.isBlank() || candidate.faith.isBlank()) {
            return DimensionEvaluation(DimensionId.FAITH_ALIGN, observed = false, rawScore = 0.0, reason = null)
        }
        val sameTradition = seeker.faith.equals(candidate.faith, ignoreCase = true)
        if (!sameTradition) {
            val base = if (seeker.openToAllTraditions) 0.35 else 0.12
            return DimensionEvaluation(
                DimensionId.FAITH_ALIGN,
                observed = true,
                rawScore = base,
                reason = if (seeker.openToAllTraditions) "${candidate.faith} perspective" else null
            )
        }
        val sameBranch = seeker.faithBranch.isNotBlank() &&
            candidate.faithBranch.isNotBlank() &&
            seeker.faithBranch.equals(candidate.faithBranch, ignoreCase = true)
        val sameSchool = seeker.schoolOfThought.isNotBlank() &&
            candidate.schoolOfThought.isNotBlank() &&
            seeker.schoolOfThought.equals(candidate.schoolOfThought, ignoreCase = true)
        val score = when {
            sameBranch && sameSchool -> 1.0
            sameBranch -> 0.86
            else -> 0.68
        }
        val label = if (sameBranch && candidate.faithBranch.isNotBlank()) {
            "Shared ${candidate.faith} • ${candidate.faithBranch}"
        } else {
            "Shared ${candidate.faith} worldview"
        }
        return DimensionEvaluation(DimensionId.FAITH_ALIGN, observed = true, rawScore = score, reason = label)
    }

    private fun evaluatePracticeLifestyle(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        var components = 0
        var sum = 0.0
        var highlight: String? = null

        if (seeker.practiceLevel.isNotBlank() && candidate.practiceLevel.isNotBlank()) {
            components++
            val exact = seeker.practiceLevel.equals(candidate.practiceLevel, ignoreCase = true)
            sum += if (exact) 1.0 else tokenOverlap(seeker.practiceLevel, candidate.practiceLevel).coerceAtLeast(0.25)
            if (exact) highlight = candidate.practiceLevel
        }
        if (seeker.dietaryLiving.isNotBlank() && candidate.dietaryLiving.isNotBlank()) {
            components++
            val exact = seeker.dietaryLiving.equals(candidate.dietaryLiving, ignoreCase = true)
            sum += if (exact) 1.0 else tokenOverlap(seeker.dietaryLiving, candidate.dietaryLiving).coerceAtLeast(0.20)
        }
        if (seeker.reflectionHabit.isNotBlank() && candidate.reflectionHabit.isNotBlank()) {
            components++
            val exact = seeker.reflectionHabit.equals(candidate.reflectionHabit, ignoreCase = true)
            sum += if (exact) 1.0 else tokenOverlap(seeker.reflectionHabit, candidate.reflectionHabit).coerceAtLeast(0.25)
        }

        if (components == 0) {
            return DimensionEvaluation(DimensionId.PRACTICE_LIFESTYLE, observed = false, rawScore = 0.0, reason = null)
        }
        return DimensionEvaluation(
            DimensionId.PRACTICE_LIFESTYLE,
            observed = true,
            rawScore = (sum / components).coerceIn(0.0, 1.0),
            reason = highlight
        )
    }

    private fun evaluateInterests(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        val seekerTags = seeker.lifestyleTags.map { it.lowercase() }.toSet()
        val candidateTags = candidate.lifestyleTags.map { it.lowercase() }.toSet()
        if (seekerTags.isEmpty() || candidateTags.isEmpty()) {
            return DimensionEvaluation(DimensionId.SHARED_INTERESTS, observed = false, rawScore = 0.0, reason = null)
        }
        val intersection = seekerTags.intersect(candidateTags)
        val union = seekerTags.union(candidateTags)
        val jaccard = if (union.isEmpty()) 0.0 else intersection.size.toDouble() / union.size.toDouble()
        // Directional recall from seeker's own interest set creates genuine directional asymmetry.
        val directionalRecall = intersection.size.toDouble() / seekerTags.size.toDouble()
        val score = (0.55 * jaccard + 0.45 * directionalRecall).coerceIn(0.0, 1.0)

        val firstLabel = if (intersection.isNotEmpty()) {
            candidate.lifestyleTags.firstOrNull { it.lowercase() in intersection }
        } else null
        return DimensionEvaluation(
            DimensionId.SHARED_INTERESTS,
            observed = true,
            rawScore = score,
            reason = firstLabel?.let { "Both value $it" }
        )
    }

    private fun evaluateLifeChapter(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        if (seeker.maritalStatus.isBlank() || candidate.maritalStatus.isBlank()) {
            return DimensionEvaluation(DimensionId.LIFE_CHAPTER, observed = false, rawScore = 0.0, reason = null)
        }
        val exact = seeker.maritalStatus.equals(candidate.maritalStatus, ignoreCase = true)
        return DimensionEvaluation(
            DimensionId.LIFE_CHAPTER,
            observed = true,
            rawScore = if (exact) 1.0 else 0.45,
            reason = null
        )
    }

    private fun evaluateProximity(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant,
        distanceScaleKm: Double
    ): DimensionEvaluation {
        val distKm = seeker.distanceKmTo(candidate)
        val decay = exp(-distKm.toDouble() / distanceScaleKm).coerceIn(0.0, 1.0)
        val reason = if (distKm <= 20) {
            "Nearby in ${candidate.neighborhoodName.ifBlank { candidate.cityName }}"
        } else null
        return DimensionEvaluation(
            DimensionId.GEOGRAPHIC_PROXIMITY,
            observed = true,
            rawScore = decay,
            reason = reason
        )
    }

    private fun evaluateBackgroundDepth(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        val candidateSignals = listOf(candidate.education, candidate.occupation).count { it.isNotBlank() }
        val seekerSignals = listOf(seeker.education, seeker.occupation).count { it.isNotBlank() }
        if (candidateSignals == 0 && seekerSignals == 0) {
            return DimensionEvaluation(DimensionId.BACKGROUND_DEPTH, observed = false, rawScore = 0.0, reason = null)
        }
        var score = (candidateSignals / 2.0) * 0.55 + (seekerSignals / 2.0) * 0.25
        if (seeker.education.isNotBlank() && candidate.education.isNotBlank()) {
            score += 0.15 * tokenOverlap(seeker.education, candidate.education).coerceAtLeast(0.35)
        }
        val verifiedReason = if (candidate.isGenuineVerifiedMember()) {
            score += 0.10
            "Identity Verified"
        } else null
        return DimensionEvaluation(
            DimensionId.BACKGROUND_DEPTH,
            observed = true,
            rawScore = score.coerceIn(0.0, 1.0),
            reason = verifiedReason
        )
    }

    private fun tokenOverlap(a: String, b: String): Double {
        val tokensA = a.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        val tokensB = b.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0
        val inter = tokensA.intersect(tokensB).size.toDouble()
        val union = max(1, tokensA.union(tokensB).size).toDouble()
        return (inter / union).coerceIn(0.0, 1.0)
    }
}
