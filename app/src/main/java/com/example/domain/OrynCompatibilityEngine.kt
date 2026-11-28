package com.example.domain

import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender

data class CompatibilityEvaluation(
    val scorePercent: Int,
    val reasons: List<String>
)

object OrynCompatibilityEngine {
    fun filterAndRank(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        candidates: List<DiscoveryProfile>,
        excludedUids: Set<String>
    ): List<DiscoveryProfile> {
        val targetGenders = myProfile.interestedIn
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .ifEmpty { defaultInterestedInForGender(myProfile.gender) }
        val includeEveryone = targetGenders.any { it.equals("Everyone", ignoreCase = true) }

        return candidates.filter { candidate ->
            if (candidate.userId == account.userId) return@filter false
            if (candidate.userId in excludedUids) return@filter false
            if (!includeEveryone) {
                val matchesGender = targetGenders.any { it.equals(candidate.gender, ignoreCase = true) }
                if (!matchesGender) return@filter false
            }
            if (account.verifiedMembersOnly && !candidate.idVerified && !candidate.phoneVerified) return@filter false
            if (candidate.age !in account.minAge..account.maxAge) return@filter false

            if (!account.openToAllTraditions && account.acceptedTraditions.isNotEmpty()) {
                val matchesTradition = account.acceptedTraditions.any {
                    it.equals(candidate.faith, ignoreCase = true)
                }
                if (!matchesTradition) return@filter false
            }

            val distKm = candidate.distanceKmFrom(account.latitude, account.longitude)
            when (account.reachMode) {
                "worldwide" -> true
                "regional" -> distKm <= account.maxDistanceKm.coerceAtLeast(160L)
                else -> distKm <= account.maxDistanceKm
            }
        }.sortedWith(
            compareByDescending<DiscoveryProfile> {
                if (account.priorityOrder == "global_first") 0 else evaluate(account, myProfile, it).scorePercent
            }.thenBy {
                it.distanceKmFrom(account.latitude, account.longitude)
            }
        )
    }

    fun evaluate(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        candidate: DiscoveryProfile
    ): CompatibilityEvaluation {
        var score = 74
        val reasons = mutableListOf<String>()

        if (candidate.faith.equals(myProfile.faith, ignoreCase = true)) {
            score += 12
            reasons.add("Shared ${candidate.faith} worldview")
        } else {
            score += 5
            reasons.add("${candidate.faith} • ${candidate.practiceLevel}")
        }

        val sharedTags = candidate.lifestyleTags.intersect(myProfile.lifestyleTags.toSet())
        if (sharedTags.isNotEmpty()) {
            score += (sharedTags.size * 3).coerceAtMost(9)
            reasons.add("Both value ${sharedTags.first()}")
        }

        val distKm = candidate.distanceKmFrom(account.latitude, account.longitude)
        if (distKm <= 15) {
            score += 5
            reasons.add("Nearby in ${candidate.neighborhoodName.ifBlank { candidate.cityName }}")
        }

        if (candidate.idVerified || candidate.phoneVerified) {
            score += 3
            reasons.add("Identity Verified")
        }

        return CompatibilityEvaluation(
            scorePercent = score.coerceIn(70, 98),
            reasons = reasons.take(3)
        )
    }
}
