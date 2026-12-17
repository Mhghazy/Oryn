package com.example.debug

import com.example.domain.model.DiscoveryProfile

/**
 * Release build stub: local synthetic profiles are strictly compiled out of Discover
 * in release builds.
 */
object SyntheticDiscoverBridge {
    const val IS_AVAILABLE: Boolean = false

    fun syntheticDiscoverProfiles(): List<DiscoveryProfile> = emptyList()

    fun random1000DiscoverProfiles(): List<DiscoveryProfile> = emptyList()

    fun regenerateRandom1000Profiles(): List<DiscoveryProfile> = emptyList()

    fun isSyntheticProfile(userId: String): Boolean = false

    fun scenarioFor(userId: String): String? = null
}
