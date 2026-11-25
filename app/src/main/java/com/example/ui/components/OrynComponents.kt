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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.MapboxPlace
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import kotlin.math.roundToLong

@Composable
fun OrynPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    containerColor: Color = OrynEspresso,
    contentColor: Color = OrynCream
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.45f),
            disabledContentColor = contentColor.copy(alpha = 0.8f)
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(52.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
        } else {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun OrynOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, OrynOutline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = OrynAlabaster,
            contentColor = OrynEspresso
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(52.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = OrynTerracotta
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun OrynEditorialCard(
    modifier: Modifier = Modifier,
    containerColor: Color = OrynAlabaster,
    borderColor: Color = OrynOutline,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        content()
    }
}

@Composable
fun OrynSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = if (selected) OrynEspresso else OrynAlabaster,
        border = BorderStroke(1.dp, if (selected) OrynEspresso else OrynOutline)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) OrynCream else OrynEspresso
            )
        }
    }
}

@Composable
fun OrynTagPill(
    text: String,
    containerColor: Color = OrynLinen,
    contentColor: Color = OrynEspresso,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, OrynOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
        }
    }
}

@Composable
fun OrynVerifiedBadge(
    label: String = "Identity Verified"
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OrynSageSoft,
        border = BorderStroke(1.dp, OrynSage.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = label,
                tint = OrynSage,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = OrynSage
            )
        }
    }
}

@Composable
fun OrynAvatarCircle(
    name: String,
    photoUrl: String,
    sizeDp: Int = 56
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(OrynTerracottaSoft)
            .border(1.dp, OrynOutline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl.isNotBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "$name photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = name.trim().take(1).uppercase().ifEmpty { "O" },
                style = MaterialTheme.typography.headlineSmall,
                color = OrynTerracotta,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun MapboxRadiusPickerCard(
    latitude: Double,
    longitude: Double,
    cityName: String,
    neighborhoodName: String,
    radiusKm: Long,
    locationPrecision: String,
    reachMode: String,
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
    modifier: Modifier = Modifier
) {
    var searchText by remember { mutableStateOf("") }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }

    OrynEditorialCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MAPBOX DISCOVERY ZONE",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (neighborhoodName.isNotBlank() && locationPrecision == "neighborhood") {
                            "$neighborhoodName, $cityName"
                        } else {
                            cityName.ifBlank { "Select Location" }
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = OrynEspresso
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
                        contentDescription = "Use current GPS location",
                        tint = OrynEspresso
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    onSearchQuery(it)
                },
                placeholder = { Text("Search city or neighborhood...", style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search locations",
                        tint = OrynUmber
                    )
                },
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
                    text = "Resolving Mapbox coordinates...",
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
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = OrynTerracotta,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = place.placeName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynEspresso,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive Mapbox Viewport + Discovery Radius Ring
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(OrynLinen)
                    .border(1.dp, OrynOutline, RoundedCornerShape(18.dp))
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
                // Editorial Cartographic Grid + Static Tile Layer + Discovery Radius Ring
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val step = 36.dp.toPx()
                    var x = (panOffsetX % step)
                    while (x < w) {
                        drawLine(
                            color = OrynSand,
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1.dp.toPx()
                        )
                        x += step
                    }
                    var y = (panOffsetY % step)
                    while (y < h) {
                        drawLine(
                            color = OrynSand,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        y += step
                    }
                }

                if (staticMapUrl != null) {
                    AsyncImage(
                        model = staticMapUrl,
                        contentDescription = "Mapbox map centered on $cityName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val center = Offset(w / 2f + panOffsetX * 0.4f, h / 2f + panOffsetY * 0.4f)

                    val normalizedRadius = ((radiusKm.coerceIn(5L, 250L) - 5f) / 245f)
                    val ringRadiusPx = (minOf(w, h) * (0.20f + normalizedRadius * 0.24f))

                    drawCircle(
                        color = OrynTerracotta.copy(alpha = 0.14f),
                        radius = ringRadiusPx,
                        center = center
                    )
                    drawCircle(
                        color = OrynTerracotta,
                        radius = ringRadiusPx,
                        center = center,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                    // Center pin halo & core
                    drawCircle(
                        color = OrynAlabaster,
                        radius = 9.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = OrynEspresso,
                        radius = 5.5.dp.toPx(),
                        center = center
                    )
                }

                // Coordinate + Radius Pill Overlay
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = OrynAlabaster.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, OrynOutline)
                ) {
                    Text(
                        text = String.format(
                            java.util.Locale.US,
                            "%.3f, %.3f • %d km radius",
                            latitude,
                            longitude,
                            radiusKm
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynEspresso,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                if (!hasLiveMapboxToken) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = OrynEspresso.copy(alpha = 0.86f)
                    ) {
                        Text(
                            text = "Add MAPBOX_ACCESS_TOKEN in Secrets for live Mapbox tiles",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrynCream,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Zone Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                            color = if (isCurrent) OrynTerracotta else OrynEspresso,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Radius Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Discovery Distance",
                    style = MaterialTheme.typography.titleSmall,
                    color = OrynEspresso
                )
                Text(
                    text = "$radiusKm km",
                    style = MaterialTheme.typography.titleSmall,
                    color = OrynTerracotta,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = radiusKm.toFloat().coerceIn(5f, 250f),
                onValueChange = { onRadiusChanged(it.roundToLong()) },
                valueRange = 5f..250f,
                colors = SliderDefaults.colors(
                    thumbColor = OrynEspresso,
                    activeTrackColor = OrynTerracotta,
                    inactiveTrackColor = OrynSand
                ),
                modifier = Modifier.testTag("mapbox_radius_slider")
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Reach Scope Pills
            Text(
                text = "Geographic Reach",
                style = MaterialTheme.typography.titleSmall,
                color = OrynEspresso
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("local" to "Local", "regional" to "Regional", "worldwide" to "Worldwide").forEach { (key, label) ->
                    OrynSelectableChip(
                        label = label,
                        selected = reachMode == key,
                        onClick = { onReachModeChanged(key) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Neighborhood Privacy Toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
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
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = OrynTerracotta,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Show neighborhood only",
                                style = MaterialTheme.typography.titleSmall,
                                color = OrynEspresso
                            )
                            Text(
                                text = "Exact street coordinates are never shared.",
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
}

private fun mapboxPresetCities(): List<MapboxPlace> = listOf(
    MapboxPlace("Marylebone, London, United Kingdom", "London", "Marylebone", 51.5225, -0.1546),
    MapboxPlace("SoHo, New York, United States", "New York", "SoHo", 40.7233, -74.0030),
    MapboxPlace("DIFC, Dubai, United Arab Emirates", "Dubai", "DIFC", 25.2116, 55.2816),
    MapboxPlace("Yorkville, Toronto, Canada", "Toronto", "Yorkville", 43.6709, -79.3933)
)
