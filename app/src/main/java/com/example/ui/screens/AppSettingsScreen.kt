package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContactMail
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.signOutFromOryn
import com.example.debug.SyntheticInspectorEntry
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MapStyleTheme
import com.example.domain.model.UserAccount
import com.example.ui.components.DatingPreferencesModalSheet
import com.example.ui.components.OrynAvatarCircle
import com.example.ui.components.OrynEditorialCard
import com.example.ui.components.OrynRibbonEmblem
import com.example.ui.theme.OrynAlabaster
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
import com.example.ui.viewmodel.OrynViewModel
import com.oryn.app.core.util.GeohashHelper
import kotlin.math.roundToLong

private enum class ActiveSettingsDialog {
    NONE,
    EDIT_PROFILE,
    DATING_PREFERENCES,
    AGE_PROXIMITY,
    FAITH_WORLDVIEW,
    LOCATION_PRECISION,
    MAPBOX_ZONE,
    MAP_THEME,
    QUIET_HOURS,
    LANGUAGE,
    CURRENCY,
    DATE_FORMAT,
    CREDENTIALS,
    MASTER_KEY,
    COVENANT,
    PRIVACY_PROTOCOL,
    CONCIERGE,
    DELETE_ACCOUNT,
    SYNTHETIC_INSPECTOR
}

@Composable
fun AppSettingsScreen(
    viewModel: OrynViewModel,
    account: UserAccount,
    profile: DiscoveryProfile,
    isLocalSession: Boolean,
    onBack: () -> Unit,
    onOpenAccountRecovery: () -> Unit,
    onSignOutLocal: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mapboxResults by viewModel.mapboxResults.collectAsStateWithLifecycle()
    val isSearchingPlaces by viewModel.isSearchingPlaces.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isSyncingFakePool by viewModel.isSyncingFakePool.collectAsStateWithLifecycle()
    val fakePoolSyncProgress by viewModel.fakePoolSyncProgress.collectAsStateWithLifecycle()

    var activeDialog by remember { mutableStateOf(ActiveSettingsDialog.NONE) }

    val effectiveMiles = if (account.distanceMiles > 0) account.distanceMiles else (account.maxDistanceKm / 1.60934).toInt().coerceAtLeast(5)
    val locationLabel = when (account.locationPrecision) {
        "city" -> "City level (${account.cityName})"
        "regional" -> "Regional & commute (${account.cityName})"
        else -> "Neighborhood only (${account.neighborhoodName.ifBlank { account.cityName }})"
    }
    val faithSubtitle = if (account.openToAllTraditions || account.acceptedTraditions.isEmpty()) {
        "Aligned values • ${profile.practiceLevel.ifBlank { "No religion filter" }}"
    } else {
        account.acceptedTraditions.joinToString(", ")
    }
    val maskedCredentials = remember(account.phoneNumber, account.email) {
        val maskedPhone = account.phoneNumber.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            val prefix = raw.take(3)
            val tail = raw.takeLast(4)
            "$prefix ••••••$tail"
        }
        val mail = account.email.trim().takeIf { it.isNotEmpty() }
        listOfNotNull(maskedPhone, mail).joinToString(" • ").ifBlank { "Manage recovery phone & email" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp).testTag("app_settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Profile",
                    tint = OrynInk
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynRibbonEmblem(sizeDp = 28)
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OrynInk
                )
            }

            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp).testTag("app_settings_profile_shortcut")
            ) {
                Surface(shape = CircleShape, color = OrynEspresso, modifier = Modifier.size(32.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = "Return to profile overview",
                            tint = OrynCream,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Profile + Sanctuary Break Card
            OrynEditorialCard(containerColor = OrynAlabaster, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OrynAvatarCircle(name = profile.displayName, photoUrl = profile.photoUrl, sizeDp = 56)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = profile.displayName.ifBlank { "Oryn Member" },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = OrynInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (account.idVerified || profile.idVerified || account.phoneVerified) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = OrynTerracottaSoft) {
                                        Text(
                                            text = "VERIFIED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OrynEspresso,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Oryn Member • Intentional Tier",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Edit Profile & Vitals →",
                                style = MaterialTheme.typography.labelMedium,
                                color = OrynTerracotta,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { activeDialog = ActiveSettingsDialog.EDIT_PROFILE }
                                    .padding(vertical = 2.dp)
                                    .testTag("settings_edit_profile_link")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = OrynLinen,
                        border = BorderStroke(1.dp, OrynOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsIconBadge(icon = Icons.Outlined.Spa, tint = OrynTerracotta)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sanctuary Break", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                                Text(
                                    text = "Temporarily pause discovery while continuing ongoing dialogues.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrynUmber
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OrynSettingsSwitch(
                                checked = account.sanctuaryBreak,
                                onCheckedChange = { paused ->
                                    viewModel.updateAccountAndProfile(
                                        account.copy(sanctuaryBreak = paused),
                                        profile,
                                        if (paused) "Sanctuary Break active — discovery paused" else "Welcome back to Discover"
                                    )
                                },
                                testTag = "settings_sanctuary_break_switch"
                            )
                        }
                    }
                }
            }

            // 1. DISCOVERY & RESONANCE
            SettingsSectionBlock(title = "DISCOVERY & RESONANCE", trailingHeader = "Preferences") {
                SettingsNavRow(
                    icon = Icons.Outlined.FilterList,
                    title = "Dating preferences",
                    subtitle = account.datingPreferences.compactSummaryLabel(),
                    onClick = { activeDialog = ActiveSettingsDialog.DATING_PREFERENCES },
                    testTag = "settings_row_dating_preferences"
                )
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.Outlined.Tune,
                    title = "Age & Proximity",
                    subtitle = "${account.minAge} – ${account.maxAge} years • Within $effectiveMiles miles",
                    onClick = { activeDialog = ActiveSettingsDialog.AGE_PROXIMITY },
                    testTag = "settings_row_age_proximity"
                )
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    title = "Faith & Worldview",
                    subtitle = faithSubtitle,
                    onClick = { activeDialog = ActiveSettingsDialog.FAITH_WORLDVIEW },
                    testTag = "settings_row_faith"
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Outlined.Public,
                    title = "Worldwide Horizon",
                    subtitle = "Allow curated introductions beyond regional limits",
                    checked = account.reachMode == "worldwide",
                    onCheckedChange = { worldwide ->
                        viewModel.updateAccountAndProfile(
                            account.copy(reachMode = if (worldwide) "worldwide" else "local"),
                            profile,
                            if (worldwide) "Worldwide Horizon enabled" else "Regional discovery scope restored"
                        )
                    },
                    testTag = "settings_worldwide_switch"
                )
                SettingsRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(OrynLinen.copy(alpha = 0.55f))
                        .clickable {
                            val next = !account.nonNegotiableBoundaries
                            viewModel.updateAccountAndProfile(
                                account.copy(nonNegotiableBoundaries = next),
                                profile,
                                if (next) "Non-Negotiable Boundaries active" else "Boundaries set to flexible"
                            )
                        }
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_row_boundaries"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Outlined.FilterList,
                        tint = if (account.nonNegotiableBoundaries) OrynSage else OrynTerracotta,
                        containerColor = if (account.nonNegotiableBoundaries) OrynSageSoft else OrynTerracottaSoft
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Non-Negotiable Boundaries", style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        Text("Filters strictly enforced on daily digest", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (account.nonNegotiableBoundaries) OrynSageSoft else OrynSand
                    ) {
                        Text(
                            text = if (account.nonNegotiableBoundaries) "Active" else "Flexible",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (account.nonNegotiableBoundaries) OrynSage else OrynUmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // 2. PRIVACY & SANCTUARY
            SettingsSectionBlock(title = "PRIVACY & SANCTUARY") {
                SettingsToggleRow(
                    icon = Icons.Outlined.VisibilityOff,
                    title = "Discreet Mode",
                    subtitle = "Only appear to souls you select first",
                    checked = account.discreetMode,
                    onCheckedChange = { enabled ->
                        viewModel.updateAccountAndProfile(
                            account.copy(discreetMode = enabled),
                            profile,
                            if (enabled) "Discreet Mode enabled" else "Discreet Mode turned off"
                        )
                    },
                    testTag = "settings_discreet_switch"
                )
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.Outlined.LocationOn,
                    title = "Location Precision",
                    subtitle = locationLabel,
                    onClick = { activeDialog = ActiveSettingsDialog.LOCATION_PRECISION },
                    testTag = "settings_row_location"
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Outlined.Map,
                    title = "Discoverable on Map",
                    subtitle = "Show your privacy-masked zone on Discover Map",
                    checked = account.mapDiscoveryEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.toggleMapDiscoveryOptIn(enabled)
                    },
                    testTag = "settings_map_discovery_switch"
                )
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.Outlined.Palette,
                    title = "Map Style Theme",
                    subtitle = MapStyleTheme.fromKey(account.mapThemeMode).label,
                    onClick = { activeDialog = ActiveSettingsDialog.MAP_THEME },
                    testTag = "settings_row_map_theme"
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Outlined.DoneAll,
                    title = "Read Receipts in Dialogues",
                    subtitle = "Let conversational partners know when reflections are read",
                    checked = account.readReceiptsEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.updateAccountAndProfile(account.copy(readReceiptsEnabled = enabled), profile)
                    },
                    testTag = "settings_read_receipts_switch"
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Outlined.Schedule,
                    title = "Presence Status",
                    subtitle = "Show recency of your presence",
                    checked = account.presenceStatusEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.updateAccountAndProfile(account.copy(presenceStatusEnabled = enabled), profile)
                    },
                    testTag = "settings_presence_switch"
                )
            }

            // 3. DAILY RHYTHM & ECHOES
            SettingsSectionBlock(title = "DAILY RHYTHM & ECHOES") {
                SettingsToggleRow(
                    icon = Icons.Outlined.WbSunny,
                    title = "Daily Standout Digest",
                    subtitle = "Curated introductions delivered daily at ${account.digestTimeLabel}",
                    checked = account.dailyDigestEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.updateAccountAndProfile(account.copy(dailyDigestEnabled = enabled), profile)
                    },
                    testTag = "settings_digest_switch"
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = "Dialogues & Reflection Notes",
                    subtitle = "Instant notification for new messages and replies",
                    checked = account.dialogueNotificationsEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.updateAccountAndProfile(account.copy(dialogueNotificationsEnabled = enabled), profile)
                    },
                    testTag = "settings_dialogue_notif_switch"
                )
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.Outlined.Bedtime,
                    title = "Quiet Sanctuary Hours",
                    subtitle = if (account.quietHoursEnabled) {
                        "Active • Mute notifications ${account.quietHoursStart} – ${account.quietHoursEnd}"
                    } else {
                        "Mute notifications ${account.quietHoursStart} – ${account.quietHoursEnd}"
                    },
                    onClick = { activeDialog = ActiveSettingsDialog.QUIET_HOURS },
                    testTag = "settings_row_quiet_hours"
                )
            }

            // 4. APP EXPERIENCE
            SettingsSectionBlock(title = "APP EXPERIENCE", trailingHeader = "Localization") {
                SettingsNavRow(
                    icon = Icons.Outlined.Translate,
                    title = "App Language",
                    subtitle = "${account.appLanguage} • Translations & regional format",
                    onClick = { activeDialog = ActiveSettingsDialog.LANGUAGE },
                    testTag = "settings_row_language"
                )
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.Outlined.Payments,
                    title = "Currency & Gifts",
                    subtitle = "${account.currencyCode} • For appreciation tokens & membership",
                    onClick = { activeDialog = ActiveSettingsDialog.CURRENCY },
                    testTag = "settings_row_currency"
                )
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "Date & Calendar Format",
                    subtitle = account.dateCalendarFormat,
                    onClick = { activeDialog = ActiveSettingsDialog.DATE_FORMAT },
                    testTag = "settings_row_date_format"
                )
            }

            // 5. SECURITY & CREDENTIALS
            SettingsSectionBlock(title = "SECURITY & CREDENTIALS") {
                SettingsNavRow(
                    icon = Icons.Outlined.ContactMail,
                    title = "Phone & Email",
                    subtitle = maskedCredentials,
                    onClick = { activeDialog = ActiveSettingsDialog.CREDENTIALS },
                    testTag = "settings_row_credentials"
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Outlined.Fingerprint,
                    title = "Passkey & Face ID",
                    subtitle = "Seamless biometric sanctuary entry",
                    checked = account.passkeyEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.updateAccountAndProfile(
                            account.copy(passkeyEnabled = enabled),
                            profile,
                            if (enabled) "Passkey & biometric lock enabled" else "Passkey lock turned off"
                        )
                    },
                    testTag = "settings_passkey_switch"
                )
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.Outlined.Key,
                    title = "Update Master Key",
                    subtitle = account.masterKeyUpdatedLabel,
                    onClick = { activeDialog = ActiveSettingsDialog.MASTER_KEY },
                    testTag = "settings_row_master_key"
                )
            }

            // 6. COMMUNITY & CARE
            SettingsSectionBlock(title = "COMMUNITY & CARE") {
                SettingsNavRow(
                    icon = Icons.Outlined.VerifiedUser,
                    title = "Values & Community Covenant",
                    subtitle = null,
                    onClick = { activeDialog = ActiveSettingsDialog.COVENANT },
                    testTag = "settings_row_covenant"
                )
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.Outlined.Description,
                    title = "Privacy Protocol & Terms",
                    subtitle = null,
                    onClick = { activeDialog = ActiveSettingsDialog.PRIVACY_PROTOCOL },
                    testTag = "settings_row_privacy_protocol"
                )
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.Outlined.SupportAgent,
                    title = "Concierge & Dedicated Support",
                    subtitle = null,
                    onClick = { activeDialog = ActiveSettingsDialog.CONCIERGE },
                    testTag = "settings_row_concierge"
                )
            }

            if (BuildConfig.DEBUG && SyntheticInspectorEntry.IS_AVAILABLE) {
                SyntheticInspectorEntry.SettingsSection(
                    onOpenInspector = { activeDialog = ActiveSettingsDialog.SYNTHETIC_INSPECTOR }
                )
            }

            // Sign Out & Account Closure Footer
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        if (isLocalSession) onSignOutLocal()
                        else signOutFromOryn(credentialManager, scope)
                    }
                    .minimumInteractiveComponentSize()
                    .testTag("settings_sign_out_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = OrynInk, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out of Oryn", style = MaterialTheme.typography.labelLarge, color = OrynInk)
                }
            }

            TextButton(
                onClick = { activeDialog = ActiveSettingsDialog.DELETE_ACCOUNT },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .minimumInteractiveComponentSize()
                    .testTag("settings_delete_account_button")
            ) {
                Text(
                    text = "Close & Delete Account permanently",
                    style = MaterialTheme.typography.labelMedium,
                    color = OrynCrimson
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Oryn Platform • Version 2.4.1 (Linen Edition)",
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynMutedTaupe,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Designed for intentional connections",
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynMutedTaupe,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    when (activeDialog) {
        ActiveSettingsDialog.NONE -> Unit

        ActiveSettingsDialog.EDIT_PROFILE -> {
            ProfileEditModalSheet(
                profile = profile,
                isSaving = isSaving,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onSaveProfile = { updated -> viewModel.updateAccountAndProfile(account, updated) }
            )
        }

        ActiveSettingsDialog.DATING_PREFERENCES -> {
            DatingPreferencesModalSheet(
                initialPreferences = account.datingPreferences,
                isSaving = isSaving,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                initialMinAge = account.minAge,
                initialMaxAge = account.maxAge,
                onSavePreferencesWithAge = { updatedPrefs, newMinAge, newMaxAge ->
                    viewModel.updateDatingPreferences(
                        datingPreferences = updatedPrefs,
                        minAge = newMinAge,
                        maxAge = newMaxAge
                    )
                }
            )
        }

        ActiveSettingsDialog.AGE_PROXIMITY -> {
            SettingsAgeProximitySheet(
                account = account,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onApply = { minA, maxA, miles ->
                    val km = (miles * 1.60934).roundToLong().coerceIn(5L, 500L)
                    viewModel.updateAccountAndProfile(
                        account.copy(minAge = minA, maxAge = maxA, distanceMiles = miles, maxDistanceKm = km),
                        profile,
                        "Discovery window updated to $minA–$maxA yrs within $miles mi"
                    )
                }
            )
        }

        ActiveSettingsDialog.FAITH_WORLDVIEW -> {
            SettingsFaithPreferencesSheet(
                account = account,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onApply = { openToAll, accepted ->
                    viewModel.updateAccountAndProfile(
                        account.copy(openToAllTraditions = openToAll, acceptedTraditions = accepted),
                        profile
                    )
                },
                onEditOwnWorldview = { activeDialog = ActiveSettingsDialog.EDIT_PROFILE },
                onApplyHybridConstraints = { openToAll, accepted, sameRel, sameBr, sameSch, acceptUnk ->
                    viewModel.updateAccountAndProfile(
                        account.copy(
                            openToAllTraditions = openToAll,
                            acceptedTraditions = accepted,
                            requireSameReligion = sameRel,
                            requireSameBranch = sameBr,
                            requireSameSchool = sameSch,
                            acceptUnknownReligiousDetails = acceptUnk
                        ),
                        profile,
                        "Faith & compatibility boundaries saved"
                    )
                }
            )
        }

        ActiveSettingsDialog.LOCATION_PRECISION -> {
            SettingsLocationPrecisionSheet(
                account = account,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onSelectPrecision = { prec ->
                    viewModel.updateAccountAndProfile(account.copy(locationPrecision = prec), profile)
                },
                onOpenMapboxHaloPicker = { activeDialog = ActiveSettingsDialog.MAPBOX_ZONE }
            )
        }

        ActiveSettingsDialog.MAPBOX_ZONE -> {
            ProfileMapboxZoneModalSheet(
                viewModel = viewModel,
                account = account,
                mapboxResults = mapboxResults,
                isSearching = isSearchingPlaces,
                isSaving = isSaving,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onApplyZone = { updatedAcc ->
                    val miles = (updatedAcc.maxDistanceKm / 1.60934).roundToLong().toInt().coerceIn(2, 120)
                    val effectiveMapOptIn = updatedAcc.mapDiscoveryEnabled && !updatedAcc.discreetMode
                    viewModel.updateAccountAndProfile(
                        updatedAcc.copy(distanceMiles = miles),
                        profile.copy(
                            latitude = updatedAcc.latitude,
                            longitude = updatedAcc.longitude,
                            cityName = updatedAcc.cityName,
                            neighborhoodName = updatedAcc.neighborhoodName,
                            geohash = GeohashHelper.encode(updatedAcc.latitude, updatedAcc.longitude, 5),
                            locationPrecision = updatedAcc.locationPrecision,
                            mapDiscoveryEnabled = effectiveMapOptIn
                        ),
                        bannerFeedback = "Privacy Halo & Mapbox settings synced"
                    )
                }
            )
        }

        ActiveSettingsDialog.MAP_THEME -> {
            SettingsSingleOptionSheet(
                title = "Map Style Theme",
                subtitle = "Choose cartography theme for ORYN Discover Map",
                options = MapStyleTheme.entries.map { it.label },
                currentSelection = MapStyleTheme.fromKey(account.mapThemeMode).label,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onSelect = { label ->
                    val chosen = MapStyleTheme.entries.firstOrNull { it.label == label } ?: MapStyleTheme.AUTO
                    viewModel.setMapTheme(chosen)
                }
            )
        }

        ActiveSettingsDialog.QUIET_HOURS -> {
            SettingsQuietHoursSheet(
                account = account,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onApply = { enabled, start, end ->
                    viewModel.updateAccountAndProfile(
                        account.copy(quietHoursEnabled = enabled, quietHoursStart = start, quietHoursEnd = end),
                        profile
                    )
                }
            )
        }

        ActiveSettingsDialog.LANGUAGE -> {
            SettingsSingleOptionSheet(
                title = "App Language",
                subtitle = "Translations & regional formatting across Oryn",
                options = listOf("English (UK)", "English (US)", "Arabic (العربية)", "French (Français)", "Urdu (اردو)", "Turkish (Türkçe)"),
                currentSelection = account.appLanguage,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onSelect = { lang ->
                    viewModel.updateAccountAndProfile(account.copy(appLanguage = lang), profile, "Language set to $lang")
                }
            )
        }

        ActiveSettingsDialog.CURRENCY -> {
            SettingsSingleOptionSheet(
                title = "Currency & Gifts",
                subtitle = "Used for appreciation tokens and membership display",
                options = listOf("GBP (£)", "USD ($)", "EUR (€)", "CAD ($)", "AED (د.إ)"),
                currentSelection = account.currencyCode,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onSelect = { cur ->
                    viewModel.updateAccountAndProfile(account.copy(currencyCode = cur), profile, "Currency set to $cur")
                }
            )
        }

        ActiveSettingsDialog.DATE_FORMAT -> {
            SettingsSingleOptionSheet(
                title = "Date & Calendar Format",
                subtitle = "Choose how dates and rhythm notes appear",
                options = listOf(
                    "DD/MM/YYYY • Gregorian & Hijri rhythm notes",
                    "MM/DD/YYYY • Gregorian & Hijri rhythm notes",
                    "DD/MM/YYYY • Gregorian only",
                    "YYYY-MM-DD • ISO & Lunar calendar"
                ),
                currentSelection = account.dateCalendarFormat,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onSelect = { fmt ->
                    viewModel.updateAccountAndProfile(account.copy(dateCalendarFormat = fmt), profile, "Calendar format updated")
                }
            )
        }

        ActiveSettingsDialog.CREDENTIALS -> {
            SettingsCredentialsSheet(
                account = account,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onOpenAccountRecovery = onOpenAccountRecovery,
                onUpdateEmail = { newMail ->
                    viewModel.updateAccountAndProfile(account.copy(email = newMail), profile, "Contact email updated")
                }
            )
        }

        ActiveSettingsDialog.MASTER_KEY -> {
            SettingsMasterKeySheet(
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onConfirmMasterKey = { viewModel.updateMasterKey(account, profile) },
                onOpenFullRecovery = onOpenAccountRecovery
            )
        }

        ActiveSettingsDialog.COVENANT -> {
            SettingsCovenantAndPrivacySheet(showPrivacyProtocol = false, onDismiss = { activeDialog = ActiveSettingsDialog.NONE })
        }

        ActiveSettingsDialog.PRIVACY_PROTOCOL -> {
            SettingsCovenantAndPrivacySheet(showPrivacyProtocol = true, onDismiss = { activeDialog = ActiveSettingsDialog.NONE })
        }

        ActiveSettingsDialog.CONCIERGE -> {
            SettingsConciergeDialog(
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onSubmit = viewModel::submitConciergeRequest
            )
        }

        ActiveSettingsDialog.DELETE_ACCOUNT -> {
            SettingsDeleteAccountDialog(
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
                onConfirmDelete = {
                    viewModel.deleteAccountAndSignOut {
                        if (isLocalSession) onSignOutLocal()
                        else signOutFromOryn(credentialManager, scope)
                    }
                }
            )
        }

        ActiveSettingsDialog.SYNTHETIC_INSPECTOR -> {
            if (BuildConfig.DEBUG && SyntheticInspectorEntry.IS_AVAILABLE) {
                SyntheticInspectorEntry.InspectorModal(
                    seekerAccount = account,
                    seekerProfile = profile,
                    isLiveSession = !isLocalSession,
                    isSyncingFakePool = isSyncingFakePool,
                    syncProgress = fakePoolSyncProgress,
                    onGenerate1000PoolToFirestore = { regenerate ->
                        viewModel.syncFakePoolToFirestoreNow(regenerateRandom = regenerate)
                    },
                    onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionBlock(
    title: String,
    trailingHeader: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = OrynUmber,
                fontWeight = FontWeight.Bold
            )
            if (!trailingHeader.isNullOrBlank()) {
                Text(
                    text = trailingHeader,
                    style = MaterialTheme.typography.labelMedium,
                    color = OrynTerracotta
                )
            }
        }
        OrynEditorialCard(containerColor = OrynAlabaster, modifier = Modifier.fillMaxWidth()) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = OrynInk)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OrynUmber)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = OrynMutedTaupe,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = OrynInk)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OrynUmber)
        }
        Spacer(modifier = Modifier.width(8.dp))
        OrynSettingsSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            testTag = testTag
        )
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color = OrynUmber,
    containerColor: Color = OrynLinen
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = Modifier.size(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun OrynSettingsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = OrynCream,
            checkedTrackColor = OrynEspresso,
            uncheckedThumbColor = OrynCream,
            uncheckedTrackColor = OrynSand,
            uncheckedBorderColor = Color.Transparent
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        color = OrynOutline.copy(alpha = 0.7f),
        thickness = 1.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}
