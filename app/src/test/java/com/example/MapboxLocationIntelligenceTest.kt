package com.example

import com.example.data.MapboxDirectionRouteDto
import com.example.data.MapboxDirectionsResponse
import com.example.data.MapboxLocationRepository
import com.example.data.MapboxRouteGeometryDto
import com.example.data.MapboxTileProjection
import com.example.domain.location.LocationPrivacyEngine
import com.example.domain.location.LocationUpdateThrottle
import com.example.domain.location.MapClusterEngine
import com.example.domain.model.DateVenue
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.SavedDateVenue
import com.example.domain.model.TravelMode
import com.example.domain.model.UserAccount
import com.example.domain.model.VenueCategory
import com.oryn.app.core.util.GeohashHelper
import com.oryn.app.core.util.Haversine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapboxLocationIntelligenceTest {

    @Test
    fun geohashEncodeDecodeAndNeighborsHandleBoundaryRegionsSafely() {
        val encoded = GeohashHelper.encode(51.5225, -0.1546, precision = 5)
        assertEquals(5, encoded.length)
        val bounds = GeohashHelper.decodeBounds(encoded)
        assertTrue(bounds.minLat <= 51.5225 && bounds.maxLat >= 51.5225)
        assertTrue(bounds.minLon <= -0.1546 && bounds.maxLon >= -0.1546)

        val (cLat, cLon) = GeohashHelper.decodeCenter(encoded)
        assertTrue(Haversine.distanceKm(51.5225, -0.1546, cLat, cLon) < 5.0)

        val neighbors = GeohashHelper.neighborsAndSelf(51.5225, -0.1546, precision = 5)
        assertEquals(9, neighbors.size)
        assertTrue(encoded in neighbors)

        // Antimeridian wrap & pole clamp should not throw or produce invalid cells
        val antimeridianNeighbors = GeohashHelper.neighborsAndSelf(89.95, 179.99, precision = 4)
        assertTrue(antimeridianNeighbors.isNotEmpty())
        assertTrue(antimeridianNeighbors.all { it.length == 4 })
    }

    @Test
    fun privacyEngineObfuscatesDeterministicallyAndMasksNeighborhoodsByTier() {
        val rawLat = 51.5225
        val rawLon = -0.1546

        val pass1 = LocationPrivacyEngine.obfuscateCoordinates(rawLat, rawLon, "uid_alpha", "neighborhood")
        val pass2 = LocationPrivacyEngine.obfuscateCoordinates(rawLat, rawLon, "uid_alpha", "neighborhood")
        assertEquals(pass1.latitude, pass2.latitude, 1e-9)
        assertEquals(pass1.longitude, pass2.longitude, 1e-9)
        assertEquals(pass1.geohash, pass2.geohash)
        assertTrue(pass1.uncertaintyRadiusKm >= LocationPrivacyEngine.MIN_PUBLIC_UNCERTAINTY_KM)

        val diffSalt = LocationPrivacyEngine.obfuscateCoordinates(rawLat, rawLon, "uid_beta", "neighborhood")
        assertTrue(
            Haversine.distanceKm(pass1.latitude, pass1.longitude, diffSalt.latitude, diffSalt.longitude) > 0.1
        )

        val cityMasked = DiscoveryProfile(
            userId = "u1",
            cityName = "London",
            neighborhoodName = "Marylebone",
            locationPrecision = "city"
        )
        assertEquals("London", LocationPrivacyEngine.displayNeighborhoodFor(cityMasked))
        assertFalse(cityMasked.toCreateMap().containsKey("neighborhoodName") &&
            (cityMasked.toCreateMap()["neighborhoodName"] as String).isNotBlank())

        val regionalMasked = cityMasked.copy(locationPrecision = "regional")
        assertEquals("London area", LocationPrivacyEngine.displayNeighborhoodFor(regionalMasked))

        val neighborhoodVisible = cityMasked.copy(locationPrecision = "neighborhood")
        assertEquals("Marylebone, London", LocationPrivacyEngine.displayNeighborhoodFor(neighborhoodVisible))
    }

    @Test
    fun visibilityGatingEnforcesOptInBlocksReportsExpiryAndMutualCompatibility() {
        val viewerAcc = UserAccount(
            userId = "viewer_1",
            minAge = 24,
            maxAge = 35,
            maxDistanceKm = 50,
            reachMode = "local",
            latitude = 51.52,
            longitude = -0.15,
            cityName = "London",
            passedUids = listOf("passed_1"),
            blockedUids = listOf("blocked_1"),
            reportedUids = listOf("reported_1")
        )
        val viewerProf = DiscoveryProfile(
            userId = "viewer_1",
            age = 29,
            gender = "Woman",
            interestedIn = listOf("Man"),
            latitude = 51.52,
            longitude = -0.15,
            cityName = "London"
        )
        val eligible = DiscoveryProfile(
            userId = "cand_ok",
            age = 30,
            gender = "Man",
            interestedIn = listOf("Woman"),
            latitude = 51.53,
            longitude = -0.14,
            cityName = "London",
            discoverable = true,
            mapDiscoveryEnabled = true,
            locationExpiresAt = 5_000_000L
        )
        assertTrue(
            LocationPrivacyEngine.canDisplayProfileOnMap(
                viewerAcc, viewerProf, eligible, nowMillis = 4_000_000L
            )
        )
        assertFalse(
            "Opted-out member must be hidden from map",
            LocationPrivacyEngine.canDisplayProfileOnMap(
                viewerAcc, viewerProf, eligible.copy(mapDiscoveryEnabled = false), nowMillis = 4_000_000L
            )
        )
        assertFalse(
            "Blocked member must be hidden",
            LocationPrivacyEngine.canDisplayProfileOnMap(
                viewerAcc, viewerProf, eligible.copy(userId = "blocked_1"), nowMillis = 4_000_000L
            )
        )
        assertFalse(
            "Reported member must be hidden",
            LocationPrivacyEngine.canDisplayProfileOnMap(
                viewerAcc, viewerProf, eligible.copy(userId = "reported_1"), nowMillis = 4_000_000L
            )
        )
        assertFalse(
            "Expired location TTL must be hidden",
            LocationPrivacyEngine.canDisplayProfileOnMap(
                viewerAcc, viewerProf, eligible.copy(locationExpiresAt = 3_000_000L), nowMillis = 4_000_000L
            )
        )
    }

    @Test
    fun throttleBlocksRapidSmallUpdatesAndAllowsIntentionalForceUpdates() {
        val throttle = LocationUpdateThrottle(minUpdateIntervalMillis = 10_000L)
        assertTrue(throttle.canPublishLocationUpdate(51.52, -0.15, nowMillis = 1_000L))
        assertFalse(throttle.canPublishLocationUpdate(51.5205, -0.1502, nowMillis = 2_000L))
        assertTrue(throttle.canPublishLocationUpdate(51.5205, -0.1502, nowMillis = 12_000L))
        assertTrue(throttle.canPublishLocationUpdate(51.5205, -0.1502, nowMillis = 12_100L, force = true))
    }

    @Test
    fun clusteringAndTileProjectionAndDirectionsParsingWorkAccurately() {
        val profiles = listOf(
            DiscoveryProfile(userId = "p1", displayName = "A", latitude = 51.5200, longitude = -0.1500),
            DiscoveryProfile(userId = "p2", displayName = "B", latitude = 51.5202, longitude = -0.1501),
            DiscoveryProfile(userId = "p3", displayName = "C", latitude = 51.4900, longitude = -0.0500)
        )
        val venues = listOf(
            DateVenue(
                id = "v1",
                name = "Cafe",
                category = VenueCategory.CAFE,
                address = "High St",
                neighborhood = "Marylebone",
                cityName = "London",
                latitude = 51.5201,
                longitude = -0.1502
            )
        )

        val lowZoomClusters = MapClusterEngine.clusterMarkers(profiles, venues, zoom = 9.0)
        assertTrue(lowZoomClusters.size <= 2)
        assertEquals(4, lowZoomClusters.sumOf { it.totalCount })

        val highZoomClusters = MapClusterEngine.clusterMarkers(profiles, venues, zoom = 15.0)
        assertTrue(highZoomClusters.size >= lowZoomClusters.size)

        val (wx, wy) = MapboxTileProjection.latLonToNormalizedWorld(51.5225, -0.1546)
        val (latBack, lonBack) = MapboxTileProjection.normalizedWorldToLatLon(wx, wy)
        assertEquals(51.5225, latBack, 0.001)
        assertEquals(-0.1546, lonBack, 0.001)

        val repo = MapboxLocationRepository()
        val curated = repo.curatedVenuesNear(51.52, -0.15, "London")
        assertTrue(curated.isNotEmpty())

        val dest = curated.first()
        val parsed = repo.parseDirectionsResponse(
            destVenue = dest,
            travelMode = TravelMode.WALKING,
            response = MapboxDirectionsResponse(
                code = "Ok",
                routes = listOf(
                    MapboxDirectionRouteDto(
                        distance = 1250.0,
                        duration = 900.0,
                        geometry = MapboxRouteGeometryDto(
                            type = "LineString",
                            coordinates = listOf(listOf(-0.15, 51.52), listOf(-0.1544, 51.5196))
                        )
                    ),
                    MapboxDirectionRouteDto(
                        distance = 1400.0,
                        duration = 1020.0,
                        geometry = MapboxRouteGeometryDto(
                            type = "LineString",
                            coordinates = listOf(listOf(-0.15, 51.52), listOf(-0.152, 51.518), listOf(-0.1544, 51.5196))
                        )
                    )
                )
            )
        )
        assertNotNull(parsed)
        assertEquals(15, parsed!!.etaMinutes)
        assertEquals(1, parsed.alternatives.size)
        assertFalse(parsed.isEstimatedFallback)

        val estimated = repo.buildEstimatedRoute(51.52, -0.15, dest, TravelMode.CYCLING)
        assertTrue(estimated.isEstimatedFallback)
        assertEquals(3, estimated.coordinates.size)

        val savedAccountMap = UserAccount(
            userId = "u_venue_test",
            favoriteVenues = listOf(dest.toSavedVenue())
        ).toCreateMap()
        @Suppress("UNCHECKED_CAST")
        val savedList = savedAccountMap["favoriteVenues"] as List<Map<String, Any>>
        assertEquals(1, savedList.size)
        assertEquals(dest.id, savedList[0]["venueId"])
        assertEquals(dest.name, savedList[0]["name"])
    }
}
