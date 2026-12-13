package com.example.domain.matching

import com.example.domain.model.defaultInterestedInForGender

/**
 * Deterministic explicit-attribute partitioner enforcing strict disjoint sets:
 * M = Men ("Man"), W = Women ("Woman").
 * Never infers gender from photos, names, or AI text.
 */
object GenderPartitioner {

    fun normalizeGender(rawGender: String): String =
        rawGender.trim().lowercase()

    fun parseBinaryPartition(rawGender: String): BinaryPartition? = when (normalizeGender(rawGender)) {
        "man", "male" -> BinaryPartition.MAN
        "woman", "female" -> BinaryPartition.WOMAN
        else -> null
    }

    fun partitionLabel(partition: BinaryPartition): String = when (partition) {
        BinaryPartition.MAN -> "Man"
        BinaryPartition.WOMAN -> "Woman"
    }

    fun oppositePartition(partition: BinaryPartition): BinaryPartition = when (partition) {
        BinaryPartition.MAN -> BinaryPartition.WOMAN
        BinaryPartition.WOMAN -> BinaryPartition.MAN
    }

    fun isStrictOppositeBinary(genderA: String, genderB: String): Boolean {
        val partA = parseBinaryPartition(genderA) ?: return false
        val partB = parseBinaryPartition(genderB) ?: return false
        return partA != partB
    }

    /**
     * Resolves strict binary gender preferences.
     * - If explicit [interestedIn] is empty for a valid binary member, falls back to
     *   [defaultInterestedInForGender] (Man -> Woman, Woman -> Man).
     * - Legacy labels like "Everyone" or "Non-binary" do NOT expand to match any partition.
     */
    fun resolveBinaryPreferences(
        interestedIn: List<String>,
        ownGender: String
    ): Set<BinaryPartition> {
        val cleaned = interestedIn.map { it.trim() }.filter { it.isNotEmpty() }
        val effective = cleaned.ifEmpty { defaultInterestedInForGender(ownGender) }
        return effective.mapNotNull { parseBinaryPartition(it) }.toSet()
    }

    fun partition(participants: List<MatchingParticipant>): PartitionResult {
        val men = mutableListOf<MatchingParticipant>()
        val women = mutableListOf<MatchingParticipant>()
        val seenIds = mutableSetOf<String>()
        val excluded = linkedMapOf<String, String>()

        val sortedInput = participants.sortedBy { it.userId }
        for (participant in sortedInput) {
            val uid = participant.userId
            if (uid.isBlank()) {
                excluded["<blank_${excluded.size}>"] = "Blank userId"
                continue
            }
            if (!seenIds.add(uid)) {
                excluded[uid] = "Duplicate userId in cohort"
                continue
            }
            when (parseBinaryPartition(participant.gender)) {
                BinaryPartition.MAN -> men += participant
                BinaryPartition.WOMAN -> women += participant
                null -> excluded[uid] = "Excluded non-binary or missing explicit gender: '${participant.gender}'"
            }
        }

        return PartitionResult(
            men = men,
            women = women,
            excludedParticipants = excluded
        )
    }
}
