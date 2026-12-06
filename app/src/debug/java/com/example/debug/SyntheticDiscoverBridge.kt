package com.example.debug

import com.example.domain.model.DiscoveryProfile

/**
 * Debug-only bridge supplying the 100 local synthetic profiles directly into
 * Discover without requiring Firebase environment variables or service accounts.
 */
object SyntheticDiscoverBridge {
    const val IS_AVAILABLE: Boolean = true

    private val defaultCohort: List<SyntheticRecordWrapper> by lazy {
        SyntheticScenarioSuite.generateLocalCohort()
    }

    private val scenarioByUserId: Map<String, String> by lazy {
        defaultCohort.associate { it.profile.userId to it.scenario }
    }

    private val cachedProfiles: List<DiscoveryProfile> by lazy {
        defaultCohort.map { it.profile }
    }

    fun syntheticDiscoverProfiles(): List<DiscoveryProfile> = cachedProfiles

    fun isSyntheticProfile(userId: String): Boolean =
        userId.startsWith("syn_") || scenarioByUserId.containsKey(userId)

    fun scenarioFor(userId: String): String? =
        scenarioByUserId[userId]
}
