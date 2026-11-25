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
    fun approximateDistanceLabel(distanceKm: Double): String {
        val rounded = distanceKm.roundToInt().coerceAtLeast(1)
        return when {
            rounded <= 3 -> "Nearby (within 3 km)"
            rounded < 10 -> "~$rounded km away"
            else -> {
                val bucket = ((rounded + 2) / 5) * 5
                "~$bucket km away"
            }
        }
    }
}
