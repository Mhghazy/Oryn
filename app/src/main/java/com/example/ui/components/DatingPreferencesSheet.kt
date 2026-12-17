package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DatingPreferenceCategory
import com.example.domain.model.DatingPreferences
import com.example.domain.model.DiscoveryProfile
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynSurfacePure
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import kotlin.math.roundToInt

@Composable
fun DatingPreferencesSummaryCard(
    preferences: DatingPreferences,
    onOpenPreferences: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "open_dating_preferences_button",
    minAge: Long? = null,
    maxAge: Long? = null
) {
    val activeSummary = remember(preferences, minAge, maxAge) {
        val activeLabels = buildList {
            if (minAge != null && maxAge != null) {
                add("Age: $minAge–$maxAge yrs")
            }
            DatingPreferenceCategory.entries.forEach { cat ->
                val summary = preferences.summaryFor(cat)
                if (summary != "No Preference") add("${cat.title}: $summary")
            }
        }
        if (activeLabels.isEmpty()) {
            "Age, height, hijab, ethnicity, family, lifestyle & education • No Preference"
        } else {
            activeLabels.take(2).joinToString(" • ") +
                if (activeLabels.size > 2) " (+${activeLabels.size - 2} more)" else ""
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OrynSurfacePure,
        border = BorderStroke(1.dp, OrynOutline),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenPreferences)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = OrynLinen,
                    border = BorderStroke(1.dp, OrynOutline),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = OrynTerracotta,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Partner & Marriage Preferences",
                            style = MaterialTheme.typography.titleSmall,
                            color = OrynInk,
                            fontWeight = FontWeight.SemiBold
                        )
                        val dealbreakers = preferences.dealbreakerCount()
                        if (dealbreakers > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = OrynTerracottaSoft
                            ) {
                                Text(
                                    text = "$dealbreakers dealbreaker${if (dealbreakers == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynTerracotta,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = activeSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Edit partner preferences",
                tint = OrynMutedTaupe
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatingPreferencesModalSheet(
    initialPreferences: DatingPreferences,
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    initialMinAge: Long = 25L,
    initialMaxAge: Long = 38L,
    showAgeWindow: Boolean = true,
    onSavePreferencesWithAge: ((DatingPreferences, Long, Long) -> Unit)? = null,
    onSavePreferences: (DatingPreferences) -> Unit = {}
) {
    var draftPreferences by remember(initialPreferences) { mutableStateOf(initialPreferences) }
    var draftMinAge by remember(initialMinAge) { mutableFloatStateOf(initialMinAge.toFloat().coerceIn(18f, 75f)) }
    var draftMaxAge by remember(initialMaxAge) { mutableFloatStateOf(initialMaxAge.toFloat().coerceIn(draftMinAge, 75f)) }
    var editingAgeWindow by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<DatingPreferenceCategory?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynSurfacePure,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .navigationBarsPadding()
        ) {
            // Top bar matching "× Dating preferences" screenshot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OrynSurfacePure)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dating_preferences_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close partner preferences",
                            tint = OrynInk
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Partner & Marriage Preferences",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 19.sp
                        ),
                        color = OrynInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val canReset = draftPreferences.configuredCount() > 0 ||
                    (showAgeWindow && (draftMinAge.roundToInt() != 25 || draftMaxAge.roundToInt() != 38))
                if (canReset) {
                    TextButton(
                        onClick = {
                            draftPreferences = DatingPreferences()
                            draftMinAge = 25f
                            draftMaxAge = 38f
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dating_preferences_reset_button")
                    ) {
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelLarge,
                            color = OrynTerracotta,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            HorizontalDivider(color = OrynOutline.copy(alpha = 0.75f))

            // Clean divided preference rows
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                if (showAgeWindow) {
                    PreferredAgeWindowRow(
                        minAge = draftMinAge.roundToInt(),
                        maxAge = draftMaxAge.roundToInt(),
                        onOpenEditor = { editingAgeWindow = true }
                    )
                    HorizontalDivider(
                        color = OrynOutline.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                DatingPreferenceCategory.entries.forEachIndexed { index, category ->
                    val summary = draftPreferences.summaryFor(category)
                    val isDealbreaker = draftPreferences.isDealbreaker(category)
                    DatingPreferenceRow(
                        category = category,
                        summary = summary,
                        isDealbreaker = isDealbreaker,
                        onOpenEditor = { editingCategory = category },
                        onToggleDealbreaker = {
                            draftPreferences = draftPreferences.withDealbreakerToggled(category)
                        }
                    )
                    if (index < DatingPreferenceCategory.entries.lastIndex) {
                        HorizontalDivider(
                            color = OrynOutline.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = OrynOutline)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OrynCream)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (showAgeWindow) {
                        "Age ${draftMinAge.roundToInt()}–${draftMaxAge.roundToInt()} yrs • ${draftPreferences.compactSummaryLabel()}"
                    } else {
                        draftPreferences.compactSummaryLabel()
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynUmber
                )
                OrynPrimaryButton(
                    text = "Save Partner Preferences",
                    isLoading = isSaving,
                    leadingIcon = Icons.Filled.Check,
                    onClick = {
                        val savedMin = draftMinAge.roundToInt().toLong().coerceIn(18L, 99L)
                        val savedMax = draftMaxAge.roundToInt().toLong().coerceIn(savedMin, 99L)
                        if (onSavePreferencesWithAge != null) {
                            onSavePreferencesWithAge(draftPreferences, savedMin, savedMax)
                        } else {
                            onSavePreferences(draftPreferences)
                        }
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dating_preferences_save_button")
                )
            }
        }
    }

    if (editingAgeWindow) {
        AgeWindowPreferencePickerSheet(
            initialMinAge = draftMinAge,
            initialMaxAge = draftMaxAge,
            onDismiss = { editingAgeWindow = false },
            onApply = { minA, maxA ->
                draftMinAge = minA
                draftMaxAge = maxA
                editingAgeWindow = false
            }
        )
    }

    val activeCategory = editingCategory
    if (activeCategory != null) {
        if (activeCategory == DatingPreferenceCategory.HEIGHT) {
            HeightPreferencePickerSheet(
                preferences = draftPreferences,
                onDismiss = { editingCategory = null },
                onApply = { noPreference, minCm, maxCm, dealbreaker ->
                    draftPreferences = draftPreferences.withHeightUpdated(
                        openToAll = noPreference,
                        minCm = minCm,
                        maxCm = maxCm,
                        dealbreaker = dealbreaker
                    )
                    editingCategory = null
                }
            )
        } else {
            val currentFilter = draftPreferences.filterFor(activeCategory)
            CategoryPreferencePickerSheet(
                category = activeCategory,
                initialSelected = currentFilter.selectedValues,
                initialDealbreaker = currentFilter.dealbreaker,
                onDismiss = { editingCategory = null },
                onApply = { selected, dealbreaker ->
                    draftPreferences = draftPreferences.withCategoryUpdated(
                        category = activeCategory,
                        selectedValues = selected,
                        dealbreaker = dealbreaker
                    )
                    editingCategory = null
                }
            )
        }
    }
}

@Composable
private fun DatingPreferenceRow(
    category: DatingPreferenceCategory,
    summary: String,
    isDealbreaker: Boolean,
    onOpenEditor: () -> Unit,
    onToggleDealbreaker: () -> Unit
) {
    val isCustomized = summary != "No Preference"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenEditor)
            .minimumInteractiveComponentSize()
            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)
            .testTag("dating_pref_row_${category.key}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = category.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                ),
                color = OrynInk
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isCustomized) OrynTerracotta else OrynMutedTaupe,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isDealbreaker) OrynTerracottaSoft else androidx.compose.ui.graphics.Color.Transparent,
            border = if (isDealbreaker) BorderStroke(1.dp, OrynTerracotta.copy(alpha = 0.45f)) else null,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleDealbreaker)
                .minimumInteractiveComponentSize()
                .testTag("dating_pref_dealbreaker_${category.key}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = if (isDealbreaker) "Dealbreaker" else "Flexible",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isDealbreaker) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (isDealbreaker) OrynTerracotta else OrynMutedTaupe
                )
                Icon(
                    imageVector = if (isDealbreaker) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                    contentDescription = if (isDealbreaker) {
                        "${category.title} marked as dealbreaker"
                    } else {
                        "${category.title} marked as flexible"
                    },
                    tint = if (isDealbreaker) OrynTerracotta else OrynMutedTaupe,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun PreferredAgeWindowRow(
    minAge: Int,
    maxAge: Int,
    onOpenEditor: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenEditor)
            .minimumInteractiveComponentSize()
            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)
            .testTag("dating_pref_row_age_window"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = "Preferred Age Window",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                ),
                color = OrynInk
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "$minAge – $maxAge yrs",
                style = MaterialTheme.typography.bodyMedium,
                color = OrynTerracotta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = OrynTerracottaSoft,
            border = BorderStroke(1.dp, OrynTerracotta.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Required",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = OrynTerracotta
                )
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Preferred Age Window is strictly enforced",
                    tint = OrynTerracotta,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgeWindowPreferencePickerSheet(
    initialMinAge: Float,
    initialMaxAge: Float,
    onDismiss: () -> Unit,
    onApply: (minAge: Float, maxAge: Float) -> Unit
) {
    var minSlider by remember(initialMinAge) { mutableFloatStateOf(initialMinAge.coerceIn(18f, 75f)) }
    var maxSlider by remember(initialMaxAge) { mutableFloatStateOf(initialMaxAge.coerceIn(minSlider, 75f)) }

    val minYears = minSlider.roundToInt().coerceIn(18, 75)
    val maxYears = maxSlider.roundToInt().coerceIn(minYears, 75)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Preferred Age Window",
                style = MaterialTheme.typography.headlineSmall,
                color = OrynInk
            )
            Text(
                text = "Choose your preferred partner age range.",
                style = MaterialTheme.typography.bodySmall,
                color = OrynUmber
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Preferred range", style = MaterialTheme.typography.labelLarge, color = OrynInk)
                        Text(
                            text = "$minYears – $maxYears yrs",
                            style = MaterialTheme.typography.labelLarge,
                            color = OrynTerracotta
                        )
                    }
                    RangeSlider(
                        value = minSlider..maxSlider,
                        onValueChange = { range ->
                            minSlider = range.start
                            maxSlider = range.endInclusive
                        },
                        valueRange = 18f..75f,
                        colors = SliderDefaults.colors(
                            thumbColor = OrynEspresso,
                            activeTrackColor = OrynTerracotta,
                            inactiveTrackColor = OrynSand
                        )
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = OrynTerracottaSoft,
                border = BorderStroke(1.dp, OrynTerracotta.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = OrynTerracotta,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Strictly enforced during matchmaking discovery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynInk
                    )
                }
            }

            OrynPrimaryButton(
                text = "Done",
                leadingIcon = Icons.Filled.Check,
                onClick = { onApply(minYears.toFloat(), maxYears.toFloat()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("age_window_pref_done_button")
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HeightPreferencePickerSheet(
    preferences: DatingPreferences,
    onDismiss: () -> Unit,
    onApply: (noPreference: Boolean, minCm: Int, maxCm: Int, dealbreaker: Boolean) -> Unit
) {
    var noPreference by remember(preferences) { mutableStateOf(preferences.heightOpenToAll) }
    var minSlider by remember(preferences) { mutableFloatStateOf(preferences.heightMinCm.toFloat()) }
    var maxSlider by remember(preferences) { mutableFloatStateOf(preferences.heightMaxCm.toFloat()) }
    var dealbreaker by remember(preferences) { mutableStateOf(preferences.heightDealbreaker) }

    val minCm = minSlider.roundToInt().coerceIn(
        DatingPreferences.DEFAULT_MIN_HEIGHT_CM,
        DatingPreferences.DEFAULT_MAX_HEIGHT_CM
    )
    val maxCm = maxSlider.roundToInt().coerceIn(minCm, DatingPreferences.DEFAULT_MAX_HEIGHT_CM)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Height",
                style = MaterialTheme.typography.headlineSmall,
                color = OrynInk
            )
            Text(
                text = "Select a height range or toggle No Preference.",
                style = MaterialTheme.typography.bodySmall,
                color = OrynUmber
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = OrynAlabaster,
                border = BorderStroke(1.dp, OrynOutline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("No Preference", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Text("Do not filter matches by height", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                    }
                    Switch(
                        checked = noPreference,
                        onCheckedChange = { noPreference = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                    )
                }
            }

            if (!noPreference) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = OrynLinen,
                    border = BorderStroke(1.dp, OrynOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Preferred range", style = MaterialTheme.typography.labelLarge, color = OrynInk)
                            Text(
                                text = "${DatingPreferences.formatHeightFeetInches(minCm)} – ${DatingPreferences.formatHeightFeetInches(maxCm)} ($minCm–$maxCm cm)",
                                style = MaterialTheme.typography.labelLarge,
                                color = OrynTerracotta
                            )
                        }
                        RangeSlider(
                            value = minSlider..maxSlider,
                            onValueChange = { range ->
                                minSlider = range.start
                                maxSlider = range.endInclusive
                            },
                            valueRange = DatingPreferences.DEFAULT_MIN_HEIGHT_CM.toFloat()..DatingPreferences.DEFAULT_MAX_HEIGHT_CM.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = OrynEspresso,
                                activeTrackColor = OrynTerracotta,
                                inactiveTrackColor = OrynSand
                            )
                        )
                    }
                }
            }

            DealbreakerToggleCard(
                checked = dealbreaker,
                onCheckedChange = { dealbreaker = it }
            )

            OrynPrimaryButton(
                text = "Done",
                leadingIcon = Icons.Filled.Check,
                onClick = { onApply(noPreference, minCm, maxCm, dealbreaker) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("height_pref_done_button")
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CategoryPreferencePickerSheet(
    category: DatingPreferenceCategory,
    initialSelected: List<String>,
    initialDealbreaker: Boolean,
    onDismiss: () -> Unit,
    onApply: (selectedValues: List<String>, dealbreaker: Boolean) -> Unit
) {
    var selectedValues by remember(category, initialSelected) {
        mutableStateOf(if (category.singleSelect) initialSelected.take(1) else initialSelected)
    }
    var dealbreaker by remember(category, initialDealbreaker) { mutableStateOf(initialDealbreaker) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = category.title,
                style = MaterialTheme.typography.headlineSmall,
                color = OrynInk
            )
            Text(
                text = category.subtitleHint,
                style = MaterialTheme.typography.bodySmall,
                color = OrynUmber
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                category.options.forEach { option ->
                    val isSelected = option in selectedValues
                    OrynSelectableChip(
                        label = option,
                        selected = isSelected,
                        onClick = {
                            selectedValues = if (isSelected) {
                                selectedValues - option
                            } else if (category.singleSelect) {
                                listOf(option)
                            } else if (option.equals(DatingPreferences.OPEN_TO_ALL_OPTION, ignoreCase = true)) {
                                listOf(DatingPreferences.OPEN_TO_ALL_OPTION)
                            } else {
                                selectedValues.filterNot {
                                    it.equals(DatingPreferences.OPEN_TO_ALL_OPTION, ignoreCase = true)
                                } + option
                            }
                        },
                        modifier = Modifier.testTag("pref_option_${category.key}_${option.lowercase().replace(' ', '_')}")
                    )
                }
            }

            DealbreakerToggleCard(
                checked = dealbreaker,
                onCheckedChange = { dealbreaker = it }
            )

            OrynPrimaryButton(
                text = "Done",
                leadingIcon = Icons.Filled.Check,
                onClick = { onApply(selectedValues, dealbreaker) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pref_done_${category.key}")
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DealbreakerToggleCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (checked) OrynTerracottaSoft else OrynLinen,
        border = BorderStroke(1.dp, if (checked) OrynTerracotta.copy(alpha = 0.45f) else OrynOutline)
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
                    imageVector = if (checked) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                    contentDescription = null,
                    tint = if (checked) OrynTerracotta else OrynUmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (checked) "Dealbreaker enabled" else "Flexible preference",
                        style = MaterialTheme.typography.titleSmall,
                        color = OrynInk
                    )
                    Text(
                        text = "Strictly exclude profiles that don't match when enabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OrynCream,
                    checkedTrackColor = OrynTerracotta
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CandidateDatingPreferencesCard(
    profile: DiscoveryProfile,
    modifier: Modifier = Modifier
) {
    val personalTraits = remember(profile) {
        buildList {
            val intent = profile.marriageIntention.ifBlank { profile.datingIntentions }
            if (intent.isNotBlank()) add("Intention: $intent")
            if (profile.maritalStatus.isNotBlank()) add("Marital Status: ${profile.maritalStatus}")
            val isFemale = profile.gender.equals("Woman", ignoreCase = true) ||
                profile.gender.equals("Female", ignoreCase = true)
            if (isFemale && profile.hijabStatus.isNotBlank()) {
                add("Hijab: ${profile.hijabStatus}")
            }
            when (profile.hasChildren) {
                true -> add("Children: ${profile.childrenCount.coerceAtLeast(1)}")
                false -> add("Children: No")
                null -> if (profile.childrenStatus.isNotBlank()) add(profile.childrenStatus)
            }
            if (profile.willingToMarryWithChildren.isNotBlank()) {
                add("With Children: ${profile.willingToMarryWithChildren}")
            }
            val nats = profile.resolvedNationalities()
            if (nats.isNotEmpty()) {
                val natNames = nats.joinToString(", ") { code ->
                    com.example.domain.catalog.OrynCountriesCatalog.findByIsoOrName(code)?.name ?: code
                }
                add("Nationality: $natNames")
            }
            val originLabel = profile.resolvedOriginGeo().summaryLabel()
            if (originLabel.isNotBlank()) add("Origin: $originLabel")
            val residenceLabel = profile.resolvedResidenceGeo().summaryLabel()
            if (residenceLabel.isNotBlank()) add("Residence: $residenceLabel")
            val langs = profile.resolvedSpokenLanguages()
            if (langs.isNotEmpty()) add("Languages: ${langs.joinToString(", ")}")
            if (profile.familyPlans.isNotBlank()) add("Family: ${profile.familyPlans}")
            if (profile.smoking.isNotBlank()) add("Smoking: ${profile.smoking}")
        }
    }
    val prefs = profile.datingPreferences
    val activePrefs = remember(prefs) {
        DatingPreferenceCategory.entries.mapNotNull { category ->
            val summary = prefs.summaryFor(category)
            val isDealbreaker = prefs.isDealbreaker(category)
            if (summary != "No Preference" || isDealbreaker) {
                Triple(category, summary, isDealbreaker)
            } else {
                null
            }
        }
    }

    if (personalTraits.isEmpty() && activePrefs.isEmpty()) return

    OrynEditorialCard(
        containerColor = OrynLinen,
        modifier = modifier
            .fillMaxWidth()
            .testTag("candidate_dating_preferences_card_${profile.userId}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (personalTraits.isNotEmpty()) {
                Text(
                    text = "MARRIAGE PROFILE & LIFESTYLE",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynTerracotta
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    personalTraits.forEach { trait ->
                        OrynTagPill(text = trait, containerColor = OrynAlabaster)
                    }
                }
            }

            if (activePrefs.isNotEmpty()) {
                if (personalTraits.isNotEmpty()) {
                    HorizontalDivider(color = OrynOutline.copy(alpha = 0.55f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${profile.displayName.uppercase()}'S PARTNER PREFERENCES",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynTerracotta
                    )
                    Text(
                        text = prefs.compactSummaryLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = OrynUmber
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activePrefs.forEach { (category, summary, isDealbreaker) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OrynInk,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynUmber,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDealbreaker) OrynTerracottaSoft else OrynAlabaster,
                                border = BorderStroke(
                                    1.dp,
                                    if (isDealbreaker) OrynTerracotta.copy(alpha = 0.45f) else OrynOutline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isDealbreaker) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                                        contentDescription = null,
                                        tint = if (isDealbreaker) OrynTerracotta else OrynUmber,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (isDealbreaker) "Dealbreaker" else "Flexible",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDealbreaker) OrynTerracotta else OrynUmber
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
