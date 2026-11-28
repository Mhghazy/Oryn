package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.catalog.OrynCountry
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynOutlineStrong
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import kotlin.math.roundToInt

fun resolveOrynImageModel(photoRef: String): Any? {
    val clean = photoRef.trim()
    if (clean.isEmpty()) return null
    return when (clean) {
        "drawable://img_maya_portrait" -> R.drawable.img_maya_portrait
        "drawable://img_omar_portrait" -> R.drawable.img_omar_portrait
        "drawable://img_soraya_portrait" -> R.drawable.img_soraya_portrait
        "drawable://img_daniel_portrait" -> R.drawable.img_daniel_portrait
        "drawable://img_oryn_welcome_emblem" -> R.drawable.img_oryn_welcome_emblem
        "drawable://img_oryn_ribbon_emblem" -> R.drawable.img_oryn_ribbon_emblem
        else -> clean
    }
}

@Composable
fun OrynRibbonEmblem(
    sizeDp: Int = 88,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = OrynCream,
        border = BorderStroke(1.5.dp, OrynEspresso.copy(alpha = 0.22f)),
        modifier = modifier.size(sizeDp.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_oryn_ribbon_emblem),
            contentDescription = "Oryn official burgundy and burnt-orange ribbon emblem",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
    }
}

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
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.45f),
            disabledContentColor = contentColor.copy(alpha = 0.85f)
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 52.dp)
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
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OrynOutlineStrong),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = OrynAlabaster,
            contentColor = OrynEspresso
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 52.dp)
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
        shape = RoundedCornerShape(16.dp),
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
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) OrynEspresso else OrynAlabaster,
        border = BorderStroke(1.dp, if (selected) OrynEspresso else OrynOutline)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) OrynCream else OrynInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OrynTagPill(
    text: String,
    containerColor: Color = OrynLinen,
    contentColor: Color = OrynInk,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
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
        border = BorderStroke(1.dp, OrynSage.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
    val model = remember(photoUrl) { resolveOrynImageModel(photoUrl) }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(OrynTerracottaSoft)
            .border(1.dp, OrynOutline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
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
fun OrynInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    isPassword: Boolean = false,
    testTag: String = ""
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = OrynInk
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynMutedTaupe
                )
            },
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = OrynEspresso,
                unfocusedBorderColor = OrynOutline,
                focusedContainerColor = OrynAlabaster,
                unfocusedContainerColor = OrynAlabaster,
                focusedTextColor = OrynInk,
                unfocusedTextColor = OrynInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrynCountryPickerSheet(
    title: String = "Select Country (196+)",
    selectedIsoCodes: Set<String> = emptySet(),
    multiSelect: Boolean = false,
    onDismiss: () -> Unit,
    onSelectCountry: (OrynCountry) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredCountries = remember(searchQuery) { OrynCountriesCatalog.search(searchQuery) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 640.dp)
                .padding(horizontal = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = OrynTerracotta,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = OrynInk
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Search across ${OrynCountriesCatalog.allCountries.size} sovereign countries & dial codes.",
                style = MaterialTheme.typography.bodySmall,
                color = OrynUmber
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search country, ISO code, or +dial code...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search country") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrynEspresso,
                    unfocusedBorderColor = OrynOutline,
                    focusedContainerColor = OrynAlabaster,
                    unfocusedContainerColor = OrynAlabaster
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("country_picker_search")
            )

            if (searchQuery.isBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "POPULAR",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynTerracotta
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrynCountriesCatalog.popularCountries.forEach { country ->
                        OrynSelectableChip(
                            label = "${country.flag} ${country.name} (${country.dialCode})",
                            selected = country.iso3 in selectedIsoCodes,
                            onClick = {
                                onSelectCountry(country)
                                if (!multiSelect) onDismiss()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredCountries, key = { it.iso3 }) { country ->
                    val isSelected = country.iso3 in selectedIsoCodes
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) OrynTerracottaSoft else OrynAlabaster,
                        border = BorderStroke(1.dp, if (isSelected) OrynTerracotta else OrynOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectCountry(country)
                                if (!multiSelect) onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = country.flag, style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = country.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OrynInk
                                    )
                                    Text(
                                        text = "${country.region} • ${country.iso3}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OrynUmber
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = country.dialCode,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OrynTerracotta,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = OrynEspresso,
                                        modifier = Modifier.size(18.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrynHeightSliderSheet(
    initialHeightCm: Int,
    onDismiss: () -> Unit,
    onConfirmCm: (Int) -> Unit
) {
    var heightCm by remember(initialHeightCm) { mutableIntStateOf(initialHeightCm.coerceIn(140, 215)) }
    var useImperial by remember { mutableStateOf(true) }

    val totalInches = (heightCm / 2.54).roundToInt()
    val feet = totalInches / 12
    val inches = totalInches % 12

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Height & Stature",
                style = MaterialTheme.typography.headlineMedium,
                color = OrynInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Toggle freely between Imperial and Metric units.",
                style = MaterialTheme.typography.bodySmall,
                color = OrynUmber
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OrynSelectableChip(
                    label = "Imperial (ft / in)",
                    selected = useImperial,
                    onClick = { useImperial = true },
                    modifier = Modifier.weight(1f)
                )
                OrynSelectableChip(
                    label = "Metric (cm)",
                    selected = !useImperial,
                    onClick = { useImperial = false },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (useImperial) "$feet' $inches\"" else "$heightCm cm",
                        style = MaterialTheme.typography.displayMedium,
                        color = OrynEspresso
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (useImperial) "$heightCm cm metric equivalent" else "$feet' $inches\" imperial equivalent",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrynUmber
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Slider(
                value = heightCm.toFloat(),
                onValueChange = { heightCm = it.roundToInt() },
                valueRange = 140f..215f,
                colors = SliderDefaults.colors(
                    thumbColor = OrynEspresso,
                    activeTrackColor = OrynTerracotta,
                    inactiveTrackColor = OrynSand
                ),
                modifier = Modifier.testTag("height_modal_slider")
            )

            Spacer(modifier = Modifier.height(18.dp))
            OrynPrimaryButton(
                text = "Apply Height ($feet'$inches\" / $heightCm cm)",
                onClick = {
                    onConfirmCm(heightCm)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_height_button")
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
