package com.example.debug

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.OrynFakePoolSeedData
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynAmber
import com.example.ui.theme.OrynAmberSoft
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynMutedTaupe
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynSurfacePure
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object SyntheticInspectorEntry {
    const val IS_AVAILABLE: Boolean = true

    @Composable
    fun SettingsSection(onOpenInspector: () -> Unit) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "DEVELOPER SANDBOX (DEBUG ONLY)",
                style = MaterialTheme.typography.labelSmall,
                color = OrynTerracotta,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = OrynSurfacePure,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenInspector)
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_row_synthetic_inspector"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(OrynAmberSoft, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Science,
                            contentDescription = "Open Synthetic Inspector",
                            tint = OrynAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Synthetic Profile Inspector",
                            style = MaterialTheme.typography.titleSmall,
                            color = OrynInk
                        )
                        Text(
                            text = "100-user scenario matrix & 1,000-user random Firebase pool generator",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = OrynMutedTaupe
                    )
                }
            }
        }
    }

    @Composable
    fun InspectorModal(
        seekerAccount: UserAccount,
        seekerProfile: DiscoveryProfile,
        isLiveSession: Boolean = false,
        isSyncingFakePool: Boolean = false,
        syncProgress: Pair<Int, Int>? = null,
        onGenerate1000PoolToFirestore: (Boolean) -> Unit = {},
        onDismiss: () -> Unit
    ) {
        val context = LocalContext.current
        var sourceMode by remember {
            mutableStateOf(if (isLiveSession) "firebase" else "local1000")
        }
        var localRandomRevision by remember { mutableStateOf(0) }
        var liveRecords by remember { mutableStateOf<List<SyntheticRecordWrapper>>(emptyList()) }
        var liveStatusNote by remember { mutableStateOf("Showing 1,000 randomized preference-based users") }

        val localCohort = remember { SyntheticScenarioSuite.generateLocalCohort() }
        val local1000Cohort = remember(localRandomRevision) {
            SyntheticDiscoverBridge.random1000DiscoverProfiles().map { profile ->
                SyntheticRecordWrapper(
                    profile = profile,
                    seedBatchId = OrynFakePoolSeedData.RANDOM_POOL_BATCH_ID,
                    scenario = "random_preference_pool",
                    isSynthetic = true,
                    preferredAgeMin = 18,
                    preferredAgeMax = 77,
                    preferredMaxDistanceKm = 80,
                    datingPreferences = profile.datingPreferences
                )
            }
        }

        LaunchedEffect(sourceMode, isSyncingFakePool, localRandomRevision) {
            when (sourceMode) {
                "local1000" -> {
                    liveStatusNote = "Local 1,000 randomized preference pool (500 Man / 500 Woman)"
                    return@LaunchedEffect
                }
                "local100" -> {
                    liveStatusNote = "Local 100-profile dev cohort (50 Man / 50 Woman)"
                    return@LaunchedEffect
                }
            }
            if (isSyncingFakePool) {
                val p = syncProgress
                liveStatusNote = if (p != null) {
                    "Writing random pool to Firebase Firestore (${p.first}/${p.second})..."
                } else {
                    "Writing 1,000 random users to Firebase Firestore..."
                }
                return@LaunchedEffect
            }
            val signedInUid = Firebase.auth.currentUser?.uid
            if (signedInUid == null) {
                liveStatusNote = "Sign in with Google first to generate or query 1,000 users in Firestore /profiles"
                liveRecords = emptyList()
                return@LaunchedEffect
            }
            liveStatusNote = "Querying Firestore /profiles where discoverable == true (up to 1,250)..."
            try {
                val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                val snap = db.collection("profiles")
                    .whereEqualTo("discoverable", true)
                    .limit(1500)
                    .get()
                    .await()
                val parsed = snap.documents.mapNotNull { SyntheticScenarioSuite.fromSnapshot(it) }
                liveRecords = parsed
                val pool1000Count = parsed.count { it.seedBatchId == OrynFakePoolSeedData.RANDOM_POOL_BATCH_ID }
                liveStatusNote = if (parsed.isEmpty()) {
                    "0 synthetic profiles found in Firestore yet. Tap Generate 1,000 Random Users below."
                } else {
                    "Loaded ${parsed.size} synthetic profile(s) from Firebase Firestore ($pool1000Count in random 1,000 pool)."
                }
            } catch (e: Exception) {
                liveStatusNote = "Firestore query failed: ${e.message ?: "unavailable"}"
                liveRecords = emptyList()
            }
        }

        val activeRecords = when (sourceMode) {
            "firebase" -> liveRecords
            "local100" -> localCohort
            else -> local1000Cohort
        }
        val scenarioDiagnostics = remember(activeRecords) {
            if (activeRecords.isEmpty() || activeRecords.all { it.scenario == "random_preference_pool" }) {
                emptyList()
            } else {
                SyntheticScenarioSuite.evaluateAllScenarios(activeRecords)
            }
        }

        var genderFilter by remember { mutableStateOf("ALL") }
        var scenarioFilter by remember { mutableStateOf("ALL") }

        val filtered = remember(activeRecords, genderFilter, scenarioFilter) {
            activeRecords.filter { item ->
                (genderFilter == "ALL" || item.profile.gender == genderFilter) &&
                    (scenarioFilter == "ALL" || item.scenario == scenarioFilter)
            }
        }

        val maleCount = activeRecords.count { it.profile.gender == "Man" }
        val femaleCount = activeRecords.count { it.profile.gender == "Woman" }
        val verifiedCount = activeRecords.count {
            it.profile.idVerified || it.profile.photoVerified || it.profile.phoneVerified
        }

        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                shape = RoundedCornerShape(24.dp),
                color = OrynCream
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(OrynAlabaster)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BugReport,
                            contentDescription = null,
                            tint = OrynEspresso
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Synthetic Inspector (Debug)",
                                style = MaterialTheme.typography.titleMedium,
                                color = OrynInk
                            )
                            Text(
                                text = liveStatusNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = OrynUmber
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close inspector", tint = OrynInk)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = sourceMode == "local1000",
                                    onClick = { sourceMode = "local1000" },
                                    label = { Text("Demo 1000 Random") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = OrynEspresso,
                                        selectedLabelColor = OrynCream
                                    )
                                )
                                FilterChip(
                                    selected = sourceMode == "local100",
                                    onClick = { sourceMode = "local100" },
                                    label = { Text("Local 100 Cohort") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = OrynEspresso,
                                        selectedLabelColor = OrynCream
                                    )
                                )
                                FilterChip(
                                    selected = sourceMode == "firebase",
                                    onClick = { sourceMode = "firebase" },
                                    label = { Text("Firebase Firestore (1000 Pool)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = OrynEspresso,
                                        selectedLabelColor = OrynCream
                                    )
                                )
                            }
                        }

                        if (sourceMode == "local1000") {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = OrynSurfacePure,
                                    border = BorderStroke(1.dp, OrynOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "DEMO 1,000 RANDOM POOL",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OrynTerracotta,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Active alongside demo profiles in Interactive Demo Discover.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = OrynUmber
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                SyntheticDiscoverBridge.regenerateRandom1000Profiles()
                                                OrynCompatibilityEngine.invalidateAllCachedScores()
                                                localRandomRevision += 1
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = OrynTerracotta,
                                                contentColor = OrynCream
                                            )
                                        ) {
                                            Text("Regen 1000")
                                        }
                                    }
                                }
                            }
                        }

                        if (sourceMode == "firebase") {
                            item {
                                val signedIn = isLiveSession && Firebase.auth.currentUser != null
                                val pool1000Count = liveRecords.count {
                                    it.seedBatchId == OrynFakePoolSeedData.RANDOM_POOL_BATCH_ID
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = OrynSurfacePure,
                                    border = BorderStroke(1.dp, OrynOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "1,000 RANDOM PREFERENCE POOL ON FIREBASE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OrynTerracotta,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (signedIn) {
                                                "Generates 1,000 randomized profiles (500 Men / 500 Women) derived from randomized age, ethnicity, heritage, faith, lifestyle, and family preferences."
                                            } else {
                                                "Sign in with Google on the live Firebase session to write or regenerate the 1,000 random-preference user pool in Firestore."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OrynUmber
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { onGenerate1000PoolToFirestore(false) },
                                                enabled = signedIn && !isSyncingFakePool,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = OrynEspresso,
                                                    contentColor = OrynCream
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("inspector_generate_1000_firebase_button")
                                            ) {
                                                val progressText = syncProgress?.let { "${it.first}/${it.second}" }
                                                    ?: "$pool1000Count/${OrynFakePoolSeedData.RANDOM_POOL_SIZE}"
                                                Text(
                                                    text = if (isSyncingFakePool) "Seeding $progressText..."
                                                    else if (pool1000Count >= OrynFakePoolSeedData.RANDOM_POOL_SIZE) "Verify 1000 ($pool1000Count)"
                                                    else "Generate 1000 ($pool1000Count)"
                                                )
                                            }
                                            if (pool1000Count > 0) {
                                                Button(
                                                    onClick = { onGenerate1000PoolToFirestore(true) },
                                                    enabled = signedIn && !isSyncingFakePool,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = OrynTerracotta,
                                                        contentColor = OrynCream
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("inspector_regenerate_1000_firebase_button")
                                                ) {
                                                    Text("Regenerate Fresh 1000")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = OrynSurfacePure,
                                border = BorderStroke(1.dp, OrynOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MetricBlock("Total", "${activeRecords.size}")
                                    MetricBlock("Man → Woman", "$maleCount")
                                    MetricBlock("Woman → Man", "$femaleCount")
                                    MetricBlock("Claim Verified", "$verifiedCount")
                                }
                            }
                        }

                        if (scenarioDiagnostics.isNotEmpty()) {
                            item {
                                Text(
                                    text = "AUTOMATED 9-SCENARIO VERIFICATION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynTerracotta
                                )
                            }
                            items(scenarioDiagnostics, key = { it.scenarioId }) { diag ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (diag.passed) OrynSageSoft else OrynCrimsonSoft,
                                    border = BorderStroke(1.dp, OrynOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = if (diag.passed) OrynSage else OrynCrimson,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${diag.title} (${diag.sampleCount})",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = OrynInk
                                            )
                                            Text(
                                                text = "Expected: ${diag.expectedOutcome}\nObserved: ${diag.observedOutcome}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = OrynUmber
                                            )
                                        }
                                        Text(
                                            text = if (diag.passed) "PASS" else "FAIL",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (diag.passed) OrynSage else OrynCrimson
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "SYNTHETIC PROFILES (${filtered.size}) • Seeker: ${seekerProfile.gender}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrynTerracotta
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("ALL", "Man", "Woman").forEach { g ->
                                    FilterChip(
                                        selected = genderFilter == g,
                                        onClick = { genderFilter = g },
                                        label = { Text(g) }
                                    )
                                }
                                listOf(
                                    "ALL" to "All Scenarios",
                                    "high_compatibility" to "High",
                                    "incompatible_age" to "Bad Age",
                                    "no_eligible_candidates" to "0 Match",
                                    "asymmetric_mutual_preferences" to "Asymmetric"
                                ).forEach { (id, label) ->
                                    FilterChip(
                                        selected = scenarioFilter == id,
                                        onClick = { scenarioFilter = id },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        items(filtered.take(40), key = { it.profile.userId }) { item ->
                            val gm = OrynCompatibilityEngine.genderMatch(seekerProfile, item.profile)
                            val eval = OrynCompatibilityEngine.evaluate(
                                seekerAccount,
                                seekerProfile,
                                item.profile
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = OrynSurfacePure,
                                border = BorderStroke(1.dp, OrynOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${item.profile.displayName}, ${item.profile.age} • ${item.profile.gender}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = OrynInk
                                        )
                                        Text(
                                            text = "GenderMatch=$gm • ${eval.scorePercent}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (gm == 1) OrynSage else OrynMutedTaupe
                                        )
                                    }
                                    Text(
                                        text = "${item.profile.faithHierarchyLabel()} • ${item.profile.cityName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OrynUmber
                                    )
                                    Text(
                                        text = "interestedIn=${item.profile.interestedIn} | idVerified=${item.profile.idVerified} | ${item.scenario}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OrynMutedTaupe
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun MetricBlock(label: String, value: String) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = OrynInk)
            Text(label, style = MaterialTheme.typography.labelSmall, color = OrynUmber)
        }
    }
}
