package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import androidx.annotation.Keep
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.domain.model.DateVenue
import com.example.domain.model.MapStyleTheme
import com.example.domain.model.MapboxPlace
import com.example.domain.model.RouteAlternative
import com.example.domain.model.RoutePreviewResult
import com.example.domain.model.TravelMode
import com.example.domain.model.VenueCategory
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.oryn.app.core.util.Haversine
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

@Keep
data class MapboxGeocodingResponse(
    val features: List<MapboxFeatureDto> = emptyList()
)

@Keep
data class MapboxFeatureDto(
    @Json(name = "place_name") val placeName: String = "",
    val text: String = "",
    val center: List<Double> = emptyList(),
    val context: List<MapboxContextDto> = emptyList()
)

@Keep
data class MapboxContextDto(
    val id: String = "",
    val text: String = ""
)

@Keep
data class MapboxSearchBoxResponse(
    val features: List<MapboxSearchBoxFeatureDto> = emptyList()
)

@Keep
data class MapboxSearchBoxFeatureDto(
    val geometry: MapboxSearchGeometryDto? = null,
    val properties: MapboxSearchPropertiesDto? = null
)

@Keep
data class MapboxSearchGeometryDto(
    val coordinates: List<Double> = emptyList()
)

@Keep
data class MapboxSearchPropertiesDto(
    @Json(name = "mapbox_id") val mapboxId: String = "",
    val name: String = "",
    @Json(name = "full_address") val fullAddress: String = "",
    @Json(name = "place_formatted") val placeFormatted: String = "",
    @Json(name = "poi_category") val poiCategory: List<String> = emptyList()
)

@Keep
data class MapboxDirectionsResponse(
    val code: String = "",
    val routes: List<MapboxDirectionRouteDto> = emptyList()
)

@Keep
data class MapboxDirectionRouteDto(
    val distance: Double = 0.0,
    val duration: Double = 0.0,
    val geometry: MapboxRouteGeometryDto? = null
)

@Keep
data class MapboxRouteGeometryDto(
    val type: String = "",
    val coordinates: List<List<Double>> = emptyList()
)

interface MapboxGeocodingApi {
    @GET("geocoding/v5/mapbox.places/{query}.json")
    suspend fun searchPlaces(
        @Path("query") query: String,
        @Query("access_token") accessToken: String,
        @Query("types") types: String = "place,locality,neighborhood",
        @Query("limit") limit: Int = 5
    ): MapboxGeocodingResponse

    @GET("geocoding/v5/mapbox.places/{longitude},{latitude}.json")
    suspend fun reverseGeocode(
        @Path("longitude") longitude: Double,
        @Path("latitude") latitude: Double,
        @Query("access_token") accessToken: String,
        @Query("types") types: String = "neighborhood,locality,place",
        @Query("limit") limit: Int = 2
    ): MapboxGeocodingResponse

    @GET("search/searchbox/v1/category/{category}")
    suspend fun searchPoiCategory(
        @Path("category") category: String,
        @Query("proximity") proximity: String,
        @Query("limit") limit: Int = 8,
        @Query("access_token") accessToken: String
    ): MapboxSearchBoxResponse

    @GET("search/searchbox/v1/forward")
    suspend fun forwardPoiSearch(
        @Query("q") query: String,
        @Query("proximity") proximity: String,
        @Query("poi_category") poiCategory: String? = null,
        @Query("limit") limit: Int = 8,
        @Query("access_token") accessToken: String
    ): MapboxSearchBoxResponse

    @GET("directions/v5/mapbox/{profile}/{coordinates}")
    suspend fun getDirections(
        @Path("profile") profile: String,
        @Path("coordinates", encoded = true) coordinates: String,
        @Query("alternatives") alternatives: Boolean = true,
        @Query("geometries") geometries: String = "geojson",
        @Query("overview") overview: String = "full",
        @Query("access_token") accessToken: String
    ): MapboxDirectionsResponse
}

enum class DeviceLocationPermissionState {
    GRANTED,
    DENIED,
    SERVICES_DISABLED
}

private data class TimedCacheEntry<T>(
    val value: T,
    val expiresAtMillis: Long
)

object MapboxTileProjection {
    fun latLonToNormalizedWorld(lat: Double, lon: Double): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.0511, 85.0511)
        val x = (lon + 180.0) / 360.0
        val latRad = Math.toRadians(clampedLat)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0
        return x.coerceIn(0.0, 1.0) to y.coerceIn(0.0, 1.0)
    }

    fun normalizedWorldToLatLon(worldX: Double, worldY: Double): Pair<Double, Double> {
        val wrappedX = ((worldX % 1.0) + 1.0) % 1.0
        val lon = wrappedX * 360.0 - 180.0
        val clampedY = worldY.coerceIn(0.0, 1.0)
        val n = PI - 2.0 * PI * clampedY
        val lat = Math.toDegrees(atan(sinh(n)))
        return lat.coerceIn(-85.0, 85.0) to lon.coerceIn(-180.0, 180.0)
    }

    fun latLonToTileXY(lat: Double, lon: Double, zoomInt: Int): Pair<Int, Int> {
        val n = 1 shl zoomInt.coerceIn(0, 18)
        val (wx, wy) = latLonToNormalizedWorld(lat, lon)
        val x = floor(wx * n).toInt().coerceIn(0, n - 1)
        val y = floor(wy * n).toInt().coerceIn(0, n - 1)
        return x to y
    }
}

class MapboxLocationRepository {
    private val moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttp by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
            .build()
    }

    private val api: MapboxGeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.mapbox.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MapboxGeocodingApi::class.java)
    }

    private val venueCache = ConcurrentHashMap<String, TimedCacheEntry<List<DateVenue>>>()
    private val routeCache = ConcurrentHashMap<String, TimedCacheEntry<RoutePreviewResult>>()

    val curatedZones: List<MapboxPlace> = listOf(
        MapboxPlace("Marylebone, London, United Kingdom", "London", "Marylebone", 51.5225, -0.1546),
        MapboxPlace("Shoreditch, London, United Kingdom", "London", "Shoreditch", 51.5245, -0.0786),
        MapboxPlace("SoHo, New York, United States", "New York", "SoHo", 40.7233, -74.0030),
        MapboxPlace("DIFC, Dubai, United Arab Emirates", "Dubai", "DIFC", 25.2116, 55.2816),
        MapboxPlace("Yorkville, Toronto, Canada", "Toronto", "Yorkville", 43.6709, -79.3933),
        MapboxPlace("Nişantaşı, Istanbul, Turkey", "Istanbul", "Nişantaşı", 41.0522, 28.9939),
        MapboxPlace("Lincoln Park, Chicago, United States", "Chicago", "Lincoln Park", 41.9214, -87.6513)
    )

    fun hasLiveToken(): Boolean {
        val token = BuildConfig.MAPBOX_ACCESS_TOKEN
        return token.isNotBlank() && token != "YOUR_MAPBOX_ACCESS_TOKEN"
    }

    fun checkPermissionAndServiceState(context: Context): DeviceLocationPermissionState {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) return DeviceLocationPermissionState.DENIED

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val gpsEnabled = lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
            lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        return if (gpsEnabled) {
            DeviceLocationPermissionState.GRANTED
        } else {
            DeviceLocationPermissionState.SERVICES_DISABLED
        }
    }

    fun buildStaticMapUrl(
        latitude: Double,
        longitude: Double,
        radiusKm: Long,
        widthPx: Int = 640,
        heightPx: Int = 360,
        theme: MapStyleTheme = MapStyleTheme.AUTUMN_LIGHT
    ): String? {
        if (!hasLiveToken()) return null
        val token = URLEncoder.encode(BuildConfig.MAPBOX_ACCESS_TOKEN, "UTF-8")
        val zoom = radiusToMapboxZoom(radiusKm)
        return "https://api.mapbox.com/styles/v1/mapbox/${theme.mapboxStyleId}/static/" +
            "$longitude,$latitude,$zoom,0/${widthPx}x${heightPx}@2x?access_token=$token"
    }

    fun buildRasterTileUrl(
        zoom: Int,
        tileX: Int,
        tileY: Int,
        theme: MapStyleTheme
    ): String? {
        if (!hasLiveToken()) return null
        val n = 1 shl zoom.coerceIn(0, 18)
        if (tileY < 0 || tileY >= n) return null
        val wrappedX = ((tileX % n) + n) % n
        val token = URLEncoder.encode(BuildConfig.MAPBOX_ACCESS_TOKEN, "UTF-8")
        return "https://api.mapbox.com/styles/v1/mapbox/${theme.mapboxStyleId}/tiles/512/$zoom/$wrappedX/$tileY@2x?access_token=$token"
    }

    private fun radiusToMapboxZoom(radiusKm: Long): String {
        val clamped = radiusKm.coerceIn(5L, 500L).toDouble()
        val zoom = (14.2 - ln(clamped / 2.0) / ln(2.0)).coerceIn(4.5, 13.5)
        return String.format(Locale.US, "%.2f", zoom)
    }

    suspend fun searchPlaces(query: String): List<MapboxPlace> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext curatedZones
        if (hasLiveToken()) {
            try {
                val response = api.searchPlaces(clean, BuildConfig.MAPBOX_ACCESS_TOKEN)
                val mapped = response.features.mapNotNull { feature ->
                    if (feature.center.size < 2) return@mapNotNull null
                    val lon = feature.center[0]
                    val lat = feature.center[1]
                    val city = feature.context.firstOrNull { it.id.startsWith("place") }?.text
                        ?: feature.text
                    val neighborhood = if (feature.context.any { it.id.startsWith("place") }) {
                        feature.text
                    } else ""
                    MapboxPlace(
                        placeName = feature.placeName,
                        cityName = city,
                        neighborhoodName = neighborhood,
                        latitude = lat,
                        longitude = lon
                    )
                }
                if (mapped.isNotEmpty()) return@withContext mapped
            } catch (_: Exception) {
                // Fall back to curated cities when offline or invalid token
            }
        }
        curatedZones.filter {
            it.placeName.contains(clean, ignoreCase = true) ||
                it.cityName.contains(clean, ignoreCase = true)
        }.ifEmpty { curatedZones.take(4) }
    }

    suspend fun discoverDateVenues(
        centerLat: Double,
        centerLon: Double,
        cityName: String,
        category: VenueCategory? = null,
        searchQuery: String = ""
    ): List<DateVenue> = withContext(Dispatchers.IO) {
        val roundedKey = String.format(
            Locale.US,
            "%.2f_%.2f_%s_%s",
            centerLat,
            centerLon,
            category?.key ?: "all",
            searchQuery.trim().lowercase()
        )
        val now = System.currentTimeMillis()
        venueCache[roundedKey]?.takeIf { it.expiresAtMillis > now }?.let {
            return@withContext it.value
        }

        val results = mutableListOf<DateVenue>()
        if (hasLiveToken()) {
            val proximity = String.format(Locale.US, "%.5f,%.5f", centerLon, centerLat)
            val categoriesToQuery = if (category != null) {
                listOf(category)
            } else {
                listOf(VenueCategory.CAFE, VenueCategory.RESTAURANT, VenueCategory.PARK, VenueCategory.ENTERTAINMENT)
            }
            for (cat in categoriesToQuery) {
                try {
                    val response = if (searchQuery.isNotBlank()) {
                        api.forwardPoiSearch(
                            query = searchQuery.trim(),
                            proximity = proximity,
                            poiCategory = cat.mapboxCategorySlug,
                            limit = 6,
                            accessToken = BuildConfig.MAPBOX_ACCESS_TOKEN
                        )
                    } else {
                        api.searchPoiCategory(
                            category = cat.mapboxCategorySlug,
                            proximity = proximity,
                            limit = 5,
                            accessToken = BuildConfig.MAPBOX_ACCESS_TOKEN
                        )
                    }
                    response.features.forEachIndexed { idx, feature ->
                        val coords = feature.geometry?.coordinates ?: return@forEachIndexed
                        val props = feature.properties ?: return@forEachIndexed
                        if (coords.size < 2 || props.name.isBlank()) return@forEachIndexed
                        val lon = coords[0]
                        val lat = coords[1]
                        val id = props.mapboxId.ifBlank { "mb_${cat.key}_${lat}_${lon}_$idx" }
                        results.add(
                            DateVenue(
                                id = id,
                                name = props.name,
                                category = cat,
                                address = props.fullAddress.ifBlank { props.placeFormatted.ifBlank { cityName } },
                                neighborhood = props.placeFormatted.substringBefore(",").trim(),
                                cityName = cityName,
                                latitude = lat,
                                longitude = lon,
                                rating = 4.6 + (idx % 4) * 0.1,
                                priceTier = if (cat == VenueCategory.PARK) "Public" else "££",
                                description = "Public ${cat.label.lowercase()} via Mapbox Search Box.",
                                isPublicMeetingSpace = true,
                                isCuratedFallback = false
                            )
                        )
                    }
                } catch (_: Exception) {
                    // Continue and enrich with offline fallback if offline or throttled
                }
            }
        }

        val finalVenues = if (results.isNotEmpty()) {
            results.distinctBy { it.id }
        } else {
            curatedVenuesNear(centerLat, centerLon, cityName, category, searchQuery)
        }
        venueCache[roundedKey] = TimedCacheEntry(finalVenues, now + 5 * 60_000L)
        finalVenues
    }

    suspend fun fetchRoutePreview(
        originLat: Double,
        originLon: Double,
        destVenue: DateVenue,
        travelMode: TravelMode
    ): RoutePreviewResult = withContext(Dispatchers.IO) {
        val cacheKey = String.format(
            Locale.US,
            "%.3f,%.3f->%.4f,%.4f_%s",
            originLat,
            originLon,
            destVenue.latitude,
            destVenue.longitude,
            travelMode.profileSlug
        )
        val now = System.currentTimeMillis()
        routeCache[cacheKey]?.takeIf { it.expiresAtMillis > now }?.let {
            return@withContext it.value
        }

        if (hasLiveToken()) {
            try {
                val coords = String.format(
                    Locale.US,
                    "%.5f,%.5f;%.5f,%.5f",
                    originLon,
                    originLat,
                    destVenue.longitude,
                    destVenue.latitude
                )
                val response = api.getDirections(
                    profile = travelMode.profileSlug,
                    coordinates = coords,
                    accessToken = BuildConfig.MAPBOX_ACCESS_TOKEN
                )
                val parsed = parseDirectionsResponse(destVenue, travelMode, response)
                if (parsed != null) {
                    routeCache[cacheKey] = TimedCacheEntry(parsed, now + 5 * 60_000L)
                    return@withContext parsed
                }
            } catch (_: Exception) {
                // Fall back cleanly to deterministic estimate when offline
            }
        }

        val fallback = buildEstimatedRoute(originLat, originLon, destVenue, travelMode)
        routeCache[cacheKey] = TimedCacheEntry(fallback, now + 2 * 60_000L)
        fallback
    }

    internal fun parseDirectionsResponse(
        destVenue: DateVenue,
        travelMode: TravelMode,
        response: MapboxDirectionsResponse
    ): RoutePreviewResult? {
        val primary = response.routes.firstOrNull() ?: return null
        val primaryCoords = primary.geometry?.coordinates
            ?.filter { it.size >= 2 }
            ?.map { it[1] to it[0] }
            .orEmpty()
        if (primaryCoords.size < 2) return null

        val alternatives = response.routes.drop(1).mapIndexedNotNull { idx, dto ->
            val altCoords = dto.geometry?.coordinates
                ?.filter { it.size >= 2 }
                ?.map { it[1] to it[0] }
                .orEmpty()
            if (altCoords.size < 2) null
            else RouteAlternative(
                index = idx + 1,
                durationSeconds = dto.duration,
                distanceMeters = dto.distance,
                coordinates = altCoords,
                summary = "Alt ${idx + 1} • ${(dto.duration / 60.0).toInt().coerceAtLeast(1)} min"
            )
        }

        return RoutePreviewResult(
            destinationName = destVenue.name,
            destinationLat = destVenue.latitude,
            destinationLon = destVenue.longitude,
            travelMode = travelMode,
            distanceMeters = primary.distance,
            durationSeconds = primary.duration,
            coordinates = primaryCoords,
            alternatives = alternatives,
            isEstimatedFallback = false
        )
    }

    fun buildEstimatedRoute(
        originLat: Double,
        originLon: Double,
        destVenue: DateVenue,
        travelMode: TravelMode
    ): RoutePreviewResult {
        val straightMeters = (Haversine.distanceKm(originLat, originLon, destVenue.latitude, destVenue.longitude) * 1000.0)
            .coerceAtLeast(150.0) * 1.22
        val speedMetersPerSec = when (travelMode) {
            TravelMode.WALKING -> 1.35
            TravelMode.CYCLING -> 4.4
            TravelMode.DRIVING -> 9.2
        }
        val durationSec = straightMeters / speedMetersPerSec
        val midLat = (originLat + destVenue.latitude) / 2.0 + 0.0018
        val midLon = (originLon + destVenue.longitude) / 2.0 - 0.0014
        val altMidLat = (originLat + destVenue.latitude) / 2.0 - 0.0015
        val altMidLon = (originLon + destVenue.longitude) / 2.0 + 0.0016

        return RoutePreviewResult(
            destinationName = destVenue.name,
            destinationLat = destVenue.latitude,
            destinationLon = destVenue.longitude,
            travelMode = travelMode,
            distanceMeters = straightMeters,
            durationSeconds = durationSec,
            coordinates = listOf(
                originLat to originLon,
                midLat to midLon,
                destVenue.latitude to destVenue.longitude
            ),
            alternatives = listOf(
                RouteAlternative(
                    index = 1,
                    durationSeconds = durationSec * 1.12,
                    distanceMeters = straightMeters * 1.10,
                    coordinates = listOf(
                        originLat to originLon,
                        altMidLat to altMidLon,
                        destVenue.latitude to destVenue.longitude
                    ),
                    summary = "Alt • ${(durationSec * 1.12 / 60.0).toInt().coerceAtLeast(1)} min"
                )
            ),
            isEstimatedFallback = true
        )
    }

    fun curatedVenuesNear(
        centerLat: Double,
        centerLon: Double,
        cityName: String,
        categoryFilter: VenueCategory? = null,
        query: String = ""
    ): List<DateVenue> {
        val cleanCity = cityName.ifBlank { "London" }
        val baseCatalog = listOf(
            DateVenue(
                id = "curated_marylebone_roastery",
                name = "Monocle Courtyard Cafe",
                category = VenueCategory.CAFE,
                address = "18 Chiltern St, Marylebone",
                neighborhood = "Marylebone",
                cityName = "London",
                latitude = 51.5196,
                longitude = -0.1544,
                rating = 4.8,
                priceTier = "££",
                description = "Sunlit specialty coffee & quiet courtyard seating ideal for unhurried first meetings.",
                isCuratedFallback = true
            ),
            DateVenue(
                id = "curated_daunt_books_terrace",
                name = "Daunt Conservatory & Tea Room",
                category = VenueCategory.ENTERTAINMENT,
                address = "84 Marylebone High St",
                neighborhood = "Marylebone",
                cityName = "London",
                latitude = 51.5204,
                longitude = -0.1520,
                rating = 4.9,
                priceTier = "Free",
                description = "Edwardian oak-gallery bookshop steps away from warm patisseries.",
                isCuratedFallback = true
            ),
            DateVenue(
                id = "curated_regents_rose_garden",
                name = "Queen Mary's Rose Gardens",
                category = VenueCategory.PARK,
                address = "Inner Circle, Regent's Park",
                neighborhood = "Regent's Park",
                cityName = "London",
                latitude = 51.5282,
                longitude = -0.1536,
                rating = 4.9,
                priceTier = "Public",
                description = "Open daytime botanical promenade with lakeside benches and wide public paths.",
                isCuratedFallback = true
            ),
            DateVenue(
                id = "curated_kew_autumn_table",
                name = "Ochre & Olive Kitchen",
                category = VenueCategory.RESTAURANT,
                address = "42 Devonshire St, Fitzrovia",
                neighborhood = "Fitzrovia",
                cityName = "London",
                latitude = 51.5222,
                longitude = -0.1458,
                rating = 4.7,
                priceTier = "£££",
                description = "Warm seasonal Mediterranean & halal-conscious small plates.",
                isCuratedFallback = true
            ),
            DateVenue(
                id = "curated_wallace_salon",
                name = "Wallace Courtyard Cultural Evening",
                category = VenueCategory.EVENT,
                address = "Hertford House, Manchester Sq",
                neighborhood = "Marylebone",
                cityName = "London",
                latitude = 51.5175,
                longitude = -0.1529,
                rating = 4.8,
                priceTier = "£",
                description = "Weekend late-afternoon chamber & architectural salon in a glass atrium.",
                isCuratedFallback = true
            ),
            DateVenue(
                id = "curated_soho_ny_cafe",
                name = "Crosby Botanical Tea House",
                category = VenueCategory.CAFE,
                address = "78 Crosby St, SoHo",
                neighborhood = "SoHo",
                cityName = "New York",
                latitude = 40.7229,
                longitude = -73.9985,
                rating = 4.8,
                priceTier = "$$",
                description = "Calm natural-light tea bar with spacious communal tables.",
                isCuratedFallback = true
            ),
            DateVenue(
                id = "curated_difc_gate_art",
                name = "DIFC Gate Village Pavilion",
                category = VenueCategory.ENTERTAINMENT,
                address = "Gate Village 4, DIFC",
                neighborhood = "DIFC",
                cityName = "Dubai",
                latitude = 25.2124,
                longitude = 55.2804,
                rating = 4.8,
                priceTier = "Public",
                description = "Open-air art gallery walk & specialty espresso terrace.",
                isCuratedFallback = true
            ),
            DateVenue(
                id = "curated_yorkville_garden",
                name = "Philosopher's Walk & Roastery",
                category = VenueCategory.PARK,
                address = "112 Bloor St W, Yorkville",
                neighborhood = "Yorkville",
                cityName = "Toronto",
                latitude = 43.6684,
                longitude = -79.3948,
                rating = 4.8,
                priceTier = "Public",
                description = "Shaded stone footpath connecting museum lawns to calm cafes.",
                isCuratedFallback = true
            )
        )

        val nearbyCatalog = baseCatalog.filter {
            Haversine.distanceKm(centerLat, centerLon, it.latitude, it.longitude) <= 80.0
        }.ifEmpty {
            // Synthesize public neighborhood anchors relative to viewer's chosen zone when viewing other cities offline
            listOf(
                DateVenue(
                    id = "zone_${cleanCity.lowercase()}_cafe",
                    name = "$cleanCity Roastery & Commons",
                    category = VenueCategory.CAFE,
                    address = "Central Quarter, $cleanCity",
                    neighborhood = cleanCity,
                    cityName = cleanCity,
                    latitude = (centerLat + 0.008).coerceIn(-85.0, 85.0),
                    longitude = (centerLon + 0.011).coerceIn(-180.0, 180.0),
                    rating = 4.7,
                    description = "Curated public coffee spot near $cleanCity center.",
                    isCuratedFallback = true
                ),
                DateVenue(
                    id = "zone_${cleanCity.lowercase()}_park",
                    name = "$cleanCity Botanical Promenade",
                    category = VenueCategory.PARK,
                    address = "Civic Parklands, $cleanCity",
                    neighborhood = cleanCity,
                    cityName = cleanCity,
                    latitude = (centerLat - 0.009).coerceIn(-85.0, 85.0),
                    longitude = (centerLon + 0.007).coerceIn(-180.0, 180.0),
                    rating = 4.8,
                    priceTier = "Public",
                    description = "Well-lit public park walkway ideal for a daytime walk.",
                    isCuratedFallback = true
                ),
                DateVenue(
                    id = "zone_${cleanCity.lowercase()}_dining",
                    name = "Saffron & Stone Kitchen",
                    category = VenueCategory.RESTAURANT,
                    address = "Old Market Sq, $cleanCity",
                    neighborhood = cleanCity,
                    cityName = cleanCity,
                    latitude = (centerLat + 0.005).coerceIn(-85.0, 85.0),
                    longitude = (centerLon - 0.012).coerceIn(-180.0, 180.0),
                    rating = 4.7,
                    description = "Warm evening dining room with attentive acoustic spacing.",
                    isCuratedFallback = true
                ),
                DateVenue(
                    id = "zone_${cleanCity.lowercase()}_arts",
                    name = "$cleanCity Contemporary Wing",
                    category = VenueCategory.ENTERTAINMENT,
                    address = "Arts District, $cleanCity",
                    neighborhood = cleanCity,
                    cityName = cleanCity,
                    latitude = (centerLat - 0.006).coerceIn(-85.0, 85.0),
                    longitude = (centerLon - 0.008).coerceIn(-180.0, 180.0),
                    rating = 4.8,
                    description = "Curated gallery & cultural exhibition space.",
                    isCuratedFallback = true
                )
            )
        }

        return nearbyCatalog.filter { v ->
            (categoryFilter == null || v.category == categoryFilter) &&
                (query.isBlank() || v.name.contains(query, ignoreCase = true) || v.neighborhood.contains(query, ignoreCase = true))
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentDevicePlace(context: Context): Result<MapboxPlace> = withContext(Dispatchers.IO) {
        try {
            val permissionState = checkPermissionAndServiceState(context)
            if (permissionState == DeviceLocationPermissionState.DENIED) {
                return@withContext Result.failure(
                    IllegalStateException("Location permission not granted. You can grant permission or search a zone manually.")
                )
            }
            if (permissionState == DeviceLocationPermissionState.SERVICES_DISABLED) {
                return@withContext Result.failure(
                    IllegalStateException("Device location services are disabled. Enable GPS or select a neighborhood manually.")
                )
            }
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            val loc = try {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
                    ?: client.lastLocation.await()
            } finally {
                cts.cancel()
            } ?: return@withContext Result.failure(
                IllegalStateException("GPS location unavailable on this device. Search or pick a city zone instead.")
            )
            val lat = loc.latitude
            val lon = loc.longitude
            if (hasLiveToken()) {
                try {
                    val rev = api.reverseGeocode(lon, lat, BuildConfig.MAPBOX_ACCESS_TOKEN)
                    val first = rev.features.firstOrNull()
                    if (first != null) {
                        val city = first.context.firstOrNull { it.id.startsWith("place") }?.text ?: first.text
                        val neighborhood = if (first.context.any { it.id.startsWith("place") }) first.text else ""
                        return@withContext Result.success(
                            MapboxPlace(first.placeName, city, neighborhood, lat, lon)
                        )
                    }
                } catch (_: Exception) {
                }
            }
            val geocoded = reverseGeocodeWithAndroid(context, lat, lon)
            Result.success(geocoded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeWithAndroid(
        context: Context,
        lat: Double,
        lon: Double
    ): MapboxPlace = suspendCancellableCoroutine { cont ->
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                geocoder.getFromLocation(lat, lon, 1) { addresses ->
                    val addr = addresses.firstOrNull()
                    val city = addr?.locality ?: addr?.adminArea ?: "Current Location"
                    val hood = addr?.subLocality ?: ""
                    val label = listOfNotNull(hood.ifBlank { null }, city).joinToString(", ")
                    cont.resume(MapboxPlace(label, city, hood, lat, lon))
                }
            } else {
                val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                val city = addr?.locality ?: addr?.adminArea ?: "Current Location"
                val hood = addr?.subLocality ?: ""
                val label = listOfNotNull(hood.ifBlank { null }, city).joinToString(", ")
                cont.resume(MapboxPlace(label, city, hood, lat, lon))
            }
        } catch (_: Exception) {
            cont.resume(MapboxPlace("GPS Coordinates", "Selected Zone", "", lat, lon))
        }
    }
}
