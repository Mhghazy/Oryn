package com.oryn.app.core.util

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Great-circle distance calculations and privacy-conscious distance display helpers.
 */
object Haversine {
    private const val EARTH_RADIUS_KM = 6371.0

    fun distanceKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val originLat = Math.toRadians(lat1)
        val targetLat = Math.toRadians(lat2)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(originLat) * cos(targetLat) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Never exposes sub-kilometer precision pre-match to protect personal safety.
     */
    fun approximateDistanceLabel(distanceKm: Double, locationPrecision: String = "neighborhood"): String {
        val rounded = distanceKm.roundToInt().coerceAtLeast(1)
        val normalizedPrecision = locationPrecision.trim().lowercase()
        if (normalizedPrecision == "city") {
            return when {
                rounded <= 15 -> "Within your city"
                rounded <= 50 -> "Within your area"
                rounded <= 160 -> "A short trip away"
                else -> "In another city"
            }
        }
        if (normalizedPrecision == "regional") {
            return when {
                rounded <= 30 -> "Within your area"
                rounded <= 120 -> "A short trip away"
                else -> "In another city"
            }
        }
        return when {
            rounded <= 5 -> "Nearby (~3–5 km)"
            rounded <= 20 -> "Within your area (~${((rounded + 2) / 5).coerceAtLeast(1) * 5} km)"
            rounded <= 65 -> "A short trip away (~${((rounded + 4) / 10).coerceAtLeast(1) * 10} km)"
            else -> "In another city (~${((rounded + 12) / 25).coerceAtLeast(1) * 25} km)"
        }
    }

    fun approximateDistanceCategory(distanceKm: Double): String {
        val rounded = distanceKm.roundToInt().coerceAtLeast(1)
        return when {
            rounded <= 5 -> "Nearby"
            rounded <= 20 -> "Within your area"
            rounded <= 65 -> "A short trip away"
            else -> "In another city"
        }
    }

    /**
     * Computes an approximate public midpoint between two zone centers for neutral
     * first-date venue suggestions without revealing exact user origins.
     */
    fun publicMidpoint(
        latA: Double,
        lonA: Double,
        latB: Double,
        lonB: Double
    ): Pair<Double, Double> {
        val midLat = ((latA + latB) / 2.0).coerceIn(-85.0, 85.0)
        val midLon = ((lonA + lonB) / 2.0).coerceIn(-180.0, 180.0)
        return midLat to midLon
    }
}
