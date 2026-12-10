package com.example.domain.model

enum class MapStyleTheme(val key: String, val label: String, val mapboxStyleId: String) {
    AUTO("auto", "Auto", "light-v11"),
    AUTUMN_LIGHT("light", "Autumn Light", "light-v11"),
    ESPRESSO_DARK("dark", "Espresso Dark", "dark-v11"),
    IMMERSIVE_WARM("immersive", "Immersive", "outdoors-v12");

    fun resolveForSystemTheme(isSystemDark: Boolean): MapStyleTheme = when (this) {
        AUTO -> if (isSystemDark) ESPRESSO_DARK else AUTUMN_LIGHT
        else -> this
    }

    companion object {
        fun fromKey(raw: String): MapStyleTheme =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: AUTO
    }
}

enum class MapLayerType(val key: String, val label: String) {
    NEARBY_PROFILES("profiles", "Matches"),
    DATE_VENUES("date_venues", "Date Venues"),
    CAFES_RESTAURANTS("cafes_restaurants", "Cafes & Dining"),
    PARKS_SPACES("parks", "Parks & Spaces"),
    ENTERTAINMENT("entertainment", "Arts & Fun"),
    FAVORITE_PLACES("favorites", "Saved"),
    EVENTS("events", "Events")
}

enum class VenueCategory(val key: String, val label: String, val mapboxCategorySlug: String) {
    CAFE("cafe", "Cafe & Tea", "coffee"),
    RESTAURANT("restaurant", "Restaurant", "restaurant"),
    PARK("park", "Park & Public Space", "park"),
    ENTERTAINMENT("entertainment", "Gallery & Arts", "museum"),
    EVENT("event", "Local Gathering", "community_center");

    companion object {
        fun fromKey(raw: String): VenueCategory =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: CAFE
    }
}

enum class TravelMode(val profileSlug: String, val label: String) {
    WALKING("walking", "Walk"),
    CYCLING("cycling", "Cycle"),
    DRIVING("driving", "Drive");

    companion object {
        fun fromSlug(raw: String): TravelMode =
            entries.firstOrNull { it.profileSlug.equals(raw.trim(), ignoreCase = true) } ?: WALKING
    }
}

data class DateVenue(
    val id: String,
    val name: String,
    val category: VenueCategory,
    val address: String,
    val neighborhood: String,
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val rating: Double = 4.7,
    val priceTier: String = "££",
    val photoUrl: String = "",
    val description: String = "",
    val isPublicMeetingSpace: Boolean = true,
    val isCuratedFallback: Boolean = false
) {
    fun toSavedVenue(): SavedDateVenue = SavedDateVenue(
        venueId = id,
        name = name.take(120),
        category = category.key,
        address = address.take(200),
        cityName = cityName.take(100),
        latitude = latitude.coerceIn(-90.0, 90.0),
        longitude = longitude.coerceIn(-180.0, 180.0),
        rating = rating.coerceIn(0.0, 5.0)
    )
}

data class RoutePreviewResult(
    val destinationName: String,
    val destinationLat: Double,
    val destinationLon: Double,
    val travelMode: TravelMode,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val coordinates: List<Pair<Double, Double>>, // (lat, lon) pairs
    val alternatives: List<RouteAlternative> = emptyList(),
    val isEstimatedFallback: Boolean = false
) {
    val etaMinutes: Int get() = (durationSeconds / 60.0).toInt().coerceAtLeast(1)
    val distanceLabel: String
        get() = if (distanceMeters >= 1000.0) {
            String.format(java.util.Locale.US, "%.1f km", distanceMeters / 1000.0)
        } else {
            "${distanceMeters.toInt().coerceAtLeast(50)} m"
        }
}

data class RouteAlternative(
    val index: Int,
    val durationSeconds: Double,
    val distanceMeters: Double,
    val coordinates: List<Pair<Double, Double>>,
    val summary: String
)

data class MapDiscoveryFilters(
    val radiusKm: Int = 48,
    val minAge: Int = 24,
    val maxAge: Int = 38,
    val minCompatibilityPercent: Int = 0,
    val selectedTraditions: Set<String> = emptySet(),
    val selectedInterests: Set<String> = emptySet(),
    val selectedCityFilter: String = "",
    val verifiedOnly: Boolean = false,
    val selectedVenueCategory: VenueCategory? = null
)

data class MapClusterNode(
    val clusterId: String,
    val centerLat: Double,
    val centerLon: Double,
    val profiles: List<DiscoveryProfile> = emptyList(),
    val venues: List<DateVenue> = emptyList()
) {
    val totalCount: Int get() = profiles.size + venues.size
    val isSingleProfile: Boolean get() = profiles.size == 1 && venues.isEmpty()
    val isSingleVenue: Boolean get() = venues.size == 1 && profiles.isEmpty()
}

sealed interface MapMarkerSelection {
    data class ProfileSelection(val profile: DiscoveryProfile) : MapMarkerSelection
    data class VenueSelection(val venue: DateVenue) : MapMarkerSelection
    data class ClusterSelection(val cluster: MapClusterNode) : MapMarkerSelection
}

enum class DiscoverViewMode {
    MAP,
    LIST,
    DECK
}
