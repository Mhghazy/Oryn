package com.example.domain.matching

import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.matching.ontology.ConceptCategory
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.matching.semantic.CommitmentPolarity
import com.example.domain.matching.semantic.MultilingualNormalizer
import com.example.domain.matching.semantic.SemanticEmbeddingMatcher
import com.example.domain.model.DatingPreferences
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

    private data class FaithBreakdown(
        val combinedScore: Double?,
        val religionScore: Int,
        val branchScore: Int,
        val schoolScore: Int,
        val reason: String?
    )

    fun scoreDirection(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant,
        config: ScoringConfiguration = ScoringConfiguration(),
        ontology: ReligiousOntologyRegistry = ReligiousOntologyRegistry.defaultRegistry,
        semanticMatcher: SemanticEmbeddingMatcher = SemanticEmbeddingMatcher.defaultMatcher
    ): DirectionalScoreResult {
        val faithBreakdown = computeFaithBreakdown(seeker, candidate, ontology)
        val beliefEval = evaluateBeliefs(seeker, candidate, ontology)
        val practiceEval = evaluatePracticeLifestyle(seeker, candidate, ontology)
        val semanticEval = evaluateSemanticIdentity(seeker, candidate, semanticMatcher)
        val familyEval = evaluateFamilyExpectations(seeker, candidate)
        val goalsEval = evaluateRelationshipGoals(seeker, candidate)
        val nationalityEval = evaluateNationalityFit(seeker, candidate)
        val geoHierarchyEval = evaluateGeoHierarchy(seeker, candidate)
        val languageEval = evaluateLanguageFit(seeker, candidate)

        val evaluations = config.dimensionSpecs.map { spec ->
            when (spec.id) {
                DimensionId.FAITH_ALIGN -> DimensionEvaluation(
                    id = DimensionId.FAITH_ALIGN,
                    observed = faithBreakdown.combinedScore != null,
                    rawScore = faithBreakdown.combinedScore ?: 0.0,
                    reason = faithBreakdown.reason
                )
                DimensionId.BELIEFS_VALUES -> beliefEval
                DimensionId.PRACTICE_LIFESTYLE -> practiceEval
                DimensionId.SHARED_INTERESTS -> evaluateInterests(seeker, candidate)
                DimensionId.SEMANTIC_IDENTITY -> semanticEval
                DimensionId.LIFE_CHAPTER -> evaluateLifeChapter(seeker, candidate)
                DimensionId.GEOGRAPHIC_PROXIMITY -> evaluateProximity(seeker, candidate, config.distanceScaleKm)
                DimensionId.BACKGROUND_DEPTH -> evaluateBackgroundDepth(seeker, candidate)
                DimensionId.FAMILY_EXPECTATIONS -> familyEval
                DimensionId.RELATIONSHIP_GOALS -> goalsEval
                DimensionId.NATIONALITY_FIT -> nationalityEval
                DimensionId.GEO_HIERARCHY -> geoHierarchyEval
                DimensionId.LANGUAGE_FIT -> languageEval
            }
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

        val avgCompleteness = ((seeker.profileCompletenessRatio() + candidate.profileCompletenessRatio()) * 50.0)
            .roundToInt()
            .coerceIn(0, 100)

        return DirectionalScoreResult(
            score = finalScore,
            dimensionScores = dimensionScores,
            reasons = reasons,
            completenessRatio = ReciprocalCompatibilityAggregator.round2(completenessRatio),
            religionScore = faithBreakdown.religionScore,
            branchScore = faithBreakdown.branchScore,
            schoolScore = faithBreakdown.schoolScore,
            beliefScore = if (beliefEval.observed) (beliefEval.rawScore * 100.0).roundToInt().coerceIn(0, 100) else 0,
            practiceScore = if (practiceEval.observed) (practiceEval.rawScore * 100.0).roundToInt().coerceIn(0, 100) else 0,
            familyExpectationScore = if (familyEval.observed) (familyEval.rawScore * 100.0).roundToInt().coerceIn(0, 100) else 0,
            relationshipGoalScore = if (goalsEval.observed) (goalsEval.rawScore * 100.0).roundToInt().coerceIn(0, 100) else 0,
            semanticSimilarityScore = if (semanticEval.observed) (semanticEval.rawScore * 100.0).roundToInt().coerceIn(0, 100) else 0,
            nationalityScore = if (nationalityEval.observed) (nationalityEval.rawScore * 100.0).roundToInt().coerceIn(0, 100) else 0,
            geoHierarchyScore = if (geoHierarchyEval.observed) (geoHierarchyEval.rawScore * 100.0).roundToInt().coerceIn(0, 100) else 0,
            languageScore = if (languageEval.observed) (languageEval.rawScore * 100.0).roundToInt().coerceIn(0, 100) else 0,
            dataCompletenessScore = avgCompleteness
        )
    }

    fun scoreReciprocal(
        man: MatchingParticipant,
        woman: MatchingParticipant,
        config: ScoringConfiguration = ScoringConfiguration(),
        ontology: ReligiousOntologyRegistry = ReligiousOntologyRegistry.defaultRegistry,
        semanticMatcher: SemanticEmbeddingMatcher = SemanticEmbeddingMatcher.defaultMatcher,
        cache: PairwiseScoreCache? = PairwiseScoreCache.shared
    ): ReciprocalScoreResult {
        val manHash = participantScoreSignature(man)
        val womanHash = participantScoreSignature(woman)
        val configHash = config.hashCode()
        val ontoVersion = ontology.version

        if (cache != null) {
            cache.get(man.userId, woman.userId, manHash, womanHash, configHash, ontoVersion)?.let {
                return it
            }
        }

        val mToW = scoreDirection(man, woman, config, ontology, semanticMatcher)
        val wToM = scoreDirection(woman, man, config, ontology, semanticMatcher)
        val aggregated = ReciprocalCompatibilityAggregator.aggregate(
            maleToFemaleScore = mToW.score,
            femaleToMaleScore = wToM.score,
            mode = config.aggregationMode,
            alpha = config.asymmetricAlpha
        )
        val mergedReasons = (mToW.reasons + wToM.reasons).distinct().take(4)

        val avgDimensions = linkedMapOf<DimensionId, Double>()
        for (spec in config.dimensionSpecs) {
            val s1 = mToW.dimensionScores[spec.id] ?: 0.0
            val s2 = wToM.dimensionScores[spec.id] ?: 0.0
            avgDimensions[spec.id] = ReciprocalCompatibilityAggregator.round2((s1 + s2) * 0.5)
        }

        val relAvg = ((mToW.religionScore + wToM.religionScore) / 2.0).roundToInt().coerceIn(0, 100)
        val brAvg = ((mToW.branchScore + wToM.branchScore) / 2.0).roundToInt().coerceIn(0, 100)
        val schAvg = ((mToW.schoolScore + wToM.schoolScore) / 2.0).roundToInt().coerceIn(0, 100)
        val belAvg = ((mToW.beliefScore + wToM.beliefScore) / 2.0).roundToInt().coerceIn(0, 100)
        val pracAvg = ((mToW.practiceScore + wToM.practiceScore) / 2.0).roundToInt().coerceIn(0, 100)
        val famAvg = ((mToW.familyExpectationScore + wToM.familyExpectationScore) / 2.0).roundToInt().coerceIn(0, 100)
        val goalAvg = ((mToW.relationshipGoalScore + wToM.relationshipGoalScore) / 2.0).roundToInt().coerceIn(0, 100)
        val semAvg = ((mToW.semanticSimilarityScore + wToM.semanticSimilarityScore) / 2.0).roundToInt().coerceIn(0, 100)
        val natAvg = ((mToW.nationalityScore + wToM.nationalityScore) / 2.0).roundToInt().coerceIn(0, 100)
        val geoAvg = ((mToW.geoHierarchyScore + wToM.geoHierarchyScore) / 2.0).roundToInt().coerceIn(0, 100)
        val langAvg = ((mToW.languageScore + wToM.languageScore) / 2.0).roundToInt().coerceIn(0, 100)
        val compAvg = ((mToW.dataCompletenessScore + wToM.dataCompletenessScore) / 2.0).roundToInt().coerceIn(0, 100)

        val explanation = buildGroundedExplanation(
            man = man,
            woman = woman,
            religionScore = relAvg,
            branchScore = brAvg,
            schoolScore = schAvg,
            practiceScore = pracAvg,
            semanticScore = semAvg,
            completenessScore = compAvg,
            reasons = mergedReasons,
            ontology = ontology,
            semanticMatcher = semanticMatcher
        )

        val result = ReciprocalScoreResult(
            score = aggregated,
            scorePercent = aggregated.roundToInt().coerceIn(0, 100),
            maleToFemaleScore = mToW.score,
            femaleToMaleScore = wToM.score,
            reasons = mergedReasons,
            aggregationMode = config.aggregationMode,
            scoringVersion = config.version,
            religionScore = relAvg,
            branchScore = brAvg,
            schoolScore = schAvg,
            beliefScore = belAvg,
            practiceScore = pracAvg,
            familyExpectationScore = famAvg,
            relationshipGoalScore = goalAvg,
            semanticSimilarityScore = semAvg,
            nationalityScore = natAvg,
            geoHierarchyScore = geoAvg,
            languageScore = langAvg,
            dataCompletenessScore = compAvg,
            ontologyVersion = ontoVersion,
            explanationText = explanation,
            dimensionBreakdown = avgDimensions
        )

        cache?.put(man.userId, woman.userId, manHash, womanHash, configHash, ontoVersion, result)
        return result
    }

    private fun computeFaithBreakdown(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant,
        ontology: ReligiousOntologyRegistry
    ): FaithBreakdown {
        val seekerRelId = seeker.resolvedReligionConceptId(ontology)
        val candRelId = candidate.resolvedReligionConceptId(ontology)
        val allowPartial = seeker.allowPartialReligiousHierarchyMatch

        val relGraph = ontology.relationshipScore(seekerRelId, candRelId, allowPartialHierarchy = allowPartial)
        if (relGraph == null && (seeker.faith.isBlank() || candidate.faith.isBlank())) {
            return FaithBreakdown(null, 0, 0, 0, null)
        }

        val sameRelCanonical = !seekerRelId.isNullOrBlank() && seekerRelId == candRelId
        val relScore = when {
            relGraph != null -> relGraph
            seeker.faith.equals(candidate.faith, ignoreCase = true) -> 1.0
            else -> if (allowPartial) 0.24 else 0.0
        }
        val effectiveRelScore = if (!sameRelCanonical && seeker.openToAllTraditions && allowPartial && relScore < 0.45) {
            (relScore + 0.08).coerceAtMost(0.45)
        } else {
            relScore
        }

        val seekerBrId = seeker.resolvedBranchConceptId(ontology)
        val candBrId = candidate.resolvedBranchConceptId(ontology)
        val brGraph = ontology.relationshipScore(seekerBrId, candBrId, allowPartialHierarchy = allowPartial)

        val seekerSchId = seeker.resolvedSchoolConceptId(ontology)
        val candSchId = candidate.resolvedSchoolConceptId(ontology)
        var schGraph = ontology.relationshipScore(seekerSchId, candSchId, allowPartialHierarchy = allowPartial)
        if (schGraph != null && schGraph < 1.0) {
            if (seekerSchId != null && seekerSchId in candidate.secondarySchoolIds ||
                candSchId != null && candSchId in seeker.secondarySchoolIds
            ) {
                schGraph = max(schGraph, 0.90)
            }
        }

        val weightedParts = mutableListOf<Pair<Double, Double>>()
        weightedParts += effectiveRelScore to 0.48
        if (brGraph != null) weightedParts += brGraph to 0.32
        if (schGraph != null) weightedParts += schGraph to 0.20

        val totalW = weightedParts.sumOf { it.second }
        val combined = if (totalW <= 0.0) null else (weightedParts.sumOf { it.first * it.second } / totalW).coerceIn(0.0, 1.0)

        val relPct = (effectiveRelScore * 100.0).roundToInt().coerceIn(0, 100)
        val brPct = ((brGraph ?: (if (sameRelCanonical && allowPartial) 0.5 else effectiveRelScore)) * 100.0).roundToInt().coerceIn(0, 100)
        val schPct = ((schGraph ?: (brGraph ?: effectiveRelScore)) * 100.0).roundToInt().coerceIn(0, 100)

        val candRelLabel = candRelId?.let { ontology.getConcept(it)?.canonicalLabel } ?: candidate.faith
        val candBrLabel = candBrId?.let { ontology.getConcept(it)?.canonicalLabel } ?: candidate.faithBranch
        val candSchLabel = candSchId?.let { ontology.getConcept(it)?.canonicalLabel } ?: candidate.schoolOfThought

        val reason = when {
            sameRelCanonical && !seekerBrId.isNullOrBlank() && seekerBrId == candBrId &&
                !seekerSchId.isNullOrBlank() && seekerSchId == candSchId ->
                "Shared $candRelLabel • $candBrLabel • $candSchLabel"
            sameRelCanonical && !seekerBrId.isNullOrBlank() && seekerBrId == candBrId ->
                "Shared $candRelLabel • $candBrLabel"
            sameRelCanonical ->
                "Shared $candRelLabel faith"
            effectiveRelScore >= 0.40 && seeker.openToAllTraditions ->
                "$candRelLabel background"
            else -> null
        }

        return FaithBreakdown(
            combinedScore = combined,
            religionScore = relPct,
            branchScore = brPct,
            schoolScore = schPct,
            reason = reason
        )
    }

    private fun evaluateNationalityFit(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        val targetPool = seeker.preferredNationalities.ifEmpty { seeker.nationalities }
        if (targetPool.isEmpty() || candidate.nationalities.isEmpty()) {
            return DimensionEvaluation(DimensionId.NATIONALITY_FIT, observed = false, rawScore = 0.0, reason = null)
        }
        val candResolved = candidate.nationalities.map { OrynCountriesCatalog.findByIsoOrName(it)?.iso3 ?: it.uppercase() }.toSet()
        val targetResolved = targetPool.map { OrynCountriesCatalog.findByIsoOrName(it)?.iso3 ?: it.uppercase() }.toSet()
        val inter = candResolved.intersect(targetResolved)
        val score = when {
            inter.isNotEmpty() -> {
                val coverage = inter.size.toDouble() / min(candResolved.size, targetResolved.size).coerceAtLeast(1).toDouble()
                (0.85 + 0.15 * coverage).coerceIn(0.0, 1.0)
            }
            else -> {
                // Shared region bonus if nationalities share a cultural/geographic region
                val candRegions = candResolved.mapNotNull { OrynCountriesCatalog.findByIsoOrName(it)?.region }.toSet()
                val targetRegions = targetResolved.mapNotNull { OrynCountriesCatalog.findByIsoOrName(it)?.region }.toSet()
                if (candRegions.intersect(targetRegions).isNotEmpty()) 0.48 else 0.18
            }
        }
        val firstShared = inter.firstOrNull()?.let { iso ->
            OrynCountriesCatalog.findByIsoOrName(iso)?.name ?: iso
        }
        return DimensionEvaluation(
            id = DimensionId.NATIONALITY_FIT,
            observed = true,
            rawScore = score,
            reason = firstShared?.let { "$it nationality fit" }
        )
    }

    private fun evaluateGeoHierarchy(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        var components = 0
        var sum = 0.0
        var reason: String? = null

        val resTargets = seeker.preferredResidenceLocations.filter { it.hasAny() }
        if (resTargets.isNotEmpty() && candidate.residenceGeo.hasAny()) {
            components++
            val bestRes = resTargets.maxOf { q -> candidate.residenceGeo.hierarchicalProximityScore(q) }
            sum += bestRes
            if (bestRes >= 0.85) {
                reason = "Resides in ${candidate.residenceGeo.city.ifBlank { candidate.residenceGeo.summaryLabel() }}"
            }
        } else if (seeker.residenceGeo.hasAny() && candidate.residenceGeo.hasAny()) {
            components++
            val prox = seeker.residenceGeo.hierarchicalProximityScore(candidate.residenceGeo)
            sum += prox
            if (prox >= 0.85) {
                reason = "Nearby in ${candidate.residenceGeo.city.ifBlank { candidate.residenceGeo.resolvedCountryName() }}"
            }
        }

        val origTargets = seeker.preferredOriginLocations.filter { it.hasAny() }
        if (origTargets.isNotEmpty() && candidate.originGeo.hasAny()) {
            components++
            sum += origTargets.maxOf { q -> candidate.originGeo.hierarchicalProximityScore(q) }
        } else if (seeker.originGeo.hasAny() && candidate.originGeo.hasAny()) {
            components++
            sum += seeker.originGeo.hierarchicalProximityScore(candidate.originGeo)
        }

        val compoundRules = seeker.preferredCompoundGeoQueries.filter {
            it.nationalities.isNotEmpty() || it.targetLocations.any { l -> l.hasAny() }
        }
        if (compoundRules.isNotEmpty()) {
            components++
            val hit = compoundRules.any { MutualEligibilityEvaluator.matchesCompoundRuleFailClosed(candidate, it) }
            sum += if (hit) 1.0 else 0.15
        }

        if (components == 0) {
            return DimensionEvaluation(DimensionId.GEO_HIERARCHY, observed = false, rawScore = 0.0, reason = null)
        }
        return DimensionEvaluation(
            id = DimensionId.GEO_HIERARCHY,
            observed = true,
            rawScore = (sum / components).coerceIn(0.0, 1.0),
            reason = reason
        )
    }

    private fun evaluateLanguageFit(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        val candLangs = candidate.allLanguages().map { MultilingualNormalizer.normalize(it) }.filter { it.isNotEmpty() }.toSet()
        val seekerLangs = (seeker.allLanguages() + seeker.acceptedLanguages)
            .map { MultilingualNormalizer.normalize(it) }.filter { it.isNotEmpty() }.toSet()
        if (candLangs.isEmpty() || seekerLangs.isEmpty()) {
            return DimensionEvaluation(DimensionId.LANGUAGE_FIT, observed = false, rawScore = 0.0, reason = null)
        }
        val inter = candLangs.intersect(seekerLangs)
        var score = if (inter.isEmpty()) {
            0.12
        } else {
            val union = candLangs.union(seekerLangs)
            val base = 0.70 + 0.30 * (inter.size.toDouble() / union.size.coerceAtLeast(1).toDouble())
            base
        }
        if (seeker.nativeLanguage.isNotBlank() && candidate.nativeLanguage.isNotBlank() &&
            MultilingualNormalizer.normalize(seeker.nativeLanguage) == MultilingualNormalizer.normalize(candidate.nativeLanguage)
        ) {
            score = max(score, 0.96)
        }
        val sharedDisplay = candidate.allLanguages().firstOrNull { MultilingualNormalizer.normalize(it) in inter }
        return DimensionEvaluation(
            id = DimensionId.LANGUAGE_FIT,
            observed = true,
            rawScore = score.coerceIn(0.0, 1.0),
            reason = sharedDisplay?.let { "Shared $it" }
        )
    }

    private fun evaluateBeliefs(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant,
        ontology: ReligiousOntologyRegistry
    ): DimensionEvaluation {
        if (seeker.beliefs.isEmpty() || candidate.beliefs.isEmpty()) {
            return DimensionEvaluation(DimensionId.BELIEFS_VALUES, observed = false, rawScore = 0.0, reason = null)
        }
        val idsA = seeker.beliefs.map {
            ontology.resolve(it, ConceptCategory.BELIEF).resolvedConceptId ?: MultilingualNormalizer.normalize(it)
        }.toSet()
        val idsB = candidate.beliefs.map {
            ontology.resolve(it, ConceptCategory.BELIEF).resolvedConceptId ?: MultilingualNormalizer.normalize(it)
        }.toSet()

        val inter = idsA.intersect(idsB)
        val union = idsA.union(idsB)
        val jaccard = if (union.isEmpty()) 0.0 else inter.size.toDouble() / union.size.toDouble()
        val recall = inter.size.toDouble() / idsA.size.coerceAtLeast(1).toDouble()
        val score = (0.50 * jaccard + 0.50 * recall).coerceIn(0.0, 1.0)
        val sharedLabel = inter.firstOrNull()?.let { id ->
            ontology.getConcept(id)?.canonicalLabel ?: seeker.beliefs.firstOrNull {
                MultilingualNormalizer.normalize(it) == id
            }
        }
        return DimensionEvaluation(
            id = DimensionId.BELIEFS_VALUES,
            observed = true,
            rawScore = score,
            reason = sharedLabel?.let { "Shared belief: $it" }
        )
    }

    private fun evaluatePracticeLifestyle(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant,
        ontology: ReligiousOntologyRegistry
    ): DimensionEvaluation {
        var components = 0
        var sum = 0.0
        var highlight: String? = null

        if (seeker.practiceLevel.isNotBlank() && candidate.practiceLevel.isNotBlank()) {
            components++
            val exact = seeker.practiceLevel.equals(candidate.practiceLevel, ignoreCase = true)
            val polA = MultilingualNormalizer.analyzeCommitmentPolarity(seeker.practiceLevel)
            val polB = MultilingualNormalizer.analyzeCommitmentPolarity(candidate.practiceLevel)
            val conflict = (polA.overallPolarity == CommitmentPolarity.AFFIRMED && polB.overallPolarity == CommitmentPolarity.NEGATED_OR_ABSTAIN) ||
                (polB.overallPolarity == CommitmentPolarity.AFFIRMED && polA.overallPolarity == CommitmentPolarity.NEGATED_OR_ABSTAIN)
            sum += when {
                exact -> 1.0
                conflict -> 0.10
                else -> tokenOverlap(seeker.practiceLevel, candidate.practiceLevel).coerceAtLeast(0.25)
            }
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
        if (seeker.religiousPractices.isNotEmpty() && candidate.religiousPractices.isNotEmpty()) {
            components++
            val pA = seeker.religiousPractices.map {
                ontology.resolve(it, ConceptCategory.PRACTICE).resolvedConceptId ?: MultilingualNormalizer.normalize(it)
            }.toSet()
            val pB = candidate.religiousPractices.map {
                ontology.resolve(it, ConceptCategory.PRACTICE).resolvedConceptId ?: MultilingualNormalizer.normalize(it)
            }.toSet()
            val union = pA.union(pB)
            val jaccard = if (union.isEmpty()) 0.0 else pA.intersect(pB).size.toDouble() / union.size.toDouble()
            sum += jaccard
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

    private fun evaluateSemanticIdentity(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant,
        semanticMatcher: SemanticEmbeddingMatcher
    ): DimensionEvaluation {
        val textA = seeker.semanticProfileText
        val textB = candidate.semanticProfileText
        if (MultilingualNormalizer.tokenize(textA).size < 2 || MultilingualNormalizer.tokenize(textB).size < 2) {
            return DimensionEvaluation(DimensionId.SEMANTIC_IDENTITY, observed = false, rawScore = 0.0, reason = null)
        }
        val sim = semanticMatcher.evaluateSemanticCompatibility(
            textA = textA,
            textB = textB,
            cachedVecA = seeker.cachedProfileEmbedding,
            cachedHashA = seeker.embeddingTextHash,
            cachedModelA = seeker.embeddingModelId,
            cachedVecB = candidate.cachedProfileEmbedding,
            cachedHashB = candidate.embeddingTextHash,
            cachedModelB = candidate.embeddingModelId
        )
        val reason = when {
            sim.polarityConflictDetected -> null
            sim.adjustedCompatibility >= 0.78 -> "Strong marriage & worldview resonance"
            else -> null
        }
        return DimensionEvaluation(
            id = DimensionId.SEMANTIC_IDENTITY,
            observed = true,
            rawScore = sim.adjustedCompatibility,
            reason = reason
        )
    }

    private fun evaluateInterests(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        val seekerTags = seeker.lifestyleTags.map { MultilingualNormalizer.normalize(it) }.filter { it.isNotEmpty() }.toSet()
        val candidateTags = candidate.lifestyleTags.map { MultilingualNormalizer.normalize(it) }.filter { it.isNotEmpty() }.toSet()
        if (seekerTags.isEmpty() || candidateTags.isEmpty()) {
            return DimensionEvaluation(DimensionId.SHARED_INTERESTS, observed = false, rawScore = 0.0, reason = null)
        }
        val intersection = seekerTags.intersect(candidateTags)
        val union = seekerTags.union(candidateTags)
        val jaccard = if (union.isEmpty()) 0.0 else intersection.size.toDouble() / union.size.toDouble()
        val directionalRecall = intersection.size.toDouble() / seekerTags.size.toDouble()
        val score = (0.55 * jaccard + 0.45 * directionalRecall).coerceIn(0.0, 1.0)

        val firstLabel = if (intersection.isNotEmpty()) {
            candidate.lifestyleTags.firstOrNull { MultilingualNormalizer.normalize(it) in intersection }
        } else null
        return DimensionEvaluation(
            DimensionId.SHARED_INTERESTS,
            observed = true,
            rawScore = score,
            reason = firstLabel?.let { "Both value $it" }
        )
    }

    private fun evaluateFamilyExpectations(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        var components = 0
        var sum = 0.0

        if (seeker.familyPlans.isNotBlank() && candidate.familyPlans.isNotBlank()) {
            components++
            val exact = seeker.familyPlans.equals(candidate.familyPlans, ignoreCase = true)
            sum += if (exact) 1.0 else tokenOverlap(seeker.familyPlans, candidate.familyPlans).coerceAtLeast(0.35)
        }
        if (seeker.familyExpectations.isNotEmpty() && candidate.familyExpectations.isNotEmpty()) {
            components++
            val fA = seeker.familyExpectations.map { MultilingualNormalizer.normalize(it) }.toSet()
            val fB = candidate.familyExpectations.map { MultilingualNormalizer.normalize(it) }.toSet()
            val union = fA.union(fB)
            sum += if (union.isEmpty()) 0.0 else fA.intersect(fB).size.toDouble() / union.size.toDouble()
        }
        val seekerHasChildren = seeker.resolvedChildrenYesNo()
        val candHasChildren = candidate.resolvedChildrenYesNo()
        if (candHasChildren == "Yes" && seeker.willingToMarryWithChildren.isNotBlank()) {
            components++
            sum += when (seeker.willingToMarryWithChildren.trim().lowercase()) {
                "yes", "open" -> 0.90
                else -> 0.15
            }
        } else if (seekerHasChildren == "Yes" && candidate.willingToMarryWithChildren.isNotBlank()) {
            components++
            sum += when (candidate.willingToMarryWithChildren.trim().lowercase()) {
                "yes", "open" -> 0.90
                else -> 0.15
            }
        }

        if (components == 0) {
            return DimensionEvaluation(DimensionId.FAMILY_EXPECTATIONS, observed = false, rawScore = 0.0, reason = null)
        }
        return DimensionEvaluation(
            id = DimensionId.FAMILY_EXPECTATIONS,
            observed = true,
            rawScore = (sum / components).coerceIn(0.0, 1.0),
            reason = if (sum / components >= 0.85) "Aligned family plans" else null
        )
    }

    private fun evaluateRelationshipGoals(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant
    ): DimensionEvaluation {
        val gA = seeker.marriageIntention.ifBlank { seeker.datingIntentions }
        val gB = candidate.marriageIntention.ifBlank { candidate.datingIntentions }
        if (gA.isBlank() || gB.isBlank()) {
            return DimensionEvaluation(DimensionId.RELATIONSHIP_GOALS, observed = false, rawScore = 0.0, reason = null)
        }
        val bothMarriage = DatingPreferences.isMarriageOnlyIntention(gA) && DatingPreferences.isMarriageOnlyIntention(gB)
        val exact = gA.equals(gB, ignoreCase = true)
        val sim = when {
            exact -> 1.0
            bothMarriage -> max(0.75, tokenOverlap(gA, gB))
            else -> tokenOverlap(gA, gB).coerceAtLeast(0.25)
        }
        return DimensionEvaluation(
            id = DimensionId.RELATIONSHIP_GOALS,
            observed = true,
            rawScore = sim,
            reason = if (exact) "Shared goal: $gB" else if (bothMarriage) gB else null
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
        var score = if (exact) 1.0 else 0.50
        val gA = seeker.marriageIntention.ifBlank { seeker.datingIntentions }
        val gB = candidate.marriageIntention.ifBlank { candidate.datingIntentions }
        if (gA.isNotBlank() && gB.isNotBlank()) {
            val goalScore = if (gA.equals(gB, ignoreCase = true)) 1.0 else tokenOverlap(gA, gB).coerceAtLeast(0.45)
            score = 0.60 * score + 0.40 * goalScore
        }
        return DimensionEvaluation(
            DimensionId.LIFE_CHAPTER,
            observed = true,
            rawScore = score.coerceIn(0.0, 1.0),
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

    private fun buildGroundedExplanation(
        man: MatchingParticipant,
        woman: MatchingParticipant,
        religionScore: Int,
        branchScore: Int,
        schoolScore: Int,
        practiceScore: Int,
        semanticScore: Int,
        completenessScore: Int,
        reasons: List<String>,
        ontology: ReligiousOntologyRegistry,
        semanticMatcher: SemanticEmbeddingMatcher
    ): String {
        val parts = mutableListOf<String>()
        val relA = man.resolvedReligionConceptId(ontology)?.let { ontology.getConcept(it)?.canonicalLabel } ?: man.faith
        val relB = woman.resolvedReligionConceptId(ontology)?.let { ontology.getConcept(it)?.canonicalLabel } ?: woman.faith
        if (relA.isNotBlank() && relB.isNotBlank()) {
            if (religionScore >= 90) {
                parts += "Aligned $relA tradition ($religionScore%)"
                if (branchScore >= 85 && woman.faithBranch.isNotBlank()) {
                    parts += "shared ${woman.faithBranch} branch ($branchScore%)"
                }
                if (schoolScore >= 80 && woman.schoolOfThought.isNotBlank() &&
                    !woman.schoolOfThought.equals("No particular school", ignoreCase = true)
                ) {
                    parts += "school harmony ($schoolScore%)"
                }
            } else {
                parts += "Cross-tradition pairing ($relA & $relB, $religionScore%)"
            }
        }
        val sem = semanticMatcher.evaluateSemanticCompatibility(man.semanticProfileText, woman.semanticProfileText)
        if (sem.polarityConflictDetected && !sem.polarityNote.isNullOrBlank()) {
            parts += sem.polarityNote
        } else if (semanticScore >= 70) {
            parts += "semantic worldview resonance ($semanticScore%)"
        }
        if (practiceScore >= 75) {
            parts += "aligned practice cadence ($practiceScore%)"
        }
        if (parts.isEmpty() && reasons.isNotEmpty()) {
            parts.addAll(reasons.take(2))
        }
        if (completenessScore < 55) {
            parts += "limited profile details ($completenessScore% data completeness)"
        }
        return parts.joinToString(" • ").ifBlank { "Balanced reciprocal marriage compatibility" }
    }

    private fun participantScoreSignature(p: MatchingParticipant): Int {
        var result = p.userId.hashCode()
        result = 31 * result + p.faith.hashCode()
        result = 31 * result + p.faithBranch.hashCode()
        result = 31 * result + p.schoolOfThought.hashCode()
        result = 31 * result + p.religionId.hashCode()
        result = 31 * result + p.branchId.hashCode()
        result = 31 * result + p.schoolId.hashCode()
        result = 31 * result + p.practiceLevel.hashCode()
        result = 31 * result + p.dietaryLiving.hashCode()
        result = 31 * result + p.reflectionHabit.hashCode()
        result = 31 * result + p.beliefs.hashCode()
        result = 31 * result + p.religiousPractices.hashCode()
        result = 31 * result + p.familyExpectations.hashCode()
        result = 31 * result + p.familyPlans.hashCode()
        result = 31 * result + p.marriageIntention.hashCode()
        result = 31 * result + p.hijabStatus.hashCode()
        result = 31 * result + (p.hasChildren?.hashCode() ?: 0)
        result = 31 * result + p.willingToMarryWithChildren.hashCode()
        result = 31 * result + p.nationalities.hashCode()
        result = 31 * result + p.originGeo.hashCode()
        result = 31 * result + p.residenceGeo.hashCode()
        result = 31 * result + p.nativeLanguage.hashCode()
        result = 31 * result + p.spokenLanguages.hashCode()
        result = 31 * result + p.preferredNationalities.hashCode()
        result = 31 * result + p.preferredOriginLocations.hashCode()
        result = 31 * result + p.preferredResidenceLocations.hashCode()
        result = 31 * result + p.preferredCompoundGeoQueries.hashCode()
        result = 31 * result + p.acceptedLanguages.hashCode()
        result = 31 * result + p.allowPartialReligiousHierarchyMatch.hashCode()
        result = 31 * result + p.lifestyleTags.hashCode()
        result = 31 * result + p.maritalStatus.hashCode()
        result = 31 * result + p.education.hashCode()
        result = 31 * result + p.occupation.hashCode()
        result = 31 * result + p.openToAllTraditions.hashCode()
        result = 31 * result + p.latitude.hashCode()
        result = 31 * result + p.longitude.hashCode()
        return result
    }

    private fun tokenOverlap(a: String, b: String): Double {
        val tokensA = MultilingualNormalizer.tokenizeNormalizedWithStems(a).filter { it.length >= 2 }.toSet()
        val tokensB = MultilingualNormalizer.tokenizeNormalizedWithStems(b).filter { it.length >= 2 }.toSet()
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0
        val inter = tokensA.intersect(tokensB).size.toDouble()
        val union = max(1, tokensA.union(tokensB).size).toDouble()
        return (inter / union).coerceIn(0.0, 1.0)
    }
}
