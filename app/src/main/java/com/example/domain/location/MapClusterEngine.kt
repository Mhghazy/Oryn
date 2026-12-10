package com.example.domain.location

import com.example.domain.model.DateVenue
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MapClusterNode
import com.oryn.app.core.util.GeohashHelper

/**
 * Spatial clustering engine grouping overlapping dating profiles and date venues
 * dynamically according to the active map zoom level.
 */
object MapClusterEngine {

    fun clusterMarkers(
        profiles: List<DiscoveryProfile>,
        venues: List<DateVenue>,
        zoom: Double
    ): List<MapClusterNode> {
        if (profiles.isEmpty() && venues.isEmpty()) return emptyList()
        val precision = GeohashHelper.clusterPrecisionForZoom(zoom)
        // High zoom levels render individual markers directly unless they sit on the exact same spot
        val effectivePrecision = if (zoom >= 13.8) 6 else precision

        val buckets = linkedMapOf<String, Pair<MutableList<DiscoveryProfile>, MutableList<DateVenue>>>()

        profiles.forEach { profile ->
            val hash = GeohashHelper.encode(profile.latitude, profile.longitude, precision = effectivePrecision)
            val entry = buckets.getOrPut(hash) { mutableListOf<DiscoveryProfile>() to mutableListOf() }
            entry.first.add(profile)
        }

        venues.forEach { venue ->
            val hash = GeohashHelper.encode(venue.latitude, venue.longitude, precision = effectivePrecision)
            val entry = buckets.getOrPut(hash) { mutableListOf<DiscoveryProfile>() to mutableListOf() }
            entry.second.add(venue)
        }

        return buckets.entries.map { (cellHash, pair) ->
            val (cellProfiles, cellVenues) = pair
            val lats = cellProfiles.map { it.latitude } + cellVenues.map { it.latitude }
            val lons = cellProfiles.map { it.longitude } + cellVenues.map { it.longitude }
            MapClusterNode(
                clusterId = "cluster_${effectivePrecision}_$cellHash",
                centerLat = lats.average(),
                centerLon = lons.average(),
                profiles = cellProfiles,
                venues = cellVenues
            )
        }
    }
}
