package com.example.domain.ai

import androidx.annotation.Keep
import com.example.domain.CompatibilityEvaluation
import com.example.domain.model.DiscoveryProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class AiIntent(val wireName: String) {
    DISCOVER_MATCHES("DISCOVER_MATCHES"),
    REFINE_PREFERENCES("REFINE_PREFERENCES"),
    CLARIFY_AMBIGUITY("CLARIFY_AMBIGUITY"),
    EXPLAIN_MATCH("EXPLAIN_MATCH"),
    GENERAL_SUPPORT("GENERAL_SUPPORT");

    companion object {
        fun fromWire(raw: String?): AiIntent =
            entries.firstOrNull { it.wireName.equals(raw?.trim(), ignoreCase = true) }
                ?: GENERAL_SUPPORT
    }
}

enum class SpeechLanguageMode(val localeTag: String, val displayLabel: String) {
    AUTO("auto", "Auto (Arabic / English)"),
    ARABIC_EGYPT("ar-EG", "العربية (مصر)"),
    ENGLISH("en-US", "English");

    companion object {
        fun fromTag(tag: String?): SpeechLanguageMode =
            entries.firstOrNull { it.localeTag.equals(tag?.trim(), ignoreCase = true) } ?: AUTO
    }
}

enum class VoiceModeState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

@Keep
@IgnoreExtraProperties
data class WeightedPreferenceTrait(
    val preference: String = "",
    val importance: String = "medium" // low | medium | high
) {
    fun normalizedImportance(): String = when (importance.trim().lowercase()) {
        "high" -> "high"
        "low" -> "low"
        else -> "medium"
    }

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "preference" to preference.trim().take(120),
        "importance" to normalizedImportance()
    )
}

@Keep
@IgnoreExtraProperties
data class AiProfileMemory(
    val userId: String = "",
    val memoryConsentEnabled: Boolean = true,
    val voiceAutoPlayEnabled: Boolean = false,
    val preferredAgentLanguage: String = SpeechLanguageMode.AUTO.localeTag,
    val personalityPreferences: List<String> = emptyList(),
    val relationshipGoals: List<String> = emptyList(),
    val lifestylePreferences: List<String> = emptyList(),
    val religiousPreferences: List<String> = emptyList(),
    val languagePreferences: List<String> = emptyList(),
    val preferredPartnerTraits: List<String> = emptyList(),
    val dealBreakers: List<String> = emptyList(),
    val flexiblePreferences: List<String> = emptyList(),
    val conversationInsights: List<String> = emptyList(),
    val structuredTraits: Map<String, WeightedPreferenceTrait> = emptyMap(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun hasAnyStoredPreferences(): Boolean =
        personalityPreferences.isNotEmpty() ||
            relationshipGoals.isNotEmpty() ||
            lifestylePreferences.isNotEmpty() ||
            religiousPreferences.isNotEmpty() ||
            languagePreferences.isNotEmpty() ||
            preferredPartnerTraits.isNotEmpty() ||
            dealBreakers.isNotEmpty() ||
            flexiblePreferences.isNotEmpty() ||
            conversationInsights.isNotEmpty() ||
            structuredTraits.isNotEmpty()

    fun summaryCount(): Int =
        personalityPreferences.size +
            relationshipGoals.size +
            lifestylePreferences.size +
            religiousPreferences.size +
            preferredPartnerTraits.size +
            dealBreakers.size +
            flexiblePreferences.size +
            structuredTraits.size

    fun toCreateMap(ownerUid: String): Map<String, Any> = mutableMapOf<String, Any>(
        "userId" to ownerUid,
        "memoryConsentEnabled" to memoryConsentEnabled,
        "voiceAutoPlayEnabled" to voiceAutoPlayEnabled,
        "preferredAgentLanguage" to SpeechLanguageMode.fromTag(preferredAgentLanguage).localeTag,
        "personalityPreferences" to cleanStringList(personalityPreferences, 20, 80),
        "relationshipGoals" to cleanStringList(relationshipGoals, 15, 100),
        "lifestylePreferences" to cleanStringList(lifestylePreferences, 20, 80),
        "religiousPreferences" to cleanStringList(religiousPreferences, 20, 100),
        "languagePreferences" to cleanStringList(languagePreferences, 10, 40),
        "preferredPartnerTraits" to cleanStringList(preferredPartnerTraits, 20, 80),
        "dealBreakers" to cleanStringList(dealBreakers, 20, 100),
        "flexiblePreferences" to cleanStringList(flexiblePreferences, 20, 100),
        "conversationInsights" to cleanStringList(conversationInsights, 20, 180),
        "structuredTraits" to structuredTraits.entries
            .filter { it.key.isNotBlank() && it.value.preference.isNotBlank() }
            .take(16)
            .associate {
                it.key.trim().take(48) to it.value.toFirestoreMap()
            },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = toCreateMap(userId).toMutableMap().apply {
        remove("userId")
        remove("createdAt")
    }

    companion object {
        private fun cleanStringList(items: List<String>, maxItems: Int, maxLen: Int): List<String> =
            items.map { it.trim().take(maxLen) }.filter { it.isNotEmpty() }.distinct().take(maxItems)

        @Suppress("UNCHECKED_CAST")
        fun fromSnapshot(snapshot: DocumentSnapshot): AiProfileMemory? {
            if (!snapshot.exists()) return null
            val rawTraits = snapshot.get("structuredTraits") as? Map<*, *> ?: emptyMap<Any, Any>()
            val parsedTraits = rawTraits.entries.mapNotNull { (k, v) ->
                val key = (k as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val map = v as? Map<*, *> ?: return@mapNotNull null
                val pref = (map["preference"] as? String)?.trim().orEmpty()
                if (pref.isEmpty()) return@mapNotNull null
                val imp = (map["importance"] as? String)?.trim().orEmpty().ifBlank { "medium" }
                key to WeightedPreferenceTrait(preference = pref, importance = imp)
            }.toMap()

            fun strList(field: String): List<String> =
                (snapshot.get(field) as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
                    .orEmpty()

            return AiProfileMemory(
                userId = snapshot.getString("userId").orEmpty(),
                memoryConsentEnabled = snapshot.getBoolean("memoryConsentEnabled") ?: true,
                voiceAutoPlayEnabled = snapshot.getBoolean("voiceAutoPlayEnabled") ?: false,
                preferredAgentLanguage = snapshot.getString("preferredAgentLanguage") ?: SpeechLanguageMode.AUTO.localeTag,
                personalityPreferences = strList("personalityPreferences"),
                relationshipGoals = strList("relationshipGoals"),
                lifestylePreferences = strList("lifestylePreferences"),
                religiousPreferences = strList("religiousPreferences"),
                languagePreferences = strList("languagePreferences"),
                preferredPartnerTraits = strList("preferredPartnerTraits"),
                dealBreakers = strList("dealBreakers"),
                flexiblePreferences = strList("flexiblePreferences"),
                conversationInsights = strList("conversationInsights"),
                structuredTraits = parsedTraits,
                createdAt = snapshot.getTimestamp("createdAt"),
                updatedAt = snapshot.getTimestamp("updatedAt")
            )
        }
    }
}

data class ExtractedPreferenceUpdate(
    val personalityPreferences: List<String> = emptyList(),
    val relationshipGoals: List<String> = emptyList(),
    val lifestylePreferences: List<String> = emptyList(),
    val religiousPreferences: List<String> = emptyList(),
    val languagePreferences: List<String> = emptyList(),
    val preferredPartnerTraits: List<String> = emptyList(),
    val dealBreakers: List<String> = emptyList(),
    val flexiblePreferences: List<String> = emptyList(),
    val conversationInsights: List<String> = emptyList(),
    val structuredTraits: Map<String, WeightedPreferenceTrait> = emptyMap(),
    val proposedMinAge: Int? = null,
    val proposedMaxAge: Int? = null,
    val proposedMaxDistanceKm: Int? = null,
    val proposedAcceptedTraditions: List<String> = emptyList(),
    val proposedAcceptedBranches: List<String> = emptyList(),
    val proposedAcceptedSchools: List<String> = emptyList(),
    val proposedRequireSameReligion: Boolean? = null,
    val proposedRequireSameBranch: Boolean? = null,
    val proposedDatingIntentions: List<String> = emptyList(),
    val proposedHijabStatus: String? = null,
    val proposedHijabMandatory: Boolean? = null,
    val proposedNationalities: List<String> = emptyList(),
    val proposedResidenceCountries: List<String> = emptyList(),
    val proposedResidenceCities: List<String> = emptyList(),
    val summaryForUser: String = ""
) {
    fun hasAnyChanges(): Boolean =
        personalityPreferences.isNotEmpty() ||
            relationshipGoals.isNotEmpty() ||
            lifestylePreferences.isNotEmpty() ||
            religiousPreferences.isNotEmpty() ||
            languagePreferences.isNotEmpty() ||
            preferredPartnerTraits.isNotEmpty() ||
            dealBreakers.isNotEmpty() ||
            flexiblePreferences.isNotEmpty() ||
            conversationInsights.isNotEmpty() ||
            structuredTraits.isNotEmpty() ||
            proposedMinAge != null ||
            proposedMaxAge != null ||
            proposedMaxDistanceKm != null ||
            proposedAcceptedTraditions.isNotEmpty() ||
            proposedAcceptedBranches.isNotEmpty() ||
            proposedAcceptedSchools.isNotEmpty() ||
            proposedRequireSameReligion != null ||
            proposedRequireSameBranch != null ||
            proposedDatingIntentions.isNotEmpty() ||
            !proposedHijabStatus.isNullOrBlank() ||
            proposedHijabMandatory != null ||
            proposedNationalities.isNotEmpty() ||
            proposedResidenceCountries.isNotEmpty() ||
            proposedResidenceCities.isNotEmpty()

    fun humanSummary(): String {
        if (summaryForUser.isNotBlank()) return summaryForUser.trim().take(550)
        val parts = buildList {
            if (religiousPreferences.isNotEmpty()) add("Faith: ${religiousPreferences.joinToString(", ")}")
            if (relationshipGoals.isNotEmpty()) add("Marriage Goals: ${relationshipGoals.joinToString(", ")}")
            if (!proposedHijabStatus.isNullOrBlank()) add("Hijab: $proposedHijabStatus")
            if (proposedNationalities.isNotEmpty()) add("Nationalities: ${proposedNationalities.joinToString(", ")}")
            if (proposedResidenceCities.isNotEmpty() || proposedResidenceCountries.isNotEmpty()) {
                add("Location: ${(proposedResidenceCities + proposedResidenceCountries).joinToString(", ")}")
            }
            if (personalityPreferences.isNotEmpty()) add("Personality: ${personalityPreferences.joinToString(", ")}")
            if (preferredPartnerTraits.isNotEmpty()) add("Traits: ${preferredPartnerTraits.joinToString(", ")}")
            if (dealBreakers.isNotEmpty()) add("Boundaries: ${dealBreakers.joinToString(", ")}")
            if (flexiblePreferences.isNotEmpty()) add("Flexible: ${flexiblePreferences.joinToString(", ")}")
            if (languagePreferences.isNotEmpty()) add("Languages: ${languagePreferences.joinToString(", ")}")
            if (proposedMinAge != null || proposedMaxAge != null) {
                add("Age range: ${proposedMinAge ?: "—"}–${proposedMaxAge ?: "—"}")
            }
            if (proposedMaxDistanceKm != null) add("Distance: up to ${proposedMaxDistanceKm}km")
        }
        return parts.joinToString(" • ").take(550)
    }
}

data class GroundedCandidateBrief(
    val userId: String,
    val displayName: String,
    val age: Int,
    val cityName: String,
    val faithHierarchy: String,
    val practiceLevel: String,
    val marriageIntention: String,
    val occupation: String,
    val education: String,
    val languages: List<String>,
    val lifestyleTags: List<String>,
    val bioSnippet: String,
    val computedScorePercent: Int,
    val distanceKm: Int,
    val matchReasons: List<String>,
    val hijabStatus: String = "",
    val nationalities: List<String> = emptyList(),
    val residenceSummary: String = "",
    val originSummary: String = "",
    val maritalStatus: String = "",
    val hasChildrenLabel: String = ""
)

data class AiMatchRecommendation(
    val profile: DiscoveryProfile,
    val scorePercent: Int,
    val distanceKm: Int,
    val evaluation: CompatibilityEvaluation,
    val aiExplanation: String
)

data class AiChatMessage(
    val id: String = "",
    val userId: String = "",
    val role: String = "assistant", // user | assistant
    val text: String = "",
    val intent: String = AiIntent.GENERAL_SUPPORT.wireName,
    val detectedLanguage: String = "en",
    val containsSensitiveInsight: Boolean = false,
    val clarifyingQuestion: String = "",
    val recommendedUids: List<String> = emptyList(),
    val recommendedExplanations: Map<String, String> = emptyMap(),
    val recommendedCards: List<AiMatchRecommendation> = emptyList(),
    val pendingUpdate: ExtractedPreferenceUpdate? = null,
    val pendingApprovalSummary: String = "",
    val pendingApplied: Boolean = false,
    val createdAt: Timestamp? = null
) {
    val isUser: Boolean get() = role == "user"

    fun toFirestoreCreateMap(ownerUid: String): Map<String, Any> {
        val cleanText = text.trim().ifBlank { "..." }.take(4000)
        val payload = mutableMapOf<String, Any>(
            "userId" to ownerUid,
            "role" to if (isUser) "user" else "assistant",
            "text" to cleanText,
            "intent" to intent.trim().ifBlank { AiIntent.GENERAL_SUPPORT.wireName }.take(64),
            "detectedLanguage" to detectedLanguage.trim().ifBlank { "en" }.take(32),
            "containsSensitiveInsight" to containsSensitiveInsight,
            "recommendedUids" to recommendedUids.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10),
            "recommendedExplanations" to recommendedExplanations.entries
                .filter { it.key.isNotBlank() && it.value.isNotBlank() }
                .take(10)
                .associate { it.key.trim().take(128) to it.value.trim().take(500) },
            "pendingApplied" to pendingApplied,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (clarifyingQuestion.isNotBlank()) {
            payload["clarifyingQuestion"] = clarifyingQuestion.trim().take(500)
        }
        if (pendingApprovalSummary.isNotBlank()) {
            payload["pendingApprovalSummary"] = pendingApprovalSummary.trim().take(600)
        }
        return payload
    }

    companion object {
        fun fromSnapshot(snapshot: DocumentSnapshot): AiChatMessage? {
            if (!snapshot.exists()) return null
            val recUids = (snapshot.get("recommendedUids") as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
                .orEmpty()
            val recExpRaw = snapshot.get("recommendedExplanations") as? Map<*, *> ?: emptyMap<Any, Any>()
            val recExp = recExpRaw.entries.mapNotNull { (k, v) ->
                val key = (k as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val value = (v as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                key to value
            }.toMap()
            return AiChatMessage(
                id = snapshot.id,
                userId = snapshot.getString("userId").orEmpty(),
                role = snapshot.getString("role") ?: "assistant",
                text = snapshot.getString("text").orEmpty(),
                intent = snapshot.getString("intent") ?: AiIntent.GENERAL_SUPPORT.wireName,
                detectedLanguage = snapshot.getString("detectedLanguage") ?: "en",
                containsSensitiveInsight = snapshot.getBoolean("containsSensitiveInsight") ?: false,
                clarifyingQuestion = snapshot.getString("clarifyingQuestion").orEmpty(),
                recommendedUids = recUids,
                recommendedExplanations = recExp,
                pendingApprovalSummary = snapshot.getString("pendingApprovalSummary").orEmpty(),
                pendingApplied = snapshot.getBoolean("pendingApplied") ?: false,
                createdAt = snapshot.getTimestamp("createdAt")
            )
        }
    }
}

data class AiAgentTurnResponse(
    val assistantReply: String,
    val intent: AiIntent,
    val detectedLanguage: String,
    val needsClarification: Boolean,
    val clarifyingQuestion: String,
    val shouldRecommendMatches: Boolean,
    val containsSensitiveInsight: Boolean,
    val recommendationFocus: String,
    val extractedUpdate: ExtractedPreferenceUpdate
)
