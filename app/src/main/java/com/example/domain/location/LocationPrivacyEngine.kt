package com.example.domain.location

import com.example.domain.OrynCompatibilityEngine
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import com.oryn.app.core.util.GeohashHelper
import com.oryn.app.core.util.Haversine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class ObfuscatedLocation(
    val latitude: Double,
    val longitude: Double,
    val geohash: String,
    val precision: String,
    val uncertaintyRadiusKm: Double
)

/**
 * Privacy-first geospatial engine protecting ORYN members against raw coordinate leaks
 * and triangulation attacks:
 * 1. Exact/anchor coordinates are never published to `/profiles/{uid}` — only quantized,
 *    deterministically offset public halo coordinates are written.
 * 2. Deterministic user-salted offsets ensure repeated reads produce the SAME halo cell
 *    rather than random jitter that an attacker could average down.
 * 3. Neighborhood/distance labels obey precision tiers and coarse categories.
 * 4. Visibility gating enforces opt-in (`mapDiscoveryEnabled`), discreet/pause modes,
 *    blocked/reported exclusions, and mutual dating eligibility.
 */
object LocationPrivacyEngine {

    const val LOCATION_TTL_MILLIS = 7L * 24L * 60L * 60L * 1000L // 7 days freshness window
    const val MIN_PUBLIC_UNCERTAINTY_KM = 2.0

    fun normalizePrecision(raw: String): String = when (raw.trim().lowercase()) {
        "city" -> "city"
        "regional", "commute" -> "regional"
        else -> "neighborhood"
    }

    fun geohashPrecisionFor(locationPrecision: String): Int = when (normalizePrecision(locationPrecision)) {
        "city" -> 4
        "regional" -> 3
        else -> 5
    }

    fun uncertaintyKmFor(locationPrecision: String): Double = when (normalizePrecision(locationPrecision)) {
        "city" -> 12.0
        "regional" -> 28.0
        else -> 2.4
    }

    /**
     * Converts raw or zone-anchor coordinates into deterministic privacy-safe coordinates
     * suitable for public profile storage and map marker rendering.
     */
    fun obfuscateCoordinates(
        rawLatitude: Double,
        rawLongitude: Double,
        saltUserId: String,
        locationPrecision: String = "neighborhood"
    ): ObfuscatedLocation {
        val clampedLat = rawLatitude.coerceIn(-85.0, 85.0)
        val clampedLon = rawLongitude.coerceIn(-180.0, 180.0)
        val normalizedPrecision = normalizePrecision(locationPrecision)
        val hashPrecision = geohashPrecisionFor(normalizedPrecision)

        // Snap into a coarse spatial cell first
        val cellHash = GeohashHelper.encode(clampedLat, clampedLon, precision = hashPrecision)
        val bounds = GeohashHelper.decodeBounds(cellHash)

        // Derive a deterministic, non-reversible offset inside the privacy halo using userId salt
        val seed = saltUserId.ifBlank { "oryn_salt" }.fold(0x9E3779B97F4A7C15UL) { acc, ch ->
            (acc * 1099511628211UL) xor ch.code.toULong()
        }
        val angleFrac = ((seed and 0xFFFFUL).toDouble() / 65535.0)
        val radiusFrac = (((seed shr 16) and 0xFFFFUL).toDouble() / 65535.0)

        val angleRad = angleFrac * 2.0 * PI
        val uncertaintyKm = uncertaintyKmFor(normalizedPrecision)
        val offsetKm = (0.35 + 0.45 * radiusFrac) * uncertaintyKm

        val kmPerLatDeg = 110.574
        val kmPerLonDeg = (111.320 * cos(Math.toRadians(bounds.centerLat))).coerceAtLeast(15.0)

        val candidateLat = (bounds.centerLat + (offsetKm * sin(angleRad)) / kmPerLatDeg)
            .coerceIn(-85.0, 85.0)
        val candidateLon = (bounds.centerLon + (offsetKm * cos(angleRad)) / kmPerLonDeg)
            .coerceIn(-180.0, 180.0)

        val finalHash = GeohashHelper.encode(candidateLat, candidateLon, precision = 5)
        return ObfuscatedLocation(
            latitude = candidateLat,
            longitude = candidateLon,
            geohash = finalHash,
            precision = normalizedPrecision,
            uncertaintyRadiusKm = uncertaintyKm
        )
    }

    /**
     * Checks whether a candidate profile can appear on the interactive privacy map.
     * Mutual eligibility (`OrynCompatibilityEngine`) must also pass for dating discovery.
     */
    fun canDisplayProfileOnMap(
        viewerAccount: UserAccount,
        viewerProfile: DiscoveryProfile,
        candidate: DiscoveryProfile,
        reportedUids: Set<String> = emptySet(),
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (candidate.userId.isBlank() || candidate.userId == viewerAccount.userId) return false
        if (!candidate.discoverable) return false
        if (!candidate.mapDiscoveryEnabled) return false
        if (candidate.userId in viewerAccount.blockedUids) return false
        if (candidate.userId in viewerAccount.passedUids) return false
        if (candidate.userId in reportedUids || candidate.userId in viewerAccount.reportedUids) return false
        if (candidate.locationExpiresAt in 1L until nowMillis) return false

        val eligibleRanked = OrynCompatibilityEngine.filterAndRank(
            account = viewerAccount,
            myProfile = viewerProfile,
            candidates = listOf(candidate),
            excludedUids = viewerAccount.blockedUids.toSet() + viewerAccount.passedUids.toSet() + reportedUids
        )
        return eligibleRanked.isNotEmpty()
    }

    fun isLocationExpired(expiresAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return expiresAtMillis > 0L && nowMillis > expiresAtMillis
    }

    fun displayNeighborhoodFor(profile: DiscoveryProfile): String {
        val prec = normalizePrecision(profile.locationPrecision)
        return when (prec) {
            "city" -> profile.cityName.ifBlank { "Nearby city" }
            "regional" -> "${profile.cityName.ifBlank { "Regional" }} area"
            else -> listOf(profile.neighborhoodName, profile.cityName)
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { "Neighborhood halo" }
        }
    }

    fun displayDistanceFor(
        viewerLat: Double,
        viewerLon: Double,
        candidate: DiscoveryProfile
    ): String {
        val km = Haversine.distanceKm(viewerLat, viewerLon, candidate.latitude, candidate.longitude)
        return Haversine.approximateDistanceLabel(km, candidate.locationPrecision)
    }
}

/**
 * Simple rate limiter preventing rapid repeated location updates or spatial queries
 * that could be abused for triangulation or coordinate harvesting.
 */
class LocationUpdateThrottle(
    private val minUpdateIntervalMillis: Long = 10_000L,
    private val minViewportQueryIntervalMillis: Long = 800L
) {
    private var lastLocationPublishMs: Long = 0L
    private var lastViewportQueryMs: Long = 0L
    private var lastPublishedLat: Double? = null
    private var lastPublishedLon: Double? = null

    fun canPublishLocationUpdate(
        lat: Double,
        lon: Double,
        nowMillis: Long = System.currentTimeMillis(),
        force: Boolean = false
    ): Boolean {
        if (force) {
            recordPublish(lat, lon, nowMillis)
            return true
        }
        val prevLat = lastPublishedLat
        val prevLon = lastPublishedLon
        val elapsed = nowMillis - lastLocationPublishMs
        if (elapsed < minUpdateIntervalMillis && prevLat != null && prevLon != null) {
            val movedKm = Haversine.distanceKm(prevLat, prevLon, lat, lon)
            if (movedKm < 0.8) return false
        }
        recordPublish(lat, lon, nowMillis)
        return true
    }

    private fun recordPublish(lat: Double, lon: Double, nowMillis: Long) {
        lastLocationPublishMs = nowMillis
        lastPublishedLat = lat
        lastPublishedLon = lon
    }

    fun canExecuteViewportQuery(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (abs(nowMillis - lastViewportQueryMs) < minViewportQueryIntervalMillis) {
            return false
        }
        lastViewportQueryMs = nowMillis
        return true
    }
}
