package com.example.domain.matching

import com.example.domain.catalog.CompoundGeoNationalityRule
import com.example.domain.catalog.GeoAddressTier
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.matching.ontology.ConceptCategory
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.matching.semantic.SemanticEmbeddingMatcher
import com.example.domain.model.DatingPreferences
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

enum class MutualMatchStatus(val badgeLabel: String) {
    ONE_WAY_ELIGIBLE("Eligible for You"),
    RECIPROCAL_COMPATIBLE("Reciprocal Fit"),
    MUTUAL_MATCH("Mutual Match")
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
    BACKGROUND_DEPTH,
    SEMANTIC_IDENTITY,
    BELIEFS_VALUES,
    FAMILY_EXPECTATIONS,
    RELATIONSHIP_GOALS,
    NATIONALITY_FIT,
    GEO_HIERARCHY,
    LANGUAGE_FIT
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
    val enforceLifeChapterDealbreaker: Boolean = false,
    val enforceDatingPreferenceDealbreakers: Boolean = true,
    val enforceRejectedReligiousFilters: Boolean = true,
    val enforceSameReligionBranchSchool: Boolean = true,
    val enforceRequiredBeliefsAndPractices: Boolean = true,
    val enforceMarriageIntentionConstraint: Boolean = true,
    val rejectNonMarriageIntentions: Boolean = true,
    val enforceHijabPreference: Boolean = true,
    val enforceNationalityAndGeoFilters: Boolean = true,
    val enforceLanguageFilters: Boolean = true,
    val enforceMaritalAndChildrenFilters: Boolean = true,
    val minCompletenessThreshold: Double = 0.0
)

data class ScoringConfiguration(
    val version: String = "oryn.marriage.v4",
    val dimensionSpecs: List<DimensionSpec> = defaultDimensions(),
    val aggregationMode: ReciprocalAggregationMode = ReciprocalAggregationMode.GEOMETRIC_MEAN,
    val asymmetricAlpha: Double = 0.5,
    val missingDataPolicy: MissingDataPolicy = MissingDataPolicy.NEUTRAL_CONFIDENCE,
    val distanceScaleKm: Double = 60.0,
    val eligibilityPolicy: EligibilityPolicy = EligibilityPolicy(),
    val ontologyVersion: String = ReligiousOntologyRegistry.defaultRegistry.version,
    val embeddingModelId: String = SemanticEmbeddingMatcher.defaultMatcher.provider.modelId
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

    fun withUserWeights(overrides: Map<String, Double>): ScoringConfiguration {
        if (overrides.isEmpty()) return this
        val mapped = dimensionSpecs.map { spec ->
            val override = overrides[spec.id.name] ?: overrides[spec.id.name.lowercase()]
            if (override != null && override.isFinite() && override >= 0.0) {
                spec.copy(weight = override)
            } else {
                spec
            }
        }
        val sum = mapped.sumOf { it.weight }
        return if (sum > 0.0) copy(dimensionSpecs = mapped) else this
    }

    companion object {
        fun defaultDimensions(): List<DimensionSpec> = listOf(
            DimensionSpec(DimensionId.FAITH_ALIGN, "Worldview & Tradition", 0.25),
            DimensionSpec(DimensionId.PRACTICE_LIFESTYLE, "Practice & Daily Rhythm", 0.16),
            DimensionSpec(DimensionId.RELATIONSHIP_GOALS, "Marriage Intention & Readiness", 0.10),
            DimensionSpec(DimensionId.FAMILY_EXPECTATIONS, "Family & Children Fit", 0.09),
            DimensionSpec(DimensionId.NATIONALITY_FIT, "Nationality Alignment", 0.08),
            DimensionSpec(DimensionId.GEO_HIERARCHY, "Origin & Residence Geo", 0.08),
            DimensionSpec(DimensionId.LANGUAGE_FIT, "Spoken Languages", 0.06),
            DimensionSpec(DimensionId.SEMANTIC_IDENTITY, "Multilingual Semantic Resonance", 0.08),
            DimensionSpec(DimensionId.SHARED_INTERESTS, "Shared Values & Interests", 0.05),
            DimensionSpec(DimensionId.GEOGRAPHIC_PROXIMITY, "Geographic Proximity", 0.03),
            DimensionSpec(DimensionId.LIFE_CHAPTER, "Marital Readiness", 0.01),
            DimensionSpec(DimensionId.BACKGROUND_DEPTH, "Background & Profile Depth", 0.01)
        )

        fun hybridReligiousFocus(): List<DimensionSpec> = listOf(
            DimensionSpec(DimensionId.FAITH_ALIGN, "Religion, Branch & School", 0.26),
            DimensionSpec(DimensionId.BELIEFS_VALUES, "Core Beliefs & Values", 0.14),
            DimensionSpec(DimensionId.PRACTICE_LIFESTYLE, "Religious Practice & Rhythm", 0.14),
            DimensionSpec(DimensionId.FAMILY_EXPECTATIONS, "Family Expectations", 0.12),
            DimensionSpec(DimensionId.RELATIONSHIP_GOALS, "Marriage & Relationship Goals", 0.10),
            DimensionSpec(DimensionId.NATIONALITY_FIT, "Nationality Fit", 0.07),
            DimensionSpec(DimensionId.GEO_HIERARCHY, "Hierarchical Geography", 0.07),
            DimensionSpec(DimensionId.LANGUAGE_FIT, "Language Fit", 0.04),
            DimensionSpec(DimensionId.SEMANTIC_IDENTITY, "Multilingual Semantic Resonance", 0.04),
            DimensionSpec(DimensionId.GEOGRAPHIC_PROXIMITY, "Geographic Proximity", 0.02)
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
    val acceptedLifeChapters: Set<String>,
    val heightCm: Int = 172,
    val datingPreferences: DatingPreferences = DatingPreferences(),
    val datingIntentions: String = "",
    val childrenStatus: String = "",
    val familyPlans: String = "",
    val drugs: String = "",
    val smoking: String = "",
    val marijuana: String = "",
    val drinking: String = "",
    val politics: String = "",
    val hijabStatus: String = OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED,
    val hasChildren: Boolean? = null,
    val childrenCount: Int = 0,
    val willingToMarryWithChildren: String = "",
    val nationalities: Set<String> = emptySet(),
    val heritage: String = "",
    val originGeo: GeoAddressTier = GeoAddressTier(),
    val residenceGeo: GeoAddressTier = GeoAddressTier(),
    val nativeLanguage: String = "",
    val spokenLanguages: Set<String> = emptySet(),
    val preferredHijabStatus: String = OrynFaithCatalog.PREFERRED_HIJAB_NO_PREFERENCE,
    val hijabMandatory: Boolean = false,
    val preferredNationalities: Set<String> = emptySet(),
    val nationalityMandatory: Boolean = false,
    val preferredOriginLocations: List<GeoAddressTier> = emptyList(),
    val originLocationMandatory: Boolean = false,
    val preferredResidenceLocations: List<GeoAddressTier> = emptyList(),
    val residenceLocationMandatory: Boolean = false,
    val preferredCompoundGeoQueries: List<CompoundGeoNationalityRule> = emptyList(),
    val compoundGeoMandatory: Boolean = false,
    val preferredMaritalStatuses: Set<String> = emptySet(),
    val maritalStatusMandatory: Boolean = false,
    val acceptedLanguages: Set<String> = emptySet(),
    val languageMandatory: Boolean = false,
    val marriageIntentionMandatory: Boolean = false,
    val childrenMandatory: Boolean = false,
    val allowPartialReligiousHierarchyMatch: Boolean = true,
    val religionId: String = "",
    val branchId: String = "",
    val schoolId: String = "",
    val secondarySchoolIds: Set<String> = emptySet(),
    val beliefs: Set<String> = emptySet(),
    val religiousPractices: Set<String> = emptySet(),
    val religiousImportance: String = "",
    val marriageIntention: String = "",
    val familyExpectations: Set<String> = emptySet(),
    val languagePreferences: Set<String> = emptySet(),
    val acceptedSchools: Set<String> = emptySet(),
    val rejectedTraditions: Set<String> = emptySet(),
    val rejectedBranches: Set<String> = emptySet(),
    val rejectedSchools: Set<String> = emptySet(),
    val requiredBeliefs: Set<String> = emptySet(),
    val requiredPractices: Set<String> = emptySet(),
    val acceptedMarriageIntentions: Set<String> = emptySet(),
    val requireSameReligion: Boolean = false,
    val requireSameBranch: Boolean = false,
    val requireSameSchool: Boolean = false,
    val acceptUnknownReligiousDetails: Boolean = false,
    val semanticProfileText: String = "",
    val cachedProfileEmbedding: List<Double> = emptyList(),
    val embeddingTextHash: String = "",
    val embeddingModelId: String = ""
) {
    fun isGenuineVerifiedMember(): Boolean =
        !isSynthetic && (idVerified || phoneVerified)

    fun distanceKmTo(other: MatchingParticipant): Int =
        haversineKm(latitude, longitude, other.latitude, other.longitude)

    fun resolvedReligionConceptId(ontology: ReligiousOntologyRegistry = ReligiousOntologyRegistry.defaultRegistry): String? {
        if (religionId.isNotBlank()) return religionId
        if (faith.isBlank()) return null
        return ontology.resolve(faith, expectedCategory = ConceptCategory.RELIGION).resolvedConceptId
    }

    fun resolvedBranchConceptId(ontology: ReligiousOntologyRegistry = ReligiousOntologyRegistry.defaultRegistry): String? {
        if (branchId.isNotBlank()) return branchId
        if (faithBranch.isBlank()) return null
        return ontology.resolve(
            faithBranch,
            expectedCategory = ConceptCategory.BRANCH,
            parentContextId = resolvedReligionConceptId(ontology)
        ).resolvedConceptId
    }

    fun resolvedSchoolConceptId(ontology: ReligiousOntologyRegistry = ReligiousOntologyRegistry.defaultRegistry): String? {
        if (schoolId.isNotBlank()) return schoolId
        if (schoolOfThought.isBlank()) return null
        val parentCtx = resolvedBranchConceptId(ontology) ?: resolvedReligionConceptId(ontology)
        return ontology.resolve(
            schoolOfThought,
            expectedCategory = ConceptCategory.SCHOOL,
            parentContextId = parentCtx
        ).resolvedConceptId
    }

    fun resolvedChildrenYesNo(): String = when (hasChildren) {
        true -> "Yes"
        false -> "No"
        null -> DatingPreferences.normalizeChildrenStatusLabel(childrenStatus)
    }

    fun allLanguages(): Set<String> =
        (listOf(nativeLanguage) + spokenLanguages + languagePreferences)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    fun profileCompletenessRatio(): Double {
        val signals = listOf(
            faith.isNotBlank(),
            faithBranch.isNotBlank(),
            schoolOfThought.isNotBlank(),
            practiceLevel.isNotBlank(),
            nationalities.isNotEmpty(),
            residenceGeo.hasAny(),
            maritalStatus.isNotBlank(),
            allLanguages().isNotEmpty(),
            beliefs.isNotEmpty() || religiousPractices.isNotEmpty() || reflectionHabit.isNotBlank(),
            marriageIntention.isNotBlank() || datingIntentions.isNotBlank() || familyPlans.isNotBlank()
        )
        return signals.count { it }.toDouble() / signals.size.toDouble()
    }

    companion object {
        fun buildSemanticText(
            faith: String,
            branch: String,
            school: String,
            practiceLevel: String,
            dietaryLiving: String,
            reflectionHabit: String,
            beliefs: Collection<String>,
            practices: Collection<String>,
            familyExpectations: Collection<String>,
            marriageIntention: String,
            datingIntentions: String,
            familyPlans: String,
            bio: String,
            promptAnswer: String
        ): String = listOf(
            faith, branch, school, practiceLevel, dietaryLiving, reflectionHabit,
            beliefs.joinToString(" "),
            practices.joinToString(" "),
            familyExpectations.joinToString(" "),
            marriageIntention, datingIntentions, familyPlans,
            bio, promptAnswer
        ).filter { it.isNotBlank() }.joinToString(" | ")

        fun from(
            account: UserAccount,
            profile: DiscoveryProfile,
            isSynthetic: Boolean = profile.isSynthetic || profile.userId.startsWith("syn_"),
            likedByUids: Set<String> = emptySet(),
            acceptedLifeChapters: Set<String> = emptySet(),
            ontology: ReligiousOntologyRegistry = ReligiousOntologyRegistry.defaultRegistry
        ): MatchingParticipant {
            val hierarchy = ontology.resolveWorldviewHierarchy(
                rawReligion = profile.faith,
                rawBranch = profile.faithBranch,
                rawSchool = profile.schoolOfThought
            )
            val resolvedRelId = profile.religionId.ifBlank { hierarchy.first.resolvedConceptId.orEmpty() }
            val resolvedBrId = profile.branchId.ifBlank { hierarchy.second.resolvedConceptId.orEmpty() }
            val resolvedSchId = profile.schoolId.ifBlank { hierarchy.third.resolvedConceptId.orEmpty() }
            val semanticText = buildSemanticText(
                faith = profile.faith,
                branch = profile.faithBranch,
                school = profile.schoolOfThought,
                practiceLevel = profile.practiceLevel,
                dietaryLiving = profile.dietaryLiving,
                reflectionHabit = profile.reflectionHabit,
                beliefs = profile.beliefs,
                practices = profile.religiousPractices,
                familyExpectations = profile.familyExpectations,
                marriageIntention = profile.marriageIntention,
                datingIntentions = profile.datingIntentions,
                familyPlans = profile.familyPlans,
                bio = profile.bio,
                promptAnswer = profile.promptAnswer
            )
            val resolvedNats = profile.resolvedNationalities()
                .map { it.trim().uppercase() }
                .filter { it.isNotEmpty() }
                .toSet()
            val resolvedLangs = profile.resolvedSpokenLanguages().toSet()
            val resolvedPrefs = if (account.datingPreferences.configuredCount() > 0) {
                account.datingPreferences
            } else {
                profile.datingPreferences
            }
            return MatchingParticipant(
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
                acceptedLifeChapters = acceptedLifeChapters.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                heightCm = profile.heightCm,
                datingPreferences = resolvedPrefs,
                datingIntentions = profile.datingIntentions.trim(),
                childrenStatus = profile.childrenStatus.trim(),
                familyPlans = profile.familyPlans.trim(),
                drugs = profile.drugs.trim(),
                smoking = profile.smoking.trim(),
                marijuana = profile.marijuana.trim(),
                drinking = profile.drinking.trim(),
                politics = profile.politics.trim(),
                hijabStatus = profile.hijabStatus.trim(),
                hasChildren = profile.hasChildren,
                childrenCount = profile.childrenCount,
                willingToMarryWithChildren = profile.willingToMarryWithChildren.trim(),
                nationalities = resolvedNats,
                heritage = profile.heritage.trim(),
                originGeo = profile.resolvedOriginGeo(),
                residenceGeo = profile.resolvedResidenceGeo(),
                nativeLanguage = profile.nativeLanguage.trim(),
                spokenLanguages = resolvedLangs,
                preferredHijabStatus = account.preferredHijabStatus.trim(),
                hijabMandatory = account.hijabMandatory || resolvedPrefs.preferredHijabStatus.dealbreaker,
                preferredNationalities = account.preferredNationalities.map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet(),
                nationalityMandatory = account.nationalityMandatory,
                preferredOriginLocations = account.preferredOriginLocations,
                originLocationMandatory = account.originLocationMandatory,
                preferredResidenceLocations = account.preferredResidenceLocations,
                residenceLocationMandatory = account.residenceLocationMandatory,
                preferredCompoundGeoQueries = account.preferredCompoundGeoQueries,
                compoundGeoMandatory = account.compoundGeoMandatory,
                preferredMaritalStatuses = (account.preferredMaritalStatuses + resolvedPrefs.maritalStatus.selectedValues)
                    .map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                maritalStatusMandatory = account.maritalStatusMandatory || resolvedPrefs.maritalStatus.dealbreaker,
                acceptedLanguages = account.acceptedLanguages.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                languageMandatory = account.languageMandatory,
                marriageIntentionMandatory = account.marriageIntentionMandatory,
                childrenMandatory = account.childrenMandatory ||
                    resolvedPrefs.children.dealbreaker ||
                    resolvedPrefs.willingToMarryWithChildren.dealbreaker,
                allowPartialReligiousHierarchyMatch = account.allowPartialReligiousHierarchyMatch,
                religionId = resolvedRelId,
                branchId = resolvedBrId,
                schoolId = resolvedSchId,
                secondarySchoolIds = profile.secondarySchoolIds.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                beliefs = profile.beliefs.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                religiousPractices = profile.religiousPractices.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                religiousImportance = profile.religiousImportance.trim(),
                marriageIntention = profile.marriageIntention.ifBlank { profile.datingIntentions }.trim(),
                familyExpectations = profile.familyExpectations.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                languagePreferences = profile.languagePreferences.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                acceptedSchools = account.acceptedSchools.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                rejectedTraditions = account.rejectedTraditions.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                rejectedBranches = account.rejectedBranches.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                rejectedSchools = account.rejectedSchools.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                requiredBeliefs = account.requiredBeliefs.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                requiredPractices = account.requiredPractices.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                acceptedMarriageIntentions = account.acceptedMarriageIntentions.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                requireSameReligion = account.requireSameReligion,
                requireSameBranch = account.requireSameBranch,
                requireSameSchool = account.requireSameSchool,
                acceptUnknownReligiousDetails = account.acceptUnknownReligiousDetails,
                semanticProfileText = semanticText,
                cachedProfileEmbedding = profile.cachedProfileEmbedding.toList(),
                embeddingTextHash = profile.embeddingTextHash,
                embeddingModelId = profile.embeddingModelId
            )
        }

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
    LIFE_CHAPTER_DEALBREAKER,
    HEIGHT_DEALBREAKER_MISMATCH,
    DATING_INTENTIONS_DEALBREAKER_MISMATCH,
    CHILDREN_DEALBREAKER_MISMATCH,
    FAMILY_PLANS_DEALBREAKER_MISMATCH,
    LIFESTYLE_SUBSTANCE_DEALBREAKER_MISMATCH,
    POLITICS_DEALBREAKER_MISMATCH,
    EDUCATION_DEALBREAKER_MISMATCH,
    ETHNICITY_DEALBREAKER_MISMATCH,
    REJECTED_TRADITION,
    REJECTED_BRANCH,
    REJECTED_SCHOOL,
    SAME_RELIGION_REQUIRED,
    SAME_BRANCH_REQUIRED,
    SAME_SCHOOL_REQUIRED,
    SCHOOL_FILTER_MISMATCH,
    REQUIRED_BELIEF_MISSING,
    REQUIRED_PRACTICE_MISSING,
    MARRIAGE_INTENTION_MISMATCH,
    CASUAL_INTENTION_REJECTED,
    HIJAB_PREFERENCE_MISMATCH,
    HIJAB_UNDISCLOSED_EXCLUDED,
    NATIONALITY_MISMATCH,
    NATIONALITY_MISSING_EXCLUDED,
    ORIGIN_GEO_MISMATCH,
    RESIDENCE_GEO_MISMATCH,
    COMPOUND_GEO_NATIONALITY_MISMATCH,
    LANGUAGE_MISMATCH,
    MARITAL_STATUS_MISMATCH,
    WILLING_WITH_CHILDREN_MISMATCH,
    MISSING_REQUIRED_ATTRIBUTE,
    BELOW_COMPLETENESS_THRESHOLD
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
    val completenessRatio: Double,
    val religionScore: Int = 0,
    val branchScore: Int = 0,
    val schoolScore: Int = 0,
    val beliefScore: Int = 0,
    val practiceScore: Int = 0,
    val familyExpectationScore: Int = 0,
    val relationshipGoalScore: Int = 0,
    val semanticSimilarityScore: Int = 0,
    val nationalityScore: Int = 0,
    val geoHierarchyScore: Int = 0,
    val languageScore: Int = 0,
    val dataCompletenessScore: Int = 100
)

data class ReciprocalScoreResult(
    val score: Double,
    val scorePercent: Int,
    val maleToFemaleScore: Double,
    val femaleToMaleScore: Double,
    val reasons: List<String>,
    val aggregationMode: ReciprocalAggregationMode,
    val scoringVersion: String,
    val religionScore: Int = 0,
    val branchScore: Int = 0,
    val schoolScore: Int = 0,
    val beliefScore: Int = 0,
    val practiceScore: Int = 0,
    val familyExpectationScore: Int = 0,
    val relationshipGoalScore: Int = 0,
    val semanticSimilarityScore: Int = 0,
    val nationalityScore: Int = 0,
    val geoHierarchyScore: Int = 0,
    val languageScore: Int = 0,
    val dataCompletenessScore: Int = 100,
    val ontologyVersion: String = ReligiousOntologyRegistry.defaultRegistry.version,
    val explanationText: String = "",
    val dimensionBreakdown: Map<DimensionId, Double> = emptyMap()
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
    val scoringVersion: String,
    val explanationText: String = ""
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
    val reasons: List<String>,
    val explanationText: String = "",
    val reciprocalScore: ReciprocalScoreResult? = null,
    val mutualStatus: MutualMatchStatus = MutualMatchStatus.ONE_WAY_ELIGIBLE,
    val seekerToCandidateEligible: Boolean = true,
    val candidateToSeekerEligible: Boolean = false,
    val mutualPreferencesVerified: Boolean = false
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
