package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.model.UserAccount
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynInputField
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.oryn.app.core.util.OrynValidators
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAgeProximitySheet(
    account: UserAccount,
    onDismiss: () -> Unit,
    onApply: (minAge: Long, maxAge: Long, distanceMiles: Int) -> Unit
) {
    var minAge by remember(account.minAge) { mutableFloatStateOf(account.minAge.toFloat().coerceIn(18f, 70f)) }
    var maxAge by remember(account.maxAge) { mutableFloatStateOf(account.maxAge.toFloat().coerceIn(minAge, 75f)) }
    var miles by remember(account.distanceMiles) {
        mutableFloatStateOf(account.distanceMiles.coerceIn(5, 150).toFloat())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Age & Proximity", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)
            Text(
                text = "Refine who appears in your curated daily standout digest.",
                style = MaterialTheme.typography.bodySmall,
                color = OrynUmber
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Age Range", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                Text("${minAge.roundToLong()} – ${maxAge.roundToLong()} years", style = MaterialTheme.typography.titleSmall, color = OrynTerracotta)
            }
            RangeSlider(
                value = minAge..maxAge,
                onValueChange = { minAge = it.start; maxAge = it.endInclusive },
                valueRange = 18f..70f,
                colors = SliderDefaults.colors(
                    thumbColor = OrynEspresso,
                    activeTrackColor = OrynTerracotta,
                    inactiveTrackColor = OrynSand
                )
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Proximity Radius", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                Text("Within ${miles.roundToInt()} miles", style = MaterialTheme.typography.titleSmall, color = OrynTerracotta)
            }
            Slider(
                value = miles,
                onValueChange = { miles = it },
                valueRange = 5f..150f,
                colors = SliderDefaults.colors(
                    thumbColor = OrynEspresso,
                    activeTrackColor = OrynTerracotta,
                    inactiveTrackColor = OrynSand
                )
            )

            OrynPrimaryButton(
                text = "Save Age & Proximity",
                onClick = {
                    onApply(minAge.roundToLong(), maxAge.roundToLong(), miles.roundToInt())
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().testTag("settings_save_age_proximity")
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsFaithPreferencesSheet(
    account: UserAccount,
    onDismiss: () -> Unit,
    onApply: (openToAll: Boolean, acceptedTraditions: List<String>) -> Unit,
    onEditOwnWorldview: () -> Unit,
    onApplyHybridConstraints: ((
        openToAll: Boolean,
        acceptedTraditions: List<String>,
        requireSameReligion: Boolean,
        requireSameBranch: Boolean,
        requireSameSchool: Boolean,
        acceptUnknown: Boolean
    ) -> Unit)? = null
) {
    var openToAll by remember(account.openToAllTraditions) { mutableStateOf(account.openToAllTraditions) }
    var selected by remember(account.acceptedTraditions) { mutableStateOf(account.acceptedTraditions) }
    var requireSameReligion by remember(account.requireSameReligion) { mutableStateOf(account.requireSameReligion) }
    var requireSameBranch by remember(account.requireSameBranch) { mutableStateOf(account.requireSameBranch) }
    var requireSameSchool by remember(account.requireSameSchool) { mutableStateOf(account.requireSameSchool) }
    var acceptUnknown by remember(account.acceptUnknownReligiousDetails) { mutableStateOf(account.acceptUnknownReligiousDetails) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Faith & Religious Boundaries", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)
            Surface(shape = RoundedCornerShape(16.dp), color = OrynLinen, border = BorderStroke(1.dp, OrynOutline)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Open to All Religions", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Text("Score religious compatibility across traditions without strict exclusion", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                    }
                    Switch(
                        checked = openToAll,
                        onCheckedChange = { openToAll = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                    )
                }
            }

            if (!openToAll) {
                Text("PREFERRED RELIGIONS", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrynFaithCatalog.primaryUiTraditions.filter { it != "Prefer not to disclose" }.forEach { tradition ->
                        OrynSelectableChip(
                            label = OrynFaithCatalog.bilingualLabelFor(tradition),
                            selected = tradition in selected,
                            onClick = {
                                selected = if (tradition in selected) selected - tradition else selected + tradition
                            }
                        )
                    }
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = OrynLinen, border = BorderStroke(1.dp, OrynOutline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("RELIGIOUS COMPATIBILITY BOUNDARIES", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Require Same Faith", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                            Text("Hard filter for identical tradition", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                        }
                        Switch(
                            checked = requireSameReligion,
                            onCheckedChange = { requireSameReligion = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Require Same Branch", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                            Text("Match only within your branch", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                        }
                        Switch(
                            checked = requireSameBranch,
                            onCheckedChange = { requireSameBranch = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Require Same School", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                            Text("Strict school of thought filter", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                        }
                        Switch(
                            checked = requireSameSchool,
                            onCheckedChange = { requireSameSchool = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include Unspecified Faith Details", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                            Text("Keep profiles with 'Not specified' fields", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                        }
                        Switch(
                            checked = acceptUnknown,
                            onCheckedChange = { acceptUnknown = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                        )
                    }
                }
            }

            OrynOutlinedButton(
                text = "Edit Your Own 3-Tier Worldview",
                onClick = {
                    onDismiss()
                    onEditOwnWorldview()
                },
                modifier = Modifier.fillMaxWidth()
            )
            OrynPrimaryButton(
                text = "Save Faith Preferences",
                onClick = {
                    if (onApplyHybridConstraints != null) {
                        onApplyHybridConstraints(
                            openToAll,
                            selected,
                            requireSameReligion,
                            requireSameBranch,
                            requireSameSchool,
                            acceptUnknown
                        )
                    } else {
                        onApply(openToAll, selected)
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsLocationPrecisionSheet(
    account: UserAccount,
    onDismiss: () -> Unit,
    onSelectPrecision: (String) -> Unit,
    onOpenMapboxHaloPicker: () -> Unit
) {
    val options = listOf(
        Triple("neighborhood", "Neighborhood only", "Show only ${account.neighborhoodName.ifBlank { account.cityName }} inside a ~2.4km geohash halo"),
        Triple("city", "City level", "Show ${account.cityName} with neighborhood masked"),
        Triple("regional", "Regional & commute", "Broader metro radius around ${account.cityName}")
    )
    var selected by remember(account.locationPrecision) { mutableStateOf(account.locationPrecision) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Location Precision", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)
            options.forEach { (key, title, desc) ->
                val active = selected == key
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) OrynLinen else OrynCream,
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) OrynEspresso else OrynOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selected = key }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = OrynInk)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                        }
                        if (active) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = OrynEspresso, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            OrynOutlinedButton(
                text = "Open Mapbox Privacy Halo Picker",
                leadingIcon = Icons.Filled.EditLocationAlt,
                onClick = {
                    onDismiss()
                    onOpenMapboxHaloPicker()
                },
                modifier = Modifier.fillMaxWidth()
            )
            OrynPrimaryButton(
                text = "Save Precision",
                onClick = {
                    onSelectPrecision(selected)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsQuietHoursSheet(
    account: UserAccount,
    onDismiss: () -> Unit,
    onApply: (enabled: Boolean, start: String, end: String) -> Unit
) {
    var enabled by remember(account.quietHoursEnabled) { mutableStateOf(account.quietHoursEnabled) }
    var windowChoice by remember(account.quietHoursStart, account.quietHoursEnd) {
        mutableStateOf("${account.quietHoursStart} – ${account.quietHoursEnd}")
    }
    val schedules = listOf(
        "9:00 PM" to "7:00 AM",
        "10:00 PM" to "8:00 AM",
        "11:00 PM" to "7:30 AM"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Quiet Sanctuary Hours", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)
            Surface(shape = RoundedCornerShape(16.dp), color = OrynLinen, border = BorderStroke(1.dp, OrynOutline)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mute Evening Notifications", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Text("Hold message & standout echoes overnight", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = OrynCream, checkedTrackColor = OrynEspresso)
                    )
                }
            }
            schedules.forEach { (start, end) ->
                val label = "$start – $end"
                OrynSelectableChip(
                    label = label,
                    selected = windowChoice == label,
                    onClick = { windowChoice = label },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OrynPrimaryButton(
                text = "Save Quiet Hours",
                onClick = {
                    val parts = windowChoice.split("–").map { it.trim() }
                    onApply(enabled, parts.getOrNull(0) ?: "10:00 PM", parts.getOrNull(1) ?: "8:00 AM")
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSingleOptionSheet(
    title: String,
    subtitle: String,
    options: List<String>,
    currentSelection: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OrynUmber)
            options.forEach { opt ->
                val active = opt == currentSelection
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) OrynLinen else OrynCream,
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) OrynEspresso else OrynOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onSelect(opt)
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(opt, style = MaterialTheme.typography.titleSmall, color = OrynInk, modifier = Modifier.weight(1f))
                        if (active) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = OrynEspresso, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsCredentialsSheet(
    account: UserAccount,
    onDismiss: () -> Unit,
    onOpenAccountRecovery: () -> Unit,
    onUpdateEmail: (String) -> Unit
) {
    var draftEmail by remember(account.email) { mutableStateOf(account.email) }
    var err by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Phone & Email", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)
            Text(
                text = "Phone: ${account.phoneNumber.ifBlank { "Not added yet" }} (${if (account.phoneVerified) "Verified" else "Unverified"})",
                style = MaterialTheme.typography.bodyMedium,
                color = OrynUmber
            )
            OrynInputField(
                label = "Recovery / Contact Email",
                value = draftEmail,
                onValueChange = { draftEmail = it.take(120); err = null },
                placeholder = "maya.patel@privaterelay.oryn.app"
            )
            if (!err.isNullOrBlank()) {
                Text(err ?: "", style = MaterialTheme.typography.bodySmall, color = OrynCrimson)
            }
            OrynPrimaryButton(
                text = "Save Email Address",
                onClick = {
                    val clean = draftEmail.trim()
                    if (!OrynValidators.isValidEmail(clean)) {
                        err = "Enter a valid email address."
                    } else {
                        onUpdateEmail(clean)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            OrynOutlinedButton(
                text = "Open Multi-Channel Recovery & Phone OTP",
                leadingIcon = Icons.Filled.LockReset,
                onClick = {
                    onDismiss()
                    onOpenAccountRecovery()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMasterKeySheet(
    onDismiss: () -> Unit,
    onConfirmMasterKey: () -> Unit,
    onOpenFullRecovery: () -> Unit
) {
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Update Master Key", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)
            OrynInputField(
                label = "Current Password / Master Key",
                value = currentPass,
                onValueChange = { currentPass = it; errorMsg = null },
                placeholder = "Enter current key",
                isPassword = true
            )
            OrynInputField(
                label = "New Master Key",
                value = newPass,
                onValueChange = { newPass = it; errorMsg = null },
                placeholder = "8+ chars, mixed case & number",
                isPassword = true
            )
            OrynInputField(
                label = "Confirm New Master Key",
                value = confirmPass,
                onValueChange = { confirmPass = it; errorMsg = null },
                placeholder = "Repeat new key",
                isPassword = true
            )
            if (!errorMsg.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = OrynCrimsonSoft) {
                    Text(errorMsg ?: "", style = MaterialTheme.typography.bodySmall, color = OrynCrimson, modifier = Modifier.padding(10.dp))
                }
            }
            OrynPrimaryButton(
                text = "Update Master Key",
                onClick = {
                    val eval = OrynValidators.evaluatePassword(newPass)
                    when {
                        !eval.isValid -> errorMsg = "Use 8+ chars with upper & lowercase and a digit or symbol."
                        newPass != confirmPass -> errorMsg = "New keys do not match."
                        else -> {
                            onConfirmMasterKey()
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            OrynOutlinedButton(
                text = "Forgot Key? Use Account Recovery",
                onClick = {
                    onDismiss()
                    onOpenFullRecovery()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsCovenantAndPrivacySheet(
    showPrivacyProtocol: Boolean,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (showPrivacyProtocol) "Privacy Protocol & Terms" else "Values & Community Covenant",
                style = MaterialTheme.typography.headlineMedium,
                color = OrynEspresso
            )
            val items = if (showPrivacyProtocol) {
                listOf(
                    Triple(Icons.Filled.Lock, "Encrypted Geohash Halo", "Raw GPS coordinates remain private on-device inside a ~2.4km fuzzy zone."),
                    Triple(Icons.Filled.VerifiedUser, "256-Bit Identity Vault", "Verification documents earn your badge without ever becoming public profile photos."),
                    Triple(Icons.Filled.Shield, "Zero Data Brokerage", "Personal reflections, dialogues, and worldview tiers are never sold or shared with ad networks.")
                )
            } else {
                listOf(
                    Triple(Icons.Filled.VerifiedUser, "Authenticity First", "Honest portraits, verified credentials, and unhurried intentions."),
                    Triple(Icons.Filled.Shield, "Emotional Safety", "Respectful boundaries, kind communication, and zero tolerance for pressure."),
                    Triple(Icons.Filled.Favorite, "Zero Ghosting Ethic", "Members conclude paths gracefully through Oryn Kind Closure micro-interactions.")
                )
            }
            items.forEach { (icon, title, body) ->
                OrynEditorialCard(containerColor = OrynLinen, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(icon, contentDescription = null, tint = OrynEspresso, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = OrynInk)
                            Text(body, style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                        }
                    }
                }
            }
            OrynPrimaryButton(text = "Understood", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SettingsConciergeDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OrynCream,
        title = {
            Text("Concierge & Dedicated Support", style = MaterialTheme.typography.headlineSmall, color = OrynEspresso)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Share a safety concern, verification question, or concierge request. Our trust team responds with care.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynUmber
                )
                OrynInputField(
                    label = "How can we help?",
                    value = note,
                    onValueChange = { note = it.take(300) },
                    placeholder = "Describe your question or request...",
                    singleLine = false
                )
            }
        },
        confirmButton = {
            OrynPrimaryButton(
                text = "Send to Concierge",
                onClick = {
                    onSubmit(note)
                    onDismiss()
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = OrynUmber)
            }
        }
    )
}

@Composable
fun SettingsDeleteAccountDialog(
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OrynCream,
        title = {
            Text("Close & Delete Account?", style = MaterialTheme.typography.headlineSmall, color = OrynCrimson)
        },
        text = {
            Text(
                text = "This permanently closes your Oryn sanctuary profile, clears active dialogues, and removes verification tokens from this session.",
                style = MaterialTheme.typography.bodyMedium,
                color = OrynUmber
            )
        },
        confirmButton = {
            OrynPrimaryButton(
                text = "Delete Permanently",
                containerColor = OrynCrimson,
                onClick = {
                    onDismiss()
                    onConfirmDelete()
                },
                modifier = Modifier.testTag("confirm_delete_account_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep Account", color = OrynEspresso)
            }
        }
    )
}
