package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.model.MapboxPlace
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.oryn.app.core.util.GeohashHelper
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapboxRadiusPickerCard(
    latitude: Double,
    longitude: Double,
    cityName: String,
    neighborhoodName: String,
    radiusKm: Long,
    locationPrecision: String,
    reachMode: String,
    priorityOrder: String = "local_first",
    selectedCountries: List<String> = listOf("GBR", "CAN", "USA"),
    selectedSubregions: List<String> = listOf("London & South East"),
    hasLiveMapboxToken: Boolean,
    staticMapUrl: String?,
    searchResults: List<MapboxPlace>,
    isSearching: Boolean,
    onSearchQuery: (String) -> Unit,
    onSelectPlace: (MapboxPlace) -> Unit,
    onRequestGps: () -> Unit,
    onRadiusChanged: (Long) -> Unit,
    onCoordinatesPan: (Double, Double) -> Unit,
    onPrecisionChanged: (String) -> Unit,
    onReachModeChanged: (String) -> Unit,
    onPriorityOrderChanged: (String) -> Unit = {},
    onToggleCountry: (String) -> Unit = {},
    onToggleSubregion: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchText by remember { mutableStateOf("") }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }
    var showWorldwideModal by remember { mutableStateOf(false) }

    val geohash5 = remember(latitude, longitude) {
        GeohashHelper.encode(latitude, longitude, precision = 5)
    }
    val distanceMiles = remember(radiusKm) { ((radiusKm / 1.609).roundToInt()).coerceIn(2, 120) }

    OrynEditorialCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PRIVACY HALO & GEOGRAPHIC REACH",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when (locationPrecision) {
                            "city" -> cityName.ifBlank { "Select Location" }
                            "regional", "commute" -> "$neighborhoodName + Commute, $cityName"
                            else -> "$neighborhoodName, $cityName"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = OrynInk
                    )
                }
                IconButton(
                    onClick = onRequestGps,
                    modifier = Modifier
                        .testTag("gps_locate_button")
                        .minimumInteractiveComponentSize()
                        .background(OrynLinen, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = "Center GPS privacy halo",
                        tint = OrynEspresso
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    onSearchQuery(it)
                },
                placeholder = { Text("Search neighborhood or city...", style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search locations", tint = OrynUmber) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrynEspresso,
                    unfocusedBorderColor = OrynOutline,
                    focusedContainerColor = OrynCream,
                    unfocusedContainerColor = OrynCream
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mapbox_search_input")
            )

            if (isSearching) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Resolving regional coordinates...",
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynMutedTaupe
                )
            }

            if (searchText.isNotBlank() && searchResults.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    searchResults.take(3).forEach { place ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    searchText = ""
                                    panOffsetX = 0f
                                    panOffsetY = 0f
                                    onSelectPlace(place)
                                },
                            color = OrynLinen,
                            border = BorderStroke(1.dp, OrynOutline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = place.placeName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive Privacy Halo Map Preview
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(OrynLinen)
                    .border(1.dp, OrynOutline, RoundedCornerShape(16.dp))
                    .pointerInput(latitude, longitude) {
                        detectDragGestures(
                            onDragEnd = {
                                val deltaLat = (panOffsetY / 900f).toDouble()
                                val deltaLon = (-panOffsetX / 900f).toDouble()
                                if (deltaLat != 0.0 || deltaLon != 0.0) {
                                    onCoordinatesPan(
                                        (latitude + deltaLat).coerceIn(-85.0, 85.0),
                                        (longitude + deltaLon).coerceIn(-180.0, 180.0)
                                    )
                                }
                                panOffsetX = 0f
                                panOffsetY = 0f
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            panOffsetX = (panOffsetX + dragAmount.x).coerceIn(-60f, 60f)
                            panOffsetY = (panOffsetY + dragAmount.y).coerceIn(-60f, 60f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val step = 34.dp.toPx()
                    var x = (panOffsetX % step)
                    while (x < w) {
                        drawLine(OrynSand, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                        x += step
                    }
                    var y = (panOffsetY % step)
                    while (y < h) {
                        drawLine(OrynSand, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                        y += step
                    }
                }

                if (staticMapUrl != null && hasLiveMapboxToken) {
                    AsyncImage(
                        model = staticMapUrl,
                        contentDescription = "Mapbox preview centered on $cityName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val center = Offset(w / 2f + panOffsetX * 0.4f, h / 2f + panOffsetY * 0.4f)
                    val normalizedRadius = ((radiusKm.coerceIn(3L, 200L) - 3f) / 197f)
                    val outerRingPx = (minOf(w, h) * (0.22f + normalizedRadius * 0.24f))

                    // Outer discovery scope
                    drawCircle(
                        color = OrynTerracotta.copy(alpha = 0.12f),
                        radius = outerRingPx,
                        center = center
                    )
                    drawCircle(
                        color = OrynTerracotta,
                        radius = outerRingPx,
                        center = center,
                        style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f))
                    )
                    // Inner 2.4km geohash privacy halo
                    drawCircle(
                        color = OrynEspresso.copy(alpha = 0.22f),
                        radius = 22.dp.toPx(),
                        center = center
                    )
                    drawCircle(color = OrynCream, radius = 8.dp.toPx(), center = center)
                    drawCircle(color = OrynEspresso, radius = 5.dp.toPx(), center = center)
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = OrynAlabaster.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, OrynOutline)
                ) {
                    Text(
                        text = "Geohash $geohash5 (~2.4km privacy halo) • ${distanceMiles}mi scope",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Zone Presets
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                mapboxPresetCities().forEach { place ->
                    val isCurrent = place.cityName.equals(cityName, ignoreCase = true)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectPlace(place) },
                        color = if (isCurrent) OrynTerracottaSoft else OrynCream,
                        border = BorderStroke(1.dp, if (isCurrent) OrynTerracotta else OrynOutline)
                    ) {
                        Text(
                            text = place.cityName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrent) OrynTerracotta else OrynInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Milestone Distance Slider (2m, 15m, 30m, 50m, 100m+)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Distance Milestones",
                    style = MaterialTheme.typography.titleSmall,
                    color = OrynInk
                )
                Text(
                    text = if (distanceMiles >= 100) "100+ mi ($radiusKm km)" else "$distanceMiles mi ($radiusKm km)",
                    style = MaterialTheme.typography.titleSmall,
                    color = OrynTerracotta,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(5L to "2m", 24L to "15m", 48L to "30m", 80L to "50m", 160L to "100m+").forEach { (km, label) ->
                    val close = kotlin.math.abs(radiusKm - km) <= 5
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (close) OrynEspresso else OrynCream,
                        border = BorderStroke(1.dp, if (close) OrynEspresso else OrynOutline),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onRadiusChanged(km) }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (close) OrynCream else OrynInk,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 10.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            com.example.ui.screens.ThickHaloDistanceSlider(
                radiusKm = radiusKm,
                onRadiusKmChanged = onRadiusChanged,
                modifier = Modifier.testTag("mapbox_radius_slider")
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Geographic Reach & Sub-Regions",
                style = MaterialTheme.typography.titleSmall,
                color = OrynInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("local" to "Local", "regional" to "Regional", "worldwide" to "Worldwide").forEach { (key, label) ->
                    OrynSelectableChip(
                        label = label,
                        selected = reachMode == key,
                        onClick = { onReachModeChanged(key) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("London & South East", "Oxford & Cambridge", "New York Metro", "Ontario", "Dubai").forEach { sub ->
                    OrynSelectableChip(
                        label = sub,
                        selected = sub in selectedSubregions,
                        onClick = { onToggleSubregion(sub) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OrynOutlinedButton(
                text = "Worldwide Countries (${selectedCountries.size} selected)",
                leadingIcon = Icons.Filled.Public,
                onClick = { showWorldwideModal = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worldwide_countries_button")
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynSelectableChip(
                    label = "Local First Priority",
                    selected = priorityOrder == "local_first",
                    onClick = { onPriorityOrderChanged("local_first") },
                    modifier = Modifier.weight(1f)
                )
                OrynSelectableChip(
                    label = "Global First Priority",
                    selected = priorityOrder == "global_first",
                    onClick = { onPriorityOrderChanged("global_first") },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = OrynCream,
                border = BorderStroke(1.dp, OrynOutline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Neighborhood-Level Masking",
                                style = MaterialTheme.typography.titleSmall,
                                color = OrynInk
                            )
                            Text(
                                text = "Displays masked ~2.4km geohash halo; raw GPS stays private.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber
                            )
                        }
                    }
                    Switch(
                        checked = locationPrecision == "neighborhood",
                        onCheckedChange = { checked ->
                            onPrecisionChanged(if (checked) "neighborhood" else "city")
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OrynCream,
                            checkedTrackColor = OrynEspresso,
                            uncheckedThumbColor = OrynUmber,
                            uncheckedTrackColor = OrynSand
                        )
                    )
                }
            }
        }
    }

    if (showWorldwideModal) {
        OrynCountryPickerSheet(
            title = "Worldwide Reach Countries (${OrynCountriesCatalog.allCountries.size})",
            selectedIsoCodes = selectedCountries.toSet(),
            multiSelect = true,
            onDismiss = { showWorldwideModal = false },
            onSelectCountry = { country -> onToggleCountry(country.iso3) }
        )
    }
}

private fun mapboxPresetCities(): List<MapboxPlace> = listOf(
    MapboxPlace("Marylebone, London, United Kingdom", "London", "Marylebone", 51.5203, -0.1554),
    MapboxPlace("SoHo, New York, United States", "New York", "SoHo", 40.7233, -74.0030),
    MapboxPlace("DIFC, Dubai, United Arab Emirates", "Dubai", "DIFC", 25.2116, 55.2816),
    MapboxPlace("Yorkville, Toronto, Canada", "Toronto", "Yorkville", 43.6709, -79.3933)
)
