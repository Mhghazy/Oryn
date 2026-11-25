package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.BuildConfig
import com.example.domain.model.MapboxPlace
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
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
import kotlin.coroutines.resume
import kotlin.math.ln

@JsonClass(generateAdapter = true)
data class MapboxGeocodingResponse(
    val features: List<MapboxFeatureDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MapboxFeatureDto(
    @Json(name = "place_name") val placeName: String = "",
    val text: String = "",
    val center: List<Double> = emptyList(),
    val context: List<MapboxContextDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MapboxContextDto(
    val id: String = "",
    val text: String = ""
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
}

class MapboxLocationRepository {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    private val api: MapboxGeocodingApi = Retrofit.Builder()
        .baseUrl("https://api.mapbox.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(MapboxGeocodingApi::class.java)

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

    fun buildStaticMapUrl(
        latitude: Double,
        longitude: Double,
        radiusKm: Long,
        widthPx: Int = 640,
        heightPx: Int = 360
    ): String? {
        if (!hasLiveToken()) return null
        val token = URLEncoder.encode(BuildConfig.MAPBOX_ACCESS_TOKEN, "UTF-8")
        val zoom = radiusToMapboxZoom(radiusKm)
        return "https://api.mapbox.com/styles/v1/mapbox/light-v11/static/" +
            "$longitude,$latitude,$zoom,0/${widthPx}x${heightPx}@2x?access_token=$token"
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

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentDevicePlace(context: Context): Result<MapboxPlace> = withContext(Dispatchers.IO) {
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val loc = client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
                ?: client.lastLocation.await()
                ?: return@withContext Result.failure(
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
