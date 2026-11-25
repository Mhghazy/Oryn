package com.oryn.app.core.util

/**
 * Pure-Kotlin Base32 geohash encoder and prefix utilities for privacy-preserving
 * proximity discovery without exposing exact user coordinates publicly.
 */
object GeohashHelper {
    private const val BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz"

    fun encode(latitude: Double, longitude: Double, precision: Int = 6): String {
        require(precision in 1..12) { "Geohash precision must be between 1 and 12." }
        var latMin = -90.0
        var latMax = 90.0
        var lonMin = -180.0
        var lonMax = 180.0

        val builder = StringBuilder(precision)
        var isEven = true
        var bit = 0
        var ch = 0

        while (builder.length < precision) {
            if (isEven) {
                val mid = (lonMin + lonMax) / 2.0
                if (longitude >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    lonMin = mid
                } else {
                    lonMax = mid
                }
            } else {
                val mid = (latMin + latMax) / 2.0
                if (latitude >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    latMin = mid
                } else {
                    latMax = mid
                }
            }
            isEven = !isEven
            if (bit < 4) {
                bit++
            } else {
                builder.append(BASE32[ch])
                bit = 0
                ch = 0
            }
        }
        return builder.toString()
    }

    /**
     * Selects a coarse geohash prefix length appropriate for Firestore range queries
     * at the user's chosen discovery radius.
     */
    fun prefixLengthForRadiusKm(radiusKm: Int): Int = when {
        radiusKm <= 5 -> 5
        radiusKm <= 35 -> 4
        radiusKm <= 160 -> 3
        else -> 2
    }

    /**
     * Returns an approximate geohash prefix capped at [prefixLengthForRadiusKm] for query bounds.
     */
    fun queryPrefix(latitude: Double, longitude: Double, radiusKm: Int): String {
        val len = prefixLengthForRadiusKm(radiusKm)
        return encode(latitude, longitude, precision = len)
    }
}
