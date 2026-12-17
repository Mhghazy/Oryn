package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.catalog.CompoundGeoNationalityRule
import com.example.domain.catalog.GeoAddressTier
import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.catalog.OrynCountry
import com.example.domain.catalog.OrynFaithCatalog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FemaleHijabStatusSelector(
    selectedHijabStatus: String,
    onHijabStatusChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = "Hijab status",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Hijab Status (Female Profile)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Never inferred automatically. Selecting 'Undisclosed' excludes your profile when a partner sets a mandatory Hijab preference.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OrynFaithCatalog.hijabStatuses.forEach { option ->
                    val selected = selectedHijabStatus.equals(option, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onHijabStatusChange(option) },
                        label = { Text(option) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hijab_status_${option.lowercase().replace(' ', '_')}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartnerHijabPreferenceSelector(
    preferredHijabStatus: String,
    hijabMandatory: Boolean,
    onPreferredChange: (String) -> Unit,
    onMandatoryChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Hijab Preference",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OrynFaithCatalog.preferredHijabOptions.forEach { option ->
                    val selected = preferredHijabStatus.equals(option, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onPreferredChange(option) },
                        label = { Text(option) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("preferred_hijab_${option.lowercase().replace(' ', '_')}")
                    )
                }
            }
            AnimatedVisibility(visible = !preferredHijabStatus.equals(OrynFaithCatalog.PREFERRED_HIJAB_NO_PREFERENCE, ignoreCase = true)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mandatory Hijab Filter",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Strictly exclude conflicting or undisclosed hijab status.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hijabMandatory,
                        onCheckedChange = onMandatoryChange,
                        modifier = Modifier.testTag("hijab_mandatory_switch")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiNationalitySelector(
    title: String,
    subtitle: String,
    selectedNationalities: List<String>,
    onNationalitiesChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "nationality"
) {
    var showCountrySheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            selectedNationalities.forEach { code ->
                val country = OrynCountriesCatalog.findByIsoOrName(code)
                val label = if (country != null) "${country.flag} ${country.name}" else code
                FilterChip(
                    selected = true,
                    onClick = {
                        onNationalitiesChange(selectedNationalities.filterNot { it.equals(code, ignoreCase = true) })
                    },
                    label = { Text(label) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Remove $label",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_chip_${code.lowercase()}")
                )
            }
            OutlinedButton(
                onClick = { showCountrySheet = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${testTagPrefix}_add_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Nationality")
            }
        }
    }

    if (showCountrySheet) {
        CountryMultiSelectSheet(
            title = title,
            selectedIso3List = selectedNationalities,
            onToggleCountry = { country ->
                val exists = selectedNationalities.any { it.equals(country.iso3, ignoreCase = true) }
                val updated = if (exists) {
                    selectedNationalities.filterNot { it.equals(country.iso3, ignoreCase = true) }
                } else {
                    (selectedNationalities + country.iso3).distinct()
                }
                onNationalitiesChange(updated)
            },
            onDismiss = { showCountrySheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdaptiveGeoHierarchySelector(
    title: String,
    value: GeoAddressTier,
    onValueChange: (GeoAddressTier) -> Unit,
    modifier: Modifier = Modifier,
    allowClearAll: Boolean = false,
    includeDistrict: Boolean = true,
    testTagPrefix: String = "geo"
) {
    var regionMenuExpanded by remember { mutableStateOf(false) }
    var countrySheetOpen by remember { mutableStateOf(false) }
    var divisionMenuExpanded by remember { mutableStateOf(false) }
    var cityMenuExpanded by remember { mutableStateOf(false) }
    var districtMenuExpanded by remember { mutableStateOf(false) }

    val selectedCountry = remember(value.countryIso3, value.countryName) {
        OrynCountriesCatalog.findByIsoOrName(value.countryIso3.ifBlank { value.countryName })
    }
    val effectiveIso = selectedCountry?.iso3 ?: value.countryIso3
    val divisionLabel = remember(effectiveIso) {
        if (effectiveIso.isBlank()) "State / Governorate / Province" else OrynCountriesCatalog.divisionLabelForCountry(effectiveIso)
    }
    val divisionSuggestions = remember(effectiveIso) {
        if (effectiveIso.isBlank()) emptyList() else OrynCountriesCatalog.adminDivisionsForCountry(effectiveIso)
    }
    val citySuggestions = remember(effectiveIso, value.adminDivision) {
        if (effectiveIso.isBlank()) emptyList() else OrynCountriesCatalog.citiesFor(effectiveIso, value.adminDivision)
    }
    val districtSuggestions = remember(effectiveIso, value.adminDivision, value.city, includeDistrict) {
        if (!includeDistrict || effectiveIso.isBlank()) emptyList()
        else OrynCountriesCatalog.districtsFor(effectiveIso, value.adminDivision, value.city)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (allowClearAll && value.hasAny()) {
                    TextButton(
                        onClick = { onValueChange(GeoAddressTier()) },
                        modifier = Modifier.testTag("${testTagPrefix}_clear_button")
                    ) {
                        Text("Clear")
                    }
                }
            }

            // Tier 1: Region
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { regionMenuExpanded = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_region_button")
                ) {
                    Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = value.region.ifBlank { "1. Region (e.g., Middle East, Europe, North Africa)" },
                        modifier = Modifier.weight(1f)
                    )
                }
                DropdownMenu(
                    expanded = regionMenuExpanded,
                    onDismissRequest = { regionMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Any Region") },
                        onClick = {
                            onValueChange(value.copy(region = ""))
                            regionMenuExpanded = false
                        }
                    )
                    OrynCountriesCatalog.allRegions.forEach { regionName ->
                        DropdownMenuItem(
                            text = { Text(regionName) },
                            onClick = {
                                val keepCountry = selectedCountry?.region?.equals(regionName, ignoreCase = true) == true
                                onValueChange(
                                    if (keepCountry) value.copy(region = regionName)
                                    else GeoAddressTier(region = regionName)
                                )
                                regionMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // Tier 2: Country
            OutlinedButton(
                onClick = { countrySheetOpen = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("${testTagPrefix}_country_button")
            ) {
                val countryText = if (selectedCountry != null) {
                    "2. Country: ${selectedCountry.flag} ${selectedCountry.name}" +
                        if (selectedCountry.arabicName.isNotBlank()) " (${selectedCountry.arabicName})" else ""
                } else {
                    "2. Select Country"
                }
                Text(countryText, modifier = Modifier.weight(1f))
            }

            // Tier 3: Adaptive Administrative Division (Governorate / Province / Emirate / State)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = value.adminDivision,
                        onValueChange = { div ->
                            onValueChange(value.copy(adminDivision = div))
                        },
                        label = { Text("3. $divisionLabel") },
                        placeholder = { Text("Type or pick $divisionLabel") },
                        trailingIcon = if (divisionSuggestions.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { divisionMenuExpanded = true },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = "Pick $divisionLabel")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_admin_division_input")
                    )
                    DropdownMenu(
                        expanded = divisionMenuExpanded,
                        onDismissRequest = { divisionMenuExpanded = false }
                    ) {
                        divisionSuggestions.forEach { div ->
                            DropdownMenuItem(
                                text = { Text(div) },
                                onClick = {
                                    onValueChange(value.copy(adminDivision = div, city = "", district = ""))
                                    divisionMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                if (divisionSuggestions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        divisionSuggestions.take(5).forEach { div ->
                            FilterChip(
                                selected = value.adminDivision.equals(div, ignoreCase = true),
                                onClick = {
                                    onValueChange(value.copy(adminDivision = div, city = "", district = ""))
                                },
                                label = { Text(div, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // Tier 4: City
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = value.city,
                        onValueChange = { cityText ->
                            onValueChange(value.copy(city = cityText))
                        },
                        label = { Text("4. City") },
                        placeholder = { Text("Type or pick city") },
                        trailingIcon = if (citySuggestions.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { cityMenuExpanded = true },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = "Pick city")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_city_input")
                    )
                    DropdownMenu(
                        expanded = cityMenuExpanded,
                        onDismissRequest = { cityMenuExpanded = false }
                    ) {
                        citySuggestions.forEach { city ->
                            DropdownMenuItem(
                                text = { Text(city) },
                                onClick = {
                                    onValueChange(value.copy(city = city, district = ""))
                                    cityMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                if (citySuggestions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        citySuggestions.take(6).forEach { city ->
                            FilterChip(
                                selected = value.city.equals(city, ignoreCase = true),
                                onClick = { onValueChange(value.copy(city = city, district = "")) },
                                label = { Text(city, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            if (includeDistrict) {
                // Tier 5: District / Locality
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = value.district,
                            onValueChange = { distText ->
                                onValueChange(value.copy(district = distText))
                            },
                            label = { Text("5. District / Locality") },
                            placeholder = { Text("Optional neighborhood or district") },
                            trailingIcon = if (districtSuggestions.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { districtMenuExpanded = true },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = "Pick district")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${testTagPrefix}_district_input")
                        )
                        DropdownMenu(
                            expanded = districtMenuExpanded,
                            onDismissRequest = { districtMenuExpanded = false }
                        ) {
                            districtSuggestions.forEach { dist ->
                                DropdownMenuItem(
                                    text = { Text(dist) },
                                    onClick = {
                                        onValueChange(value.copy(district = dist))
                                        districtMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    if (districtSuggestions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            districtSuggestions.take(6).forEach { dist ->
                                FilterChip(
                                    selected = value.district.equals(dist, ignoreCase = true),
                                    onClick = { onValueChange(value.copy(district = dist)) },
                                    label = { Text(dist, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (countrySheetOpen) {
        val regionScopedCountries = if (value.region.isNotBlank()) {
            OrynCountriesCatalog.countriesInRegion(value.region)
        } else {
            OrynCountriesCatalog.allCountries
        }
        SingleCountryPickerSheet(
            title = "Select Country",
            countries = regionScopedCountries,
            selectedIso3 = selectedCountry?.iso3.orEmpty(),
            onSelectCountry = { country ->
                onValueChange(
                    GeoAddressTier(
                        region = country.region,
                        countryIso3 = country.iso3,
                        countryName = country.name
                    )
                )
                countrySheetOpen = false
            },
            onDismiss = { countrySheetOpen = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompoundGeoNationalityBuilder(
    rules: List<CompoundGeoNationalityRule>,
    mandatory: Boolean,
    onRulesChange: (List<CompoundGeoNationalityRule>) -> Unit,
    onMandatoryChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var draftNationalities by remember { mutableStateOf<List<String>>(emptyList()) }
    var draftLocations by remember { mutableStateOf<List<GeoAddressTier>>(emptyList()) }
    var draftLocation by remember { mutableStateOf(GeoAddressTier()) }
    var draftScope by remember { mutableStateOf("residence") }
    var showComposer by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Compound Nationality + Geo Rules",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Example: Syrian or Moroccan nationality residing in Cairo Governorate or Dubai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showComposer = !showComposer },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("compound_geo_toggle_composer_button")
                ) {
                    Text(if (showComposer) "Close" else "Add Rule")
                }
            }

            rules.forEachIndexed { idx, rule ->
                val natLabels = rule.nationalities.joinToString(" or ") { code ->
                    OrynCountriesCatalog.findByIsoOrName(code)?.name ?: code
                }.ifBlank { "Any nationality" }
                val locLabels = rule.targetLocations.joinToString(" or ") { it.summaryLabel().ifBlank { "Any location" } }
                    .ifBlank { "Any location" }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$natLabels • (${rule.locationScope}) $locLabels",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        IconButton(
                            onClick = {
                                onRulesChange(rules.filterIndexed { index, _ -> index != idx })
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("compound_geo_delete_$idx")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove rule"
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = rules.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Require compound nationality-location rule strictly",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = mandatory,
                        onCheckedChange = onMandatoryChange,
                        modifier = Modifier.testTag("compound_geo_mandatory_switch")
                    )
                }
            }

            AnimatedVisibility(visible = showComposer) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MultiNationalitySelector(
                        title = "Rule Nationalities (OR)",
                        subtitle = "Match candidates holding any selected nationality:",
                        selectedNationalities = draftNationalities,
                        onNationalitiesChange = { draftNationalities = it },
                        testTagPrefix = "compound_rule_nat"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("residence" to "Residing In", "origin" to "From Origin", "any" to "Either").forEach { (scopeKey, label) ->
                            FilterChip(
                                selected = draftScope == scopeKey,
                                onClick = { draftScope = scopeKey },
                                label = { Text(label) }
                            )
                        }
                    }
                    AdaptiveGeoHierarchySelector(
                        title = "Target Location Tier",
                        value = draftLocation,
                        onValueChange = { draftLocation = it },
                        allowClearAll = true,
                        includeDistrict = false,
                        testTagPrefix = "compound_rule_geo"
                    )
                    if (draftLocation.hasAny()) {
                        OutlinedButton(
                            onClick = {
                                draftLocations = draftLocations + draftLocation
                                draftLocation = GeoAddressTier()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Queue Location (${draftLocations.size} queued)")
                        }
                    }
                    if (draftLocations.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            draftLocations.forEachIndexed { idx, loc ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        draftLocations = draftLocations.filterIndexed { i, _ -> i != idx }
                                    },
                                    label = { Text(loc.summaryLabel()) },
                                    trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val finalLocations = (draftLocations + listOfNotNull(draftLocation.takeIf { it.hasAny() })).distinct()
                            if (draftNationalities.isNotEmpty() || finalLocations.isNotEmpty()) {
                                onRulesChange(
                                    rules + CompoundGeoNationalityRule(
                                        nationalities = draftNationalities,
                                        targetLocations = finalLocations,
                                        locationScope = draftScope
                                    )
                                )
                                draftNationalities = emptyList()
                                draftLocations = emptyList()
                                draftLocation = GeoAddressTier()
                                showComposer = false
                            }
                        },
                        enabled = draftNationalities.isNotEmpty() || draftLocations.isNotEmpty() || draftLocation.hasAny(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("compound_geo_save_rule_button")
                    ) {
                        Text("Save Compound Rule")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyAndLanguageSection(
    maritalStatus: String,
    onMaritalStatusChange: (String) -> Unit,
    marriageIntention: String,
    onMarriageIntentionChange: (String) -> Unit,
    nativeLanguage: String,
    onNativeLanguageChange: (String) -> Unit,
    spokenLanguages: List<String>,
    onSpokenLanguagesChange: (List<String>) -> Unit,
    hasChildren: Boolean,
    onHasChildrenChange: (Boolean) -> Unit,
    childrenCount: Int,
    onChildrenCountChange: (Int) -> Unit,
    willingToMarryWithChildren: String,
    onWillingToMarryWithChildrenChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Marital Status
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.FamilyRestroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Marital Status", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynFaithCatalog.maritalStatusOptions.forEach { option ->
                    FilterChip(
                        selected = maritalStatus.equals(option, ignoreCase = true),
                        onClick = { onMaritalStatusChange(option) },
                        label = { Text(option) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("marital_status_${option.lowercase().replace(' ', '_')}")
                    )
                }
            }
        }

        // Marriage Intention (Marriage-Only)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Marriage Intention", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynFaithCatalog.marriageIntentionOptions.forEach { option ->
                    FilterChip(
                        selected = marriageIntention.equals(option, ignoreCase = true),
                        onClick = { onMarriageIntentionChange(option) },
                        label = { Text(option) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }

        // Native Language
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Native Language", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynFaithCatalog.supportedLanguages.take(10).forEach { lang ->
                    FilterChip(
                        selected = nativeLanguage.equals(lang, ignoreCase = true),
                        onClick = { onNativeLanguageChange(lang) },
                        label = { Text(lang) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }

        // Other Spoken Languages
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Other Spoken Languages", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynFaithCatalog.supportedLanguages.forEach { lang ->
                    val selected = spokenLanguages.any { it.equals(lang, ignoreCase = true) }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val updated = if (selected) {
                                spokenLanguages.filterNot { it.equals(lang, ignoreCase = true) }
                            } else {
                                (spokenLanguages + lang).distinct()
                            }
                            onSpokenLanguagesChange(updated)
                        },
                        label = { Text(lang) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }

        // Children & Willingness
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.ChildCare, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("Children & Family Readiness", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Do you have children?", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !hasChildren,
                            onClick = {
                                onHasChildrenChange(false)
                                onChildrenCountChange(0)
                            },
                            label = { Text("No") },
                            modifier = Modifier.testTag("has_children_no")
                        )
                        FilterChip(
                            selected = hasChildren,
                            onClick = {
                                onHasChildrenChange(true)
                                if (childrenCount <= 0) onChildrenCountChange(1)
                            },
                            label = { Text("Yes") },
                            modifier = Modifier.testTag("has_children_yes")
                        )
                    }
                }

                AnimatedVisibility(visible = hasChildren) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Number of children", style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (childrenCount > 1) onChildrenCountChange(childrenCount - 1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease children count")
                            }
                            Text(
                                text = childrenCount.coerceAtLeast(1).toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(
                                onClick = { if (childrenCount < 15) onChildrenCountChange(childrenCount + 1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase children count")
                            }
                        }
                    }
                }

                Text(
                    text = "Willing to marry someone who has children?",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrynFaithCatalog.willingWithChildrenOptions.forEach { option ->
                        FilterChip(
                            selected = willingToMarryWithChildren.equals(option, ignoreCase = true),
                            onClick = { onWillingToMarryWithChildrenChange(option) },
                            label = { Text(option) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("willing_children_${option.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BilingualFaithSelectorSection(
    tradition: String,
    customTraditionWriteIn: String,
    branch: String,
    customBranchWriteIn: String,
    schoolOfThought: String,
    customSchoolWriteIn: String,
    onTraditionChange: (String) -> Unit,
    onCustomTraditionWriteInChange: (String) -> Unit,
    onBranchChange: (String) -> Unit,
    onCustomBranchWriteInChange: (String) -> Unit,
    onSchoolChange: (String) -> Unit,
    onCustomSchoolWriteInChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val normalizedTradition = when {
        tradition.equals("Muslim", ignoreCase = true) -> "Islam"
        tradition.equals("Christian", ignoreCase = true) -> "Christianity"
        else -> tradition
    }
    val isUndisclosed = normalizedTradition.equals("Prefer not to disclose", ignoreCase = true)
    val branches = remember(normalizedTradition) { OrynFaithCatalog.branchesFor(normalizedTradition) }
    val schools = remember(branch) { OrynFaithCatalog.schoolsFor(branch) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "1. Religion • الديانة",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OrynFaithCatalog.primaryUiTraditionItems.forEach { item ->
                val selected = normalizedTradition.equals(item.labelEn, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = {
                        onTraditionChange(item.labelEn)
                        val nextBranches = OrynFaithCatalog.branchesFor(item.labelEn)
                        val firstBranch = nextBranches.firstOrNull().orEmpty()
                        onBranchChange(firstBranch)
                        onSchoolChange(OrynFaithCatalog.schoolsFor(firstBranch).firstOrNull().orEmpty())
                    },
                    label = { Text(item.bilingualLabel()) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("faith_tradition_${item.id}")
                )
            }
        }

        AnimatedVisibility(visible = normalizedTradition.equals("Other", ignoreCase = true)) {
            OutlinedTextField(
                value = customTraditionWriteIn,
                onValueChange = onCustomTraditionWriteInChange,
                label = { Text("Specify Your Tradition") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        AnimatedVisibility(visible = !isUndisclosed) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "2. Branch / Denomination • المذهب أو الطائفة",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    branches.forEach { b ->
                        val selected = branch.equals(b, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onBranchChange(b)
                                onSchoolChange(OrynFaithCatalog.schoolsFor(b).firstOrNull().orEmpty())
                            },
                            label = { Text(OrynFaithCatalog.bilingualLabelFor(b)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                AnimatedVisibility(visible = branch.equals("Other", ignoreCase = true)) {
                    OutlinedTextField(
                        value = customBranchWriteIn,
                        onValueChange = onCustomBranchWriteInChange,
                        label = { Text("Describe Branch / Denomination") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = "3. School of Thought / Tradition • المدرسة الفقهية أو التقليد",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    schools.forEach { s ->
                        val selected = schoolOfThought.equals(s, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onSchoolChange(s) },
                            label = { Text(OrynFaithCatalog.bilingualLabelFor(s)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                AnimatedVisibility(visible = schoolOfThought.equals("Other", ignoreCase = true)) {
                    OutlinedTextField(
                        value = customSchoolWriteIn,
                        onValueChange = onCustomSchoolWriteInChange,
                        label = { Text("Describe School / Tradition") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountryMultiSelectSheet(
    title: String,
    selectedIso3List: List<String>,
    onToggleCountry: (OrynCountry) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) OrynCountriesCatalog.popularCountries + OrynCountriesCatalog.allCountries.filter { it !in OrynCountriesCatalog.popularCountries }
        else OrynCountriesCatalog.search(query)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onDismiss) { Text("Done") }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search country in English or Arabic") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.iso3 }) { country ->
                    val isSelected = selectedIso3List.any { it.equals(country.iso3, ignoreCase = true) }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleCountry(country) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${country.flag} ${country.name}" +
                                    if (country.arabicName.isNotBlank()) " • ${country.arabicName}" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SingleCountryPickerSheet(
    title: String,
    countries: List<OrynCountry>,
    selectedIso3: String,
    onSelectCountry: (OrynCountry) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, countries) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) countries
        else countries.filter {
            it.name.lowercase().contains(q) || it.iso3.lowercase().contains(q) || it.arabicName.contains(q)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onDismiss) { Text("Close") }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search country") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.iso3 }) { country ->
                    val isSelected = selectedIso3.equals(country.iso3, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCountry(country) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${country.flag} ${country.name}" +
                                    if (country.arabicName.isNotBlank()) " • ${country.arabicName}" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
