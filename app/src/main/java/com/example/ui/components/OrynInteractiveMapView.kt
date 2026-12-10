package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DeviceLocationPermissionState
import com.example.data.MapboxLocationRepository
import com.example.data.MapboxTileProjection
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.location.LocationPrivacyEngine
import com.example.domain.location.MapClusterEngine
import com.example.domain.model.DateVenue
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MapClusterNode
import com.example.domain.model.MapDiscoveryFilters
import com.example.domain.model.MapLayerType
import com.example.domain.model.MapMarkerSelection
import com.example.domain.model.MapStyleTheme
import com.example.domain.model.MatchThread
import com.example.domain.model.RoutePreviewResult
import com.example.domain.model.TravelMode
import com.example.domain.model.UserAccount
import com.example.domain.model.VenueCategory
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynAmber
import com.example.ui.theme.OrynAmberSoft
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private data class MapThemePalette(
    val bgTop: Color,
    val bgBottom: Color,
    val waterFill: Color,
    val gridLine: Color,
    val parkFill: Color,
    val roadMinor: Color,
    val roadMajor: Color,
    val overlayCard: Color,
    val overlayText: Color
)

private fun paletteFor(theme: MapStyleTheme): MapThemePalette = when (theme) {
    MapStyleTheme.ESPRESSO_DARK -> MapThemePalette(
        bgTop = Color(0xFF1F1916),
        bgBottom = Color(0xFF14100E),
        waterFill = Color(0xFF233038),
        gridLine = Color(0xFF3A2F2A),
        parkFill = Color(0xFF283329),
        roadMinor = Color(0xFF342A25),
        roadMajor = Color(0xFF534036),
        overlayCard = Color(0xEE2A221E),
        overlayText = OrynCream
    )
    MapStyleTheme.IMMERSIVE_WARM -> MapThemePalette(
        bgTop = Color(0xFFF3E6D3),
        bgBottom = Color(0xFFE7D4BC),
        waterFill = Color(0xFFC5D6CE),
        gridLine = Color(0xFFD5BFA3),
        parkFill = Color(0xFFD7DFCB),
        roadMinor = Color(0xFFDDC9AE),
        roadMajor = Color(0xFFB47858),
        overlayCard = Color(0xF0FAF3E8),
        overlayText = OrynEspresso
    )
    else -> MapThemePalette(
        bgTop = OrynCream,
        bgBottom = OrynLinen,
        waterFill = Color(0xFFDCE5E2),
        gridLine = OrynOutline,
        parkFill = Color(0xFFE1E8D8),
        roadMinor = Color(0xFFE6DDD1),
        roadMajor = OrynSand,
        overlayCard = Color(0xF2FAF7F2),
        overlayText = OrynEspresso
    )
}

@Composable
fun OrynInteractiveMapView(
    account: UserAccount,
    myProfile: DiscoveryProfile,
    profiles: List<DiscoveryProfile>,
    venues: List<DateVenue>,
    activeLayers: Set<MapLayerType>,
    selectedTheme: MapStyleTheme,
    filters: MapDiscoveryFilters,
    activeRoute: RoutePreviewResult?,
    selectedTravelMode: TravelMode,
    isLoadingVenues: Boolean,
    isLoadingRoute: Boolean,
    permissionState: DeviceLocationPermissionState,
    mapboxRepository: MapboxLocationRepository,
    matches: List<MatchThread>,
    connectedMatchIdByPartner: Map<String, String>,
    onToggleLayer: (MapLayerType) -> Unit,
    onSelectTheme: (MapStyleTheme) -> Unit,
    onUpdateFilters: (MapDiscoveryFilters) -> Unit,
    onRequestDeviceLocation: () -> Unit,
    onRefreshPermissionState: () -> Unit,
    onCameraSettled: (lat: Double, lon: Double, radiusKm: Int) -> Unit,
    onSearchPlaceOrVenue: (query: String, centerLat: Double, centerLon: Double) -> Unit,
    onToggleFavoriteVenue: (DateVenue) -> Unit,
    onPreviewRoute: (DateVenue, TravelMode) -> Unit,
    onClearRoute: () -> Unit,
    onConnectProfile: (DiscoveryProfile) -> Unit,
    onOpenFullProfile: (DiscoveryProfile) -> Unit,
    onOpenChat: (String) -> Unit,
    onProposeDateInMatch: (MatchThread, DateVenue, String, String) -> Unit,
    onReportAndBlock: (String, String) -> Unit,
    onToggleMapOptIn: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    val resolvedTheme = remember(selectedTheme, isSystemDark) {
        selectedTheme.resolveForSystemTheme(isSystemDark)
    }
    val palette = remember(resolvedTheme) { paletteFor(resolvedTheme) }

    var cameraLat by remember(account.userId) { mutableFloatStateOf(account.latitude.toFloat()) }
    var cameraLon by remember(account.userId) { mutableFloatStateOf(account.longitude.toFloat()) }
    var targetZoom by remember { mutableFloatStateOf(12.2f) }
    var targetRotationDeg by remember { mutableFloatStateOf(0f) }
    var targetTiltDeg by remember { mutableFloatStateOf(0f) }

    val animatedLat by animateFloatAsState(cameraLat, spring(stiffness = 280f), label = "map_lat")
    val animatedLon by animateFloatAsState(cameraLon, spring(stiffness = 280f), label = "map_lon")
    val animatedZoom by animateFloatAsState(targetZoom, spring(stiffness = 260f), label = "map_zoom")
    val animatedRotation by animateFloatAsState(targetRotationDeg, spring(stiffness = 280f), label = "map_rot")
    val animatedTilt by animateFloatAsState(targetTiltDeg, spring(stiffness = 280f), label = "map_tilt")

    var selection by remember { mutableStateOf<MapMarkerSelection?>(null) }
    var showFilterModal by remember { mutableStateOf(false) }
    var showThemeMenu by remember { mutableStateOf(false) }
    var venueSearchQuery by remember { mutableStateOf("") }
    var dateProposalTarget by remember { mutableStateOf<Pair<DateVenue, DiscoveryProfile?>?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshPermissionState()
        onRequestDeviceLocation()
    }

    LaunchedEffect(Unit) {
        onRefreshPermissionState()
        onCameraSettled(cameraLat.toDouble(), cameraLon.toDouble(), filters.radiusKm)
    }

    LaunchedEffect(account.latitude, account.longitude) {
        cameraLat = account.latitude.toFloat()
        cameraLon = account.longitude.toFloat()
    }

    val savedVenuesAsDateVenues = remember(account.favoriteVenues) {
        account.favoriteVenues.map { saved ->
            DateVenue(
                id = saved.venueId,
                name = saved.name,
                category = VenueCategory.fromKey(saved.category),
                address = saved.address,
                neighborhood = saved.cityName,
                cityName = saved.cityName,
                latitude = saved.latitude,
                longitude = saved.longitude,
                rating = saved.rating,
                description = "Saved favorite meeting place."
            )
        }
    }

    val visibleProfiles = remember(profiles, activeLayers, account.mapDiscoveryEnabled) {
        if (MapLayerType.NEARBY_PROFILES in activeLayers) profiles else emptyList()
    }

    val visibleVenues = remember(venues, savedVenuesAsDateVenues, activeLayers, filters.selectedVenueCategory) {
        val pool = (venues + savedVenuesAsDateVenues).distinctBy { it.id }
        val favoriteIds = savedVenuesAsDateVenues.map { it.id }.toSet()
        pool.filter { v ->
            val categoryAllowed = when (v.category) {
                VenueCategory.CAFE, VenueCategory.RESTAURANT ->
                    MapLayerType.DATE_VENUES in activeLayers || MapLayerType.CAFES_RESTAURANTS in activeLayers
                VenueCategory.PARK ->
                    MapLayerType.DATE_VENUES in activeLayers || MapLayerType.PARKS_SPACES in activeLayers
                VenueCategory.ENTERTAINMENT ->
                    MapLayerType.DATE_VENUES in activeLayers || MapLayerType.ENTERTAINMENT in activeLayers
                VenueCategory.EVENT ->
                    MapLayerType.EVENTS in activeLayers || MapLayerType.DATE_VENUES in activeLayers
            }
            val savedAllowed = MapLayerType.FAVORITE_PLACES in activeLayers && v.id in favoriteIds
            val filterMatches = filters.selectedVenueCategory == null || v.category == filters.selectedVenueCategory
            (categoryAllowed || savedAllowed) && filterMatches
        }
    }

    val clusters = remember(visibleProfiles, visibleVenues, animatedZoom) {
        MapClusterEngine.clusterMarkers(
            profiles = visibleProfiles,
            venues = visibleVenues,
            zoom = animatedZoom.toDouble()
        )
    }

    val haloPulseTransition = rememberInfiniteTransition(label = "privacy_halo_pulse")
    val pulseFraction by haloPulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("oryn_interactive_map_root")
    ) {
        // Search + Filter + Theme Header Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = venueSearchQuery,
                onValueChange = {
                    venueSearchQuery = it
                    onSearchPlaceOrVenue(it, cameraLat.toDouble(), cameraLon.toDouble())
                },
                placeholder = {
                    Text(
                        text = "Search cafes, parks, neighborhoods...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = "Search map places", tint = OrynTerracotta, modifier = Modifier.size(18.dp))
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrynEspresso,
                    unfocusedBorderColor = OrynOutline,
                    focusedContainerColor = OrynAlabaster,
                    unfocusedContainerColor = OrynAlabaster
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("map_search_input")
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showFilterModal = true }
                    .testTag("map_filters_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.FilterList, contentDescription = "Map discovery filters", tint = OrynEspresso, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${filters.radiusKm}km",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrynEspresso
                    )
                }
            }

            IconButton(
                onClick = { showThemeMenu = !showThemeMenu },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (showThemeMenu) OrynEspresso else OrynLinen)
                    .border(1.dp, OrynOutline, RoundedCornerShape(14.dp))
                    .testTag("map_theme_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = "Switch map theme",
                    tint = if (showThemeMenu) OrynCream else OrynEspresso,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = showThemeMenu) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MapStyleTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = selectedTheme == theme,
                        onClick = {
                            onSelectTheme(theme)
                            showThemeMenu = false
                        },
                        label = { Text(theme.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrynEspresso,
                            selectedLabelColor = OrynCream
                        ),
                        modifier = Modifier.testTag("map_theme_${theme.key}")
                    )
                }
            }
        }

        // Independent Layer Toggles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapLayerType.entries.forEach { layer ->
                val active = layer in activeLayers
                FilterChip(
                    selected = active,
                    onClick = { onToggleLayer(layer) },
                    leadingIcon = {
                        Icon(
                            imageVector = when (layer) {
                                MapLayerType.NEARBY_PROFILES -> Icons.Filled.Favorite
                                MapLayerType.DATE_VENUES -> Icons.Filled.Explore
                                MapLayerType.CAFES_RESTAURANTS -> Icons.Filled.LocalCafe
                                MapLayerType.PARKS_SPACES -> Icons.Filled.Park
                                MapLayerType.ENTERTAINMENT -> Icons.Filled.TheaterComedy
                                MapLayerType.FAVORITE_PLACES -> Icons.Outlined.AutoAwesome
                                MapLayerType.EVENTS -> Icons.Filled.Layers
                            },
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text(layer.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = OrynTerracotta,
                        selectedLabelColor = OrynCream,
                        selectedLeadingIconColor = OrynCream
                    ),
                    modifier = Modifier.testTag("map_layer_${layer.key}")
                )
            }
        }

        // Location permission / opt-in / offline status banner
        if (permissionState != DeviceLocationPermissionState.GRANTED || !account.mapDiscoveryEnabled || !mapboxRepository.hasLiveToken()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OrynAlabaster,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            !account.mapDiscoveryEnabled -> Icons.Outlined.Lock
                            permissionState != DeviceLocationPermissionState.GRANTED -> Icons.Filled.LocationOff
                            else -> Icons.Outlined.CloudOff
                        },
                        contentDescription = null,
                        tint = OrynTerracotta,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            !account.mapDiscoveryEnabled ->
                                "Map stealth active: you can browse venues without appearing on map."
                            permissionState == DeviceLocationPermissionState.DENIED ->
                                "Location permission off — browsing around ${account.cityName} zone."
                            permissionState == DeviceLocationPermissionState.SERVICES_DISABLED ->
                                "GPS services disabled — showing selected ${account.cityName} halo."
                            else ->
                                "Offline/Stylized Mapbox mode — live tiles activate with MAPBOX_ACCESS_TOKEN."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynUmber,
                        modifier = Modifier.weight(1f)
                    )
                    if (!account.mapDiscoveryEnabled) {
                        TextButton(onClick = { onToggleMapOptIn(true) }) {
                            Text("Appear", color = OrynEspresso)
                        }
                    } else if (permissionState == DeviceLocationPermissionState.DENIED) {
                        TextButton(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        ) {
                            Text("Enable", color = OrynEspresso)
                        }
                    } else if (permissionState == DeviceLocationPermissionState.SERVICES_DISABLED) {
                        TextButton(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }
                        ) {
                            Text("GPS", color = OrynEspresso)
                        }
                    }
                }
            }
        }

        // Responsive Split Layout for Phones vs Tablets / Foldables
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            val isWidePane = maxWidth >= 720.dp

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(if (isWidePane && selection != null) 0.58f else 1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, OrynOutline, RoundedCornerShape(20.dp))
                        .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
                        .clipToBounds()
                        .testTag("mapbox_interactive_canvas")
                ) {
                    val density = LocalDensity.current
                    val widthPx = with(density) { maxWidth.toPx() }
                    val heightPx = with(density) { maxHeight.toPx() }
                    val tileZoom = floor(animatedZoom).toInt().coerceIn(3, 16)
                    val tileSizePx = with(density) { 256.dp.toPx() }
                    val scaleFactor = 2.0.pow((animatedZoom - tileZoom).toDouble()).toFloat()
                    val worldPx = (tileSizePx * (1 shl tileZoom) * scaleFactor).toDouble()
                    val (centerWx, centerWy) = MapboxTileProjection.latLonToNormalizedWorld(
                        animatedLat.toDouble(),
                        animatedLon.toDouble()
                    )
                    val tiltScale = cos(Math.toRadians(animatedTilt.toDouble())).toFloat().coerceIn(0.65f, 1f)
                    val rotRad = Math.toRadians(animatedRotation.toDouble())

                    fun projectToScreen(lat: Double, lon: Double): Offset {
                        val (wx, wy) = MapboxTileProjection.latLonToNormalizedWorld(lat, lon)
                        var dWx = wx - centerWx
                        if (dWx > 0.5) dWx -= 1.0
                        if (dWx < -0.5) dWx += 1.0
                        val dWy = wy - centerWy
                        val rawX = dWx * worldPx
                        val rawY = dWy * worldPx * tiltScale
                        val rotX = (rawX * cos(rotRad) - rawY * sin(rotRad)).toFloat()
                        val rotY = (rawX * sin(rotRad) + rawY * cos(rotRad)).toFloat()
                        return Offset(widthPx / 2f + rotX, heightPx / 2f + rotY)
                    }

                    // 1. Tile + Gesture Layer
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(animatedZoom, animatedRotation, widthPx, heightPx) {
                                detectTransformGestures { _, pan, gestureZoom, rotation ->
                                    val newZoom = (targetZoom + ln(gestureZoom.toDouble()).toFloat() / ln(2.0).toFloat())
                                        .coerceIn(3.5f, 16.5f)
                                    targetZoom = newZoom
                                    targetRotationDeg = ((targetRotationDeg + rotation) % 360f)

                                    val invRad = -Math.toRadians(targetRotationDeg.toDouble())
                                    val unrotDx = pan.x * cos(invRad) - pan.y * sin(invRad)
                                    val unrotDy = (pan.x * sin(invRad) + pan.y * cos(invRad)) / tiltScale

                                    val curZoomFloor = floor(newZoom).toInt().coerceIn(3, 16)
                                    val curScale = 2.0.pow((newZoom - curZoomFloor).toDouble())
                                    val curWorldPx = tileSizePx * (1 shl curZoomFloor) * curScale

                                    val (cWx, cWy) = MapboxTileProjection.latLonToNormalizedWorld(
                                        cameraLat.toDouble(),
                                        cameraLon.toDouble()
                                    )
                                    val nextWx = cWx - unrotDx / curWorldPx
                                    val nextWy = cWy - unrotDy / curWorldPx
                                    val (nextLat, nextLon) = MapboxTileProjection.normalizedWorldToLatLon(nextWx, nextWy)
                                    cameraLat = nextLat.toFloat()
                                    cameraLon = nextLon.toFloat()
                                }
                            }
                    ) {
                        // Base stylized cartography canvas (always crisp offline & behind tiles while loading)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = 52.dp.toPx()
                            var gx = 0f
                            while (gx < size.width) {
                                drawLine(
                                    color = palette.gridLine.copy(alpha = 0.35f),
                                    start = Offset(gx, 0f),
                                    end = Offset(gx, size.height),
                                    strokeWidth = 1.dp.toPx()
                                )
                                gx += step
                            }
                            var gy = 0f
                            while (gy < size.height) {
                                drawLine(
                                    color = palette.gridLine.copy(alpha = 0.35f),
                                    start = Offset(0f, gy),
                                    end = Offset(size.width, gy),
                                    strokeWidth = 1.dp.toPx()
                                )
                                gy += step
                            }

                            // Stylized river & park landmarks anchored geographically around viewer halo
                            val origin = projectToScreen(account.latitude, account.longitude)
                            drawCircle(
                                color = palette.parkFill.copy(alpha = 0.75f),
                                radius = (90.dp.toPx() * scaleFactor).coerceIn(48f, 220f),
                                center = Offset(origin.x + 84.dp.toPx(), origin.y - 68.dp.toPx())
                            )
                            drawCircle(
                                color = palette.waterFill.copy(alpha = 0.8f),
                                radius = (72.dp.toPx() * scaleFactor).coerceIn(36f, 180f),
                                center = Offset(origin.x - 98.dp.toPx(), origin.y + 82.dp.toPx())
                            )
                            drawLine(
                                color = palette.roadMajor.copy(alpha = 0.55f),
                                start = Offset(0f, origin.y - 24.dp.toPx()),
                                end = Offset(size.width, origin.y + 38.dp.toPx()),
                                strokeWidth = 3.5.dp.toPx()
                            )
                            drawLine(
                                color = palette.roadMinor.copy(alpha = 0.65f),
                                start = Offset(origin.x - 16.dp.toPx(), 0f),
                                end = Offset(origin.x + 28.dp.toPx(), size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }

                        // Live Mapbox Raster Tiles (512px @2x Styles API via Coil) when token is present
                        if (mapboxRepository.hasLiveToken()) {
                            val (centerTileX, centerTileY) = MapboxTileProjection.latLonToTileXY(
                                animatedLat.toDouble(),
                                animatedLon.toDouble(),
                                tileZoom
                            )
                            val n = 1 shl tileZoom
                            val renderedTileSizePx = tileSizePx * scaleFactor
                            for (dx in -1..1) {
                                for (dy in -1..1) {
                                    val tx = centerTileX + dx
                                    val ty = centerTileY + dy
                                    if (ty in 0 until n) {
                                        val tileLeftWx = tx.toDouble() / n.toDouble()
                                        val tileTopWy = ty.toDouble() / n.toDouble()
                                        val screenOffsetX = ((tileLeftWx - centerWx) * worldPx + widthPx / 2.0).roundToInt()
                                        val screenOffsetY = ((tileTopWy - centerWy) * worldPx * tiltScale + heightPx / 2.0).roundToInt()
                                        val tileUrl = mapboxRepository.buildRasterTileUrl(tileZoom, tx, ty, resolvedTheme)
                                        if (tileUrl != null) {
                                            AsyncImage(
                                                model = tileUrl,
                                                contentDescription = null,
                                                contentScale = ContentScale.FillBounds,
                                                modifier = Modifier
                                                    .offset { IntOffset(screenOffsetX, screenOffsetY) }
                                                    .size(with(density) { renderedTileSizePx.toDp() })
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Privacy Halo Circle + Route Polylines
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val haloCenter = projectToScreen(account.latitude, account.longitude)
                            val metersPerPixel = (156543.03392 * cos(Math.toRadians(account.latitude))) /
                                2.0.pow(animatedZoom.toDouble())
                            val radiusPx = ((filters.radiusKm * 1000.0) / metersPerPixel.coerceAtLeast(1.0)).toFloat()
                                .coerceIn(34.dp.toPx(), size.minDimension * 0.45f)

                            // Privacy zone fill + pulsing outer ring
                            drawCircle(
                                color = OrynTerracotta.copy(alpha = 0.12f),
                                radius = radiusPx,
                                center = haloCenter
                            )
                            drawCircle(
                                color = OrynTerracotta.copy(alpha = 0.45f),
                                radius = radiusPx * pulseFraction,
                                center = haloCenter,
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                )
                            )
                            // User center privacy beacon (not raw GPS pin)
                            drawCircle(
                                color = OrynEspresso,
                                radius = 9.dp.toPx(),
                                center = haloCenter
                            )
                            drawCircle(
                                color = OrynCream,
                                radius = 4.dp.toPx(),
                                center = haloCenter
                            )

                            // Route alternative dashed line + primary route line
                            if (activeRoute != null && activeRoute.coordinates.size >= 2) {
                                activeRoute.alternatives.forEach { alt ->
                                    if (alt.coordinates.size >= 2) {
                                        val altPath = Path()
                                        alt.coordinates.forEachIndexed { i, (lat, lon) ->
                                            val pt = projectToScreen(lat, lon)
                                            if (i == 0) altPath.moveTo(pt.x, pt.y) else altPath.lineTo(pt.x, pt.y)
                                        }
                                        drawPath(
                                            path = altPath,
                                            color = OrynAmber.copy(alpha = 0.7f),
                                            style = Stroke(
                                                width = 3.5.dp.toPx(),
                                                cap = StrokeCap.Round,
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                            )
                                        )
                                    }
                                }
                                val routePath = Path()
                                activeRoute.coordinates.forEachIndexed { i, (lat, lon) ->
                                    val pt = projectToScreen(lat, lon)
                                    if (i == 0) routePath.moveTo(pt.x, pt.y) else routePath.lineTo(pt.x, pt.y)
                                }
                                drawPath(
                                    path = routePath,
                                    color = OrynEspresso,
                                    style = Stroke(
                                        width = 5.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        // 2. Clustered Interactive Markers (Minimum 48dp touch targets)
                        clusters.forEach { cluster ->
                            val pos = projectToScreen(cluster.centerLat, cluster.centerLon)
                            if (pos.x in -60f..(widthPx + 60f) && pos.y in -60f..(heightPx + 60f)) {
                                val markerSizePx = with(density) { 48.dp.toPx() }
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (pos.x - markerSizePx / 2f).roundToInt(),
                                                (pos.y - markerSizePx / 2f).roundToInt()
                                            )
                                        }
                                        .size(48.dp)
                                        .clickable {
                                            selection = when {
                                                cluster.isSingleProfile ->
                                                    MapMarkerSelection.ProfileSelection(cluster.profiles.first())
                                                cluster.isSingleVenue ->
                                                    MapMarkerSelection.VenueSelection(cluster.venues.first())
                                                else -> {
                                                    if (targetZoom < 14.5f) {
                                                        cameraLat = cluster.centerLat.toFloat()
                                                        cameraLon = cluster.centerLon.toFloat()
                                                        targetZoom = (targetZoom + 1.8f).coerceAtMost(15.5f)
                                                    }
                                                    MapMarkerSelection.ClusterSelection(cluster)
                                                }
                                            }
                                        }
                                        .testTag("map_cluster_${cluster.clusterId}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        cluster.isSingleProfile -> {
                                            val profile = cluster.profiles.first()
                                            val isSelected = (selection as? MapMarkerSelection.ProfileSelection)?.profile?.userId == profile.userId
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isSelected) OrynTerracotta else OrynEspresso,
                                                border = BorderStroke(2.dp, OrynCream),
                                                shadowElevation = 4.dp,
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    val img = remember(profile.photoUrl) { resolveOrynImageModel(profile.photoUrl) }
                                                    if (img != null) {
                                                        AsyncImage(
                                                            model = img,
                                                            contentDescription = "${profile.displayName} area pin",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                                        )
                                                    } else {
                                                        Text(
                                                            text = profile.displayName.take(1).uppercase(),
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = OrynCream
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        cluster.isSingleVenue -> {
                                            val venue = cluster.venues.first()
                                            val isSaved = account.favoriteVenues.any { it.venueId == venue.id }
                                            val isSelected = (selection as? MapMarkerSelection.VenueSelection)?.venue?.id == venue.id
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = when {
                                                    isSelected -> OrynEspresso
                                                    isSaved -> OrynAmber
                                                    venue.category == VenueCategory.PARK -> OrynSage
                                                    else -> OrynCream
                                                },
                                                border = BorderStroke(1.5.dp, OrynEspresso),
                                                shadowElevation = 3.dp,
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = when (venue.category) {
                                                            VenueCategory.CAFE -> Icons.Filled.Coffee
                                                            VenueCategory.RESTAURANT -> Icons.Filled.Restaurant
                                                            VenueCategory.PARK -> Icons.Filled.Park
                                                            VenueCategory.ENTERTAINMENT -> Icons.Filled.TheaterComedy
                                                            VenueCategory.EVENT -> Icons.Outlined.AutoAwesome
                                                        },
                                                        contentDescription = "${venue.name} venue pin",
                                                        tint = if (isSelected || venue.category == VenueCategory.PARK || isSaved) OrynCream else OrynEspresso,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }

                                        else -> {
                                            Surface(
                                                shape = CircleShape,
                                                color = OrynTerracotta,
                                                border = BorderStroke(2.dp, OrynCream),
                                                shadowElevation = 5.dp,
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "${cluster.totalCount}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = OrynCream
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Empty state notice when filters hide all pins
                        if (clusters.isEmpty() && !isLoadingVenues) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.overlayCard,
                                border = BorderStroke(1.dp, OrynOutline),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No pins match current map layers or filters",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.overlayText
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(
                                        onClick = {
                                            onUpdateFilters(MapDiscoveryFilters(radiusKm = 120, minAge = 18, maxAge = 65))
                                        }
                                    ) {
                                        Text("Expand Map Filters", color = OrynTerracotta)
                                    }
                                }
                            }
                        }

                        // Map Top-Left Privacy & Live Counts Pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.overlayCard,
                            border = BorderStroke(1.dp, OrynOutline),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isLoadingVenues || isLoadingRoute) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.8.dp,
                                        color = OrynTerracotta
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = OrynSage,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = "${visibleProfiles.size} matches • ${visibleVenues.size} places • ${account.cityName} halo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.overlayText
                                )
                            }
                        }

                        // Map Right Controls: Compass Reset, Tilt Toggle, Zoom +/-, Re-center FAB
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.overlayCard,
                                border = BorderStroke(1.dp, OrynOutline)
                            ) {
                                Column {
                                    IconButton(
                                        onClick = {
                                            targetRotationDeg = 0f
                                            targetTiltDeg = if (targetTiltDeg > 1f) 0f else 28f
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("map_compass_tilt_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CompassCalibration,
                                            contentDescription = "Reset compass and toggle 3D tilt",
                                            tint = palette.overlayText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { targetZoom = (targetZoom + 1.2f).coerceAtMost(16.5f) },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("map_zoom_in_button")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = palette.overlayText)
                                    }
                                    IconButton(
                                        onClick = { targetZoom = (targetZoom - 1.2f).coerceAtLeast(3.5f) },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("map_zoom_out_button")
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = palette.overlayText)
                                    }
                                }
                            }
                        }

                        // Re-center + Refresh Viewport Controls (Bottom End)
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.overlayCard,
                                border = BorderStroke(1.dp, OrynOutline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onCameraSettled(cameraLat.toDouble(), cameraLon.toDouble(), filters.radiusKm)
                                    }
                                    .testTag("map_search_this_area_button")
                            ) {
                                Text(
                                    text = "Search this area",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.overlayText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }

                            SmallFloatingActionButton(
                                onClick = {
                                    cameraLat = account.latitude.toFloat()
                                    cameraLon = account.longitude.toFloat()
                                    targetZoom = 12.6f
                                    targetRotationDeg = 0f
                                    onCameraSettled(account.latitude, account.longitude, filters.radiusKm)
                                },
                                containerColor = OrynEspresso,
                                contentColor = OrynCream,
                                modifier = Modifier.testTag("map_recenter_fab")
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = "Re-center on my privacy halo")
                            }
                        }

                        // Active Route Banner (Bottom Start)
                        if (activeRoute != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = OrynEspresso,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${activeRoute.travelMode.label}: ${activeRoute.etaMinutes} min (${activeRoute.distanceLabel})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OrynCream
                                    )
                                    Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OrynTerracottaSoft,
                                        modifier = Modifier.clickable { onClearRoute() }
                                    )
                                }
                            }
                        }
                    }
                }

                // Wide tablet supporting pane for selected marker
                if (isWidePane && selection != null) {
                    Box(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                    ) {
                        MapSelectionDetailCard(
                            selection = selection!!,
                            account = account,
                            myProfile = myProfile,
                            venues = visibleVenues,
                            activeRoute = activeRoute,
                            selectedTravelMode = selectedTravelMode,
                            connectedMatchIdByPartner = connectedMatchIdByPartner,
                            onDismiss = { selection = null },
                            onOpenProfile = onOpenFullProfile,
                            onConnectProfile = onConnectProfile,
                            onOpenChat = onOpenChat,
                            onReportAndBlock = onReportAndBlock,
                            onToggleFavoriteVenue = onToggleFavoriteVenue,
                            onPreviewRoute = onPreviewRoute,
                            onPlanDateWithMatch = { venue, targetProfile ->
                                dateProposalTarget = venue to targetProfile
                            },
                            onSelectVenueFromCluster = { venue ->
                                selection = MapMarkerSelection.VenueSelection(venue)
                            },
                            onSelectProfileFromCluster = { prof ->
                                selection = MapMarkerSelection.ProfileSelection(prof)
                            }
                        )
                    }
                }
            }
        }
    }

    // Compact Phone Selection Sheet
    val currentSelection = selection
    if (currentSelection != null) {
        BoxWithConstraints {
            if (maxWidth < 720.dp) {
                MapSelectionBottomSheet(
                    selection = currentSelection,
                    account = account,
                    myProfile = myProfile,
                    venues = visibleVenues,
                    activeRoute = activeRoute,
                    selectedTravelMode = selectedTravelMode,
                    connectedMatchIdByPartner = connectedMatchIdByPartner,
                    onDismiss = { selection = null },
                    onOpenProfile = onOpenFullProfile,
                    onConnectProfile = onConnectProfile,
                    onOpenChat = onOpenChat,
                    onReportAndBlock = onReportAndBlock,
                    onToggleFavoriteVenue = onToggleFavoriteVenue,
                    onPreviewRoute = onPreviewRoute,
                    onPlanDateWithMatch = { venue, targetProfile ->
                        dateProposalTarget = venue to targetProfile
                    },
                    onSelectVenueFromCluster = { venue ->
                        selection = MapMarkerSelection.VenueSelection(venue)
                    },
                    onSelectProfileFromCluster = { prof ->
                        selection = MapMarkerSelection.ProfileSelection(prof)
                    }
                )
            }
        }
    }

    if (showFilterModal) {
        MapDiscoveryFilterSheet(
            filters = filters,
            mapDiscoveryEnabled = account.mapDiscoveryEnabled,
            onToggleMapOptIn = onToggleMapOptIn,
            onApply = { updated ->
                onUpdateFilters(updated)
                showFilterModal = false
            },
            onDismiss = { showFilterModal = false }
        )
    }

    val proposal = dateProposalTarget
    if (proposal != null) {
        DatePlanProposalSheet(
            venue = proposal.first,
            preselectedPartner = proposal.second,
            myUid = account.userId,
            matches = matches,
            onDismiss = { dateProposalTarget = null },
            onSendDatePlan = { match, timeLabel, note ->
                onProposeDateInMatch(match, proposal.first, timeLabel, note)
                dateProposalTarget = null
            },
            onConnectFirst = { target ->
                dateProposalTarget = null
                onConnectProfile(target)
            }
        )
    }
}
