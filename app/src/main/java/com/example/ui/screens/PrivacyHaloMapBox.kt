package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MapboxLocationRepository
import com.example.data.MapboxTileProjection
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.location.LocationPrivacyEngine
import com.example.domain.location.MapClusterEngine
import com.example.domain.model.ConnectionLike
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MapClusterNode
import com.example.domain.model.MapStyleTheme
import com.example.domain.model.UserAccount
import com.example.ui.components.OrynAvatarCircle
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynTagPill
import com.example.ui.components.resolveOrynImageModel
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynSurfacePure
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import com.oryn.app.core.util.GeohashHelper
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

@Composable
internal fun PrivacyHaloPartnerMapBox(
    centerLat: Double,
    centerLon: Double,
    radiusKm: Long,
    distanceMiles: Int,
    profiles: List<DiscoveryProfile>,
    mapboxRepository: MapboxLocationRepository,
    onCameraSettled: (Double, Double) -> Unit,
    onSelectPartner: (DiscoveryProfile) -> Unit,
    onSelectCluster: (MapClusterNode) -> Unit,
    modifier: Modifier = Modifier
) {
    var cameraLat by remember(centerLat, centerLon) { mutableFloatStateOf(centerLat.toFloat()) }
    var cameraLon by remember(centerLat, centerLon) { mutableFloatStateOf(centerLon.toFloat()) }
    var mapZoom by remember { mutableFloatStateOf(11.5f) }

    LaunchedEffect(centerLat, centerLon) {
        cameraLat = centerLat.toFloat()
        cameraLon = centerLon.toFloat()
    }

    val geohash5 = remember(centerLat, centerLon) {
        GeohashHelper.encode(centerLat, centerLon, precision = 5)
    }

    val clusters = remember(profiles, mapZoom) {
        MapClusterEngine.clusterMarkers(
            profiles = profiles,
            venues = emptyList(),
            zoom = mapZoom.toDouble()
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(OrynLinen)
            .border(1.dp, OrynOutline, RoundedCornerShape(16.dp))
            .clipToBounds()
            .testTag("privacy_halo_mapbox_preview")
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val tileZoom = floor(mapZoom).toInt().coerceIn(3, 16)
        val tileSizePx = with(density) { 256.dp.toPx() }
        val scaleFactor = 2.0.pow((mapZoom - tileZoom).toDouble()).toFloat()
        val worldPx = (tileSizePx * (1 shl tileZoom) * scaleFactor).toDouble()
        val (centerWx, centerWy) = MapboxTileProjection.latLonToNormalizedWorld(
            cameraLat.toDouble(),
            cameraLon.toDouble()
        )

        fun projectToScreen(lat: Double, lon: Double): Offset {
            val (wx, wy) = MapboxTileProjection.latLonToNormalizedWorld(lat, lon)
            var dWx = wx - centerWx
            if (dWx > 0.5) dWx -= 1.0
            if (dWx < -0.5) dWx += 1.0
            val dWy = wy - centerWy
            return Offset(
                x = widthPx / 2f + (dWx * worldPx).toFloat(),
                y = heightPx / 2f + (dWy * worldPx).toFloat()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(mapZoom, widthPx, heightPx) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (mapZoom + ln(gestureZoom.toDouble()).toFloat() / ln(2.0).toFloat())
                            .coerceIn(4f, 15.5f)
                        mapZoom = nextZoom
                        val nextTileZoom = floor(nextZoom).toInt().coerceIn(3, 16)
                        val nextScale = 2.0.pow((nextZoom - nextTileZoom).toDouble())
                        val curWorldPx = tileSizePx * (1 shl nextTileZoom) * nextScale
                        val (cWx, cWy) = MapboxTileProjection.latLonToNormalizedWorld(
                            cameraLat.toDouble(),
                            cameraLon.toDouble()
                        )
                        val (nLat, nLon) = MapboxTileProjection.normalizedWorldToLatLon(
                            cWx - pan.x / curWorldPx,
                            cWy - pan.y / curWorldPx
                        )
                        cameraLat = nLat.toFloat()
                        cameraLon = nLon.toFloat()
                        onCameraSettled(nLat, nLon)
                    }
                }
        ) {
            // Subtle stylized light cartography grid fallback while tiles load or offline
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 36.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(OrynSand.copy(alpha = 0.7f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(OrynSand.copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    y += step
                }
            }

            // Live Mapbox Raster Tiles (Styles API light-v11)
            if (mapboxRepository.hasLiveToken()) {
                val (centerTileX, centerTileY) = MapboxTileProjection.latLonToTileXY(
                    cameraLat.toDouble(),
                    cameraLon.toDouble(),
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
                            val offsetX = ((tileLeftWx - centerWx) * worldPx + widthPx / 2.0).roundToInt()
                            val offsetY = ((tileTopWy - centerWy) * worldPx + heightPx / 2.0).roundToInt()
                            val tileUrl = mapboxRepository.buildRasterTileUrl(tileZoom, tx, ty, MapStyleTheme.AUTUMN_LIGHT)
                            if (tileUrl != null) {
                                AsyncImage(
                                    model = tileUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier
                                        .offset { IntOffset(offsetX, offsetY) }
                                        .size(with(density) { renderedTileSizePx.toDp() })
                                )
                            }
                        }
                    }
                }
            }

            // Dashed Privacy Halo & Center Privacy Beacon
            Canvas(modifier = Modifier.fillMaxSize()) {
                val haloCenter = projectToScreen(centerLat, centerLon)
                val normalizedRadius = ((radiusKm.coerceIn(5L, 160L) - 5f) / 155f)
                val outerRingPx = minOf(size.width, size.height) * (0.24f + normalizedRadius * 0.22f)

                drawCircle(
                    color = OrynTerracotta.copy(alpha = 0.12f),
                    radius = outerRingPx,
                    center = haloCenter
                )
                drawCircle(
                    color = OrynTerracotta,
                    radius = outerRingPx,
                    center = haloCenter,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )
                drawCircle(
                    color = OrynEspresso.copy(alpha = 0.20f),
                    radius = 22.dp.toPx(),
                    center = haloCenter
                )
                drawCircle(color = OrynCream, radius = 8.dp.toPx(), center = haloCenter)
                drawCircle(color = OrynEspresso, radius = 5.dp.toPx(), center = haloCenter)
            }

            // Dating partner pins inside Privacy Halo (strictly mutually eligible dating profiles)
            clusters.forEach { cluster ->
                val pos = projectToScreen(cluster.centerLat, cluster.centerLon)
                if (pos.x in -48f..(widthPx + 48f) && pos.y in -48f..(heightPx + 48f)) {
                    val touchPx = with(density) { 48.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pos.x - touchPx / 2f).roundToInt(),
                                    (pos.y - touchPx / 2f).roundToInt()
                                )
                            }
                            .size(48.dp)
                            .clickable {
                                if (cluster.isSingleProfile) {
                                    onSelectPartner(cluster.profiles.first())
                                } else if (mapZoom < 13.5f) {
                                    cameraLat = cluster.centerLat.toFloat()
                                    cameraLon = cluster.centerLon.toFloat()
                                    mapZoom = (mapZoom + 1.5f).coerceAtMost(14.5f)
                                    onSelectCluster(cluster)
                                } else {
                                    onSelectCluster(cluster)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (cluster.isSingleProfile) {
                            val partner = cluster.profiles.first()
                            val img = remember(partner.photoUrl) { resolveOrynImageModel(partner.photoUrl) }
                            Surface(
                                shape = CircleShape,
                                color = OrynEspresso,
                                border = BorderStroke(1.8.dp, OrynCream),
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (img != null) {
                                        AsyncImage(
                                            model = img,
                                            contentDescription = "${partner.displayName} area pin",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        Text(
                                            text = partner.displayName.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OrynCream
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = OrynTerracotta,
                                border = BorderStroke(1.8.dp, OrynCream),
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${cluster.profiles.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OrynCream,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating Top-Left Geohash & Scope Badge (matches screenshot)
            val scopeLabel = if (distanceMiles >= 100) "100+mi" else "${distanceMiles}mi"
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(14.dp),
                color = OrynAlabaster.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, OrynOutline)
            ) {
                Text(
                    text = "Geohash $geohash5 (~2.4km privacy halo) • $scopeLabel scope",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynInk,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
internal fun ThickHaloDistanceSlider(
    radiusKm: Long,
    onRadiusKmChanged: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val minKm = 5f
    val maxKm = 160f
    val clamped = radiusKm.toFloat().coerceIn(minKm, maxKm)
    val fraction = ((clamped - minKm) / (maxKm - minKm)).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val nextKm = (minKm + frac * (maxKm - minKm)).roundToLong().coerceIn(5L, 160L)
                    onRadiusKmChanged(nextKm)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val nextKm = (minKm + frac * (maxKm - minKm)).roundToLong().coerceIn(5L, 160L)
                    onRadiusKmChanged(nextKm)
                }
            }
            .testTag("halo_reach_radius_slider"),
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidth = maxWidth
        val thumbWidth = 4.5.dp
        val activeWidth = (totalWidth - thumbWidth) * fraction

        // Inactive rounded track with subtle end dot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFEEE5DC))
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(OrynEspresso)
            )
        }

        // Active filled bar
        Box(
            modifier = Modifier
                .width(activeWidth.coerceAtLeast(8.dp))
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(OrynEspresso)
        )

        // Vertical pill thumb matching screenshot
        Box(
            modifier = Modifier
                .offset(x = (totalWidth - thumbWidth) * fraction)
                .width(thumbWidth)
                .height(32.dp)
                .clip(RoundedCornerShape(50))
                .background(OrynEspresso)
        )
    }
}

@Composable
internal fun HaloPillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) OrynEspresso else OrynSurfacePure,
        border = BorderStroke(1.dp, if (selected) OrynEspresso else OrynOutline),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OrynCream else OrynInk,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PrivacyHaloPartnerMatchOverlays(
    draftAccount: UserAccount,
    effectiveMyProfile: DiscoveryProfile,
    connectedMap: Map<String, String>,
    incomingMap: Map<String, ConnectionLike>,
    inspectedProfile: DiscoveryProfile?,
    selectedCluster: MapClusterNode?,
    connectDialogTarget: DiscoveryProfile?,
    connectNoteDraft: String,
    onDismissPreview: () -> Unit,
    onDismissCluster: () -> Unit,
    onPickFromCluster: (DiscoveryProfile) -> Unit,
    onConnectNoteChange: (String) -> Unit,
    onDismissConnectDialog: () -> Unit,
    onConfirmConnect: (DiscoveryProfile, String) -> Unit,
    onTriggerPartnerConnect: (DiscoveryProfile) -> Unit,
    onOpenChat: (String) -> Unit
) {
    if (selectedCluster != null) {
        ModalBottomSheet(
            onDismissRequest = onDismissCluster,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = OrynCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${selectedCluster.profiles.size} Compatible Partners Nearby",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OrynEspresso
                )
                selectedCluster.profiles.forEach { partner ->
                    val eval = remember(partner.userId, draftAccount, effectiveMyProfile) {
                        OrynCompatibilityEngine.evaluate(draftAccount, effectiveMyProfile, partner)
                    }
                    OrynEditorialCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPickFromCluster(partner) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OrynAvatarCircle(name = partner.displayName, photoUrl = partner.photoUrl, sizeDp = 46)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${partner.displayName}, ${partner.age}", style = MaterialTheme.typography.titleSmall, color = OrynEspresso)
                                Text(
                                    text = LocationPrivacyEngine.displayNeighborhoodFor(partner),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynUmber
                                )
                            }
                            OrynTagPill(
                                text = "${eval.scorePercent}% Match",
                                containerColor = OrynSageSoft,
                                contentColor = OrynSage
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (inspectedProfile != null) {
        val eval = remember(inspectedProfile.userId, draftAccount, effectiveMyProfile) {
            OrynCompatibilityEngine.evaluate(draftAccount, effectiveMyProfile, inspectedProfile)
        }
        val connectedMatchId = connectedMap[inspectedProfile.userId]
        val likedYouFirst = incomingMap.containsKey(inspectedProfile.userId)

        ModalBottomSheet(
            onDismissRequest = onDismissPreview,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = OrynCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DiscoveryProfileCard(
                    profile = inspectedProfile,
                    distanceKm = inspectedProfile.distanceKmFrom(draftAccount.latitude, draftAccount.longitude),
                    evaluation = eval,
                    likedYouFirst = likedYouFirst
                )
                if (connectedMatchId != null) {
                    OrynPrimaryButton(
                        text = "Open Chat with ${inspectedProfile.displayName}",
                        leadingIcon = Icons.Outlined.ChatBubbleOutline,
                        containerColor = OrynSage,
                        onClick = {
                            onDismissPreview()
                            onOpenChat(connectedMatchId)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OrynPrimaryButton(
                        text = if (likedYouFirst) "Accept & Connect" else "Connect with ${inspectedProfile.displayName}",
                        leadingIcon = Icons.Filled.Favorite,
                        onClick = {
                            onDismissPreview()
                            onTriggerPartnerConnect(inspectedProfile)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (connectDialogTarget != null) {
        AlertDialog(
            onDismissRequest = onDismissConnectDialog,
            containerColor = OrynCream,
            title = {
                Text(
                    text = "Connect with ${connectDialogTarget.displayName}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OrynEspresso
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (connectDialogTarget.promptQuestion.isNotBlank()) {
                        Text(connectDialogTarget.promptQuestion, style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                    }
                    Text(
                        text = "A brief, genuine opening line creates space for a meaningful reply.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                    OutlinedTextField(
                        value = connectNoteDraft,
                        onValueChange = { onConnectNoteChange(it.take(300)) },
                        placeholder = { Text("Share what resonated with you...") },
                        minLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OrynEspresso,
                            unfocusedBorderColor = OrynOutline,
                            focusedContainerColor = OrynAlabaster,
                            unfocusedContainerColor = OrynAlabaster
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("halo_connect_note_input")
                    )
                }
            },
            confirmButton = {
                OrynPrimaryButton(
                    text = "Send Intention",
                    onClick = { onConfirmConnect(connectDialogTarget, connectNoteDraft) },
                    modifier = Modifier.testTag("halo_confirm_connect_button")
                )
            },
            dismissButton = {
                TextButton(onClick = onDismissConnectDialog) {
                    Text("Cancel", color = OrynUmber)
                }
            }
        )
    }
}
