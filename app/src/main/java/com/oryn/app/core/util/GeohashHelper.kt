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
     * Decodes a geohash string into its bounding box:
     * (minLat, maxLat, minLon, maxLon).
     */
    data class GeohashBounds(
        val minLat: Double,
        val maxLat: Double,
        val minLon: Double,
        val maxLon: Double
    ) {
        val centerLat: Double get() = (minLat + maxLat) / 2.0
        val centerLon: Double get() = (minLon + maxLon) / 2.0
    }

    fun decodeBounds(geohash: String): GeohashBounds {
        val clean = geohash.trim().lowercase()
        require(clean.isNotEmpty()) { "Geohash must not be blank." }
        var latMin = -90.0
        var latMax = 90.0
        var lonMin = -180.0
        var lonMax = 180.0
        var isEven = true

        for (c in clean) {
            val cd = BASE32.indexOf(c)
            require(cd >= 0) { "Invalid geohash character '$c'." }
            for (bit in 4 downTo 0) {
                val mask = 1 shl bit
                if (isEven) {
                    val mid = (lonMin + lonMax) / 2.0
                    if ((cd and mask) != 0) lonMin = mid else lonMax = mid
                } else {
                    val mid = (latMin + latMax) / 2.0
                    if ((cd and mask) != 0) latMin = mid else latMax = mid
                }
                isEven = !isEven
            }
        }
        return GeohashBounds(latMin, latMax, lonMin, lonMax)
    }

    fun decodeCenter(geohash: String): Pair<Double, Double> {
        val b = decodeBounds(geohash)
        return b.centerLat to b.centerLon
    }

    /**
     * Computes center + up to 8 neighboring geohash cells (clamped at poles and wrapped at antimeridian)
     * so spatial queries cover viewport/radius boundaries without edge blind spots.
     */
    fun neighborsAndSelf(latitude: Double, longitude: Double, precision: Int): List<String> {
        val centerHash = encode(latitude.coerceIn(-89.9999, 89.9999), normalizeLon(longitude), precision)
        val b = decodeBounds(centerHash)
        val dLat = (b.maxLat - b.minLat).coerceAtLeast(1e-6)
        val dLon = (b.maxLon - b.minLon).coerceAtLeast(1e-6)
        val centerLat = b.centerLat
        val centerLon = b.centerLon

        val result = linkedSetOf(centerHash)
        for (latStep in -1..1) {
            for (lonStep in -1..1) {
                if (latStep == 0 && lonStep == 0) continue
                val nLat = (centerLat + latStep * dLat).coerceIn(-89.9999, 89.9999)
                val nLon = normalizeLon(centerLon + lonStep * dLon)
                result.add(encode(nLat, nLon, precision))
            }
        }
        return result.toList()
    }

    private fun normalizeLon(lon: Double): Double {
        var x = ((lon + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        if (x == -180.0 && lon > 0.0) x = 180.0
        return x.coerceIn(-180.0, 180.0)
    }

    fun clusterPrecisionForZoom(zoom: Double): Int = when {
        zoom >= 14.5 -> 6
        zoom >= 12.2 -> 5
        zoom >= 9.5 -> 4
        zoom >= 6.5 -> 3
        else -> 2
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
