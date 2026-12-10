package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.catalog.FaithTierSelection
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.IdDocumentType
import com.example.domain.model.IdVerificationTelemetry
import com.example.domain.model.MapboxPlace
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender
import com.example.ui.components.IdentityScannerCard
import com.example.ui.components.MultilingualWorldviewResolverCard
import com.example.ui.components.OrynHeightSliderSheet
import com.example.ui.components.OrynInputField
import com.example.ui.components.OrynOutlinedButton
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynSelectableChip
import com.example.ui.components.StructuredBeliefsAndIntentionsSection
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynTerracotta
import com.example.ui.viewmodel.OrynViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileEditModalSheet(
    profile: DiscoveryProfile,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveProfile: (DiscoveryProfile) -> Unit
) {
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var gender by remember(profile.gender) {
        val raw = profile.gender.trim()
        mutableStateOf(if (raw.equals("Man", ignoreCase = true)) "Man" else "Woman")
    }
    var occupation by remember(profile.occupation) { mutableStateOf(profile.occupation) }
    var education by remember(profile.education) { mutableStateOf(profile.education) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var heightCm by remember(profile.heightCm) { mutableIntStateOf(profile.heightCm.coerceIn(140, 215)) }
    var faithSel by remember(profile) {
        mutableStateOf(
            FaithTierSelection(
                tradition = profile.faith.ifBlank { "Muslim" },
                branch = profile.faithBranch.ifBlank { "Sunni" },
                schoolOfThought = profile.schoolOfThought.ifBlank { "Hanafi" },
                practiceCadence = profile.practiceLevel.ifBlank { "Practicing Regularly" },
                dietaryLiving = profile.dietaryLiving,
                reflectionHabit = profile.reflectionHabit,
                customTraditionWriteIn = profile.customFaithWriteIn,
                beliefs = profile.beliefs,
                religiousPractices = profile.religiousPractices,
                marriageIntention = profile.marriageIntention,
                familyExpectations = profile.familyExpectations
            )
        )
    }
    var showHeightModal by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val totalInches = (heightCm / 2.54).roundToInt()
    val heightFormatted = "${totalInches / 12}'${totalInches % 12}\" ($heightCm cm)"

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
            Text("Edit Profile & 3-Tier Worldview", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)

            OrynInputField(label = "Display Name", value = displayName, onValueChange = { displayName = it }, placeholder = "Your name")

            Text("IDENTITY", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Woman", "Man").forEach { option ->
                    OrynSelectableChip(
                        label = option,
                        selected = gender.equals(option, ignoreCase = true),
                        onClick = { gender = option }
                    )
                }
            }

            OrynInputField(label = "Occupation", value = occupation, onValueChange = { occupation = it }, placeholder = "e.g. Architectural Designer")
            OrynInputField(label = "Education", value = education, onValueChange = { education = it }, placeholder = "e.g. Master's Degree")
            OrynOutlinedButton(
                text = "Height & Stature: $heightFormatted",
                leadingIcon = Icons.Filled.Height,
                onClick = { showHeightModal = true },
                modifier = Modifier.fillMaxWidth()
            )
            OrynInputField(label = "Bio", value = bio, onValueChange = { bio = it.take(450) }, placeholder = "Your intentional story...", singleLine = false)

            MultilingualWorldviewResolverCard(
                selection = faithSel,
                onSelectionChange = {
                    faithSel = it
                    validationError = null
                }
            )

            Text("1. TRADITION / WORLDVIEW", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynFaithCatalog.tier1Traditions.forEach { t ->
                    OrynSelectableChip(
                        label = t,
                        selected = faithSel.tradition == t,
                        onClick = {
                            val b = OrynFaithCatalog.branchesFor(t).firstOrNull() ?: "Other"
                            val s = OrynFaithCatalog.schoolsFor(b).firstOrNull() ?: "Other"
                            faithSel = faithSel.copy(tradition = t, branch = b, schoolOfThought = s)
                            validationError = null
                        }
                    )
                }
            }
            if (faithSel.tradition == "Other") {
                OrynInputField(
                    label = "Specify Worldview (Required)",
                    value = faithSel.customTraditionWriteIn,
                    onValueChange = { faithSel = faithSel.copy(customTraditionWriteIn = it); validationError = null },
                    placeholder = "Enter tradition..."
                )
            }

            Text("2. BRANCH", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynFaithCatalog.branchesFor(faithSel.tradition).forEach { b ->
                    OrynSelectableChip(
                        label = b,
                        selected = faithSel.branch == b,
                        onClick = {
                            val s = OrynFaithCatalog.schoolsFor(b).firstOrNull() ?: "Other"
                            faithSel = faithSel.copy(branch = b, schoolOfThought = s)
                            validationError = null
                        }
                    )
                }
            }
            if (faithSel.branch == "Other") {
                OrynInputField(
                    label = "Specify Branch (Required)",
                    value = faithSel.customBranchWriteIn,
                    onValueChange = { faithSel = faithSel.copy(customBranchWriteIn = it); validationError = null },
                    placeholder = "Enter branch..."
                )
            }

            Text("3. SCHOOL OF THOUGHT / PRACTICE", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrynFaithCatalog.schoolsFor(faithSel.branch).forEach { s ->
                    OrynSelectableChip(
                        label = s,
                        selected = faithSel.schoolOfThought == s,
                        onClick = {
                            faithSel = faithSel.copy(schoolOfThought = s)
                            validationError = null
                        }
                    )
                }
            }
            if (faithSel.schoolOfThought == "Other") {
                OrynInputField(
                    label = "Specify School of Thought (Required)",
                    value = faithSel.customSchoolWriteIn,
                    onValueChange = { faithSel = faithSel.copy(customSchoolWriteIn = it); validationError = null },
                    placeholder = "Enter school of thought..."
                )
            }

            StructuredBeliefsAndIntentionsSection(
                selection = faithSel,
                onSelectionChange = {
                    faithSel = it
                    validationError = null
                }
            )

            if (!validationError.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(14.dp), color = OrynCrimsonSoft, border = BorderStroke(1.dp, OrynCrimson.copy(alpha = 0.25f))) {
                    Text(validationError ?: "", style = MaterialTheme.typography.bodySmall, color = OrynCrimson, modifier = Modifier.padding(12.dp))
                }
            }

            OrynPrimaryButton(
                text = "Save Profile Changes",
                isLoading = isSaving,
                onClick = {
                    val err = faithSel.validate()
                    if (err != null) {
                        validationError = err
                        return@OrynPrimaryButton
                    }
                    val resolvedRel = faithSel.resolvedTradition()
                    val resolvedBranch = faithSel.resolvedBranch()
                    val resolvedSchool = faithSel.resolvedSchool()
                    val hierarchy = ReligiousOntologyRegistry.defaultRegistry.resolveWorldviewHierarchy(
                        resolvedRel,
                        resolvedBranch,
                        resolvedSchool
                    )
                    onSaveProfile(
                        profile.copy(
                            displayName = displayName.trim().ifBlank { profile.displayName },
                            gender = gender,
                            interestedIn = defaultInterestedInForGender(gender),
                            occupation = occupation.trim(),
                            education = education.trim(),
                            bio = bio.trim(),
                            heightCm = heightCm,
                            faith = resolvedRel,
                            faithBranch = resolvedBranch,
                            schoolOfThought = resolvedSchool,
                            practiceLevel = faithSel.practiceCadence,
                            dietaryLiving = faithSel.dietaryLiving,
                            reflectionHabit = faithSel.reflectionHabit,
                            customFaithWriteIn = faithSel.customTraditionWriteIn,
                            religionId = hierarchy.first.resolvedConceptId.orEmpty(),
                            branchId = hierarchy.second.resolvedConceptId.orEmpty(),
                            schoolId = hierarchy.third.resolvedConceptId.orEmpty(),
                            beliefs = faithSel.beliefs,
                            religiousPractices = faithSel.religiousPractices,
                            marriageIntention = faithSel.marriageIntention,
                            familyExpectations = faithSel.familyExpectations
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().testTag("save_profile_edit_button")
            )
            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (showHeightModal) {
        OrynHeightSliderSheet(
            initialHeightCm = heightCm,
            onDismiss = { showHeightModal = false },
            onConfirmCm = { heightCm = it }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileIdScannerModalSheet(
    telemetry: IdVerificationTelemetry,
    onSelectDocumentType: (IdDocumentType) -> Unit,
    onCaptureDocument: () -> Unit,
    onCaptureSelfie: () -> Unit,
    onToggleLowLightIssue: () -> Unit,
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
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text("Identity Verification Vault", style = MaterialTheme.typography.headlineMedium, color = OrynInk)
            Spacer(modifier = Modifier.height(10.dp))
            IdentityScannerCard(
                telemetry = telemetry,
                onSelectDocumentType = onSelectDocumentType,
                onCaptureDocument = onCaptureDocument,
                onCaptureSelfie = onCaptureSelfie,
                onToggleLowLightIssue = onToggleLowLightIssue
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun ProfileMapboxZoneModalSheet(
    viewModel: OrynViewModel,
    account: UserAccount,
    mapboxResults: List<MapboxPlace>,
    isSearching: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onApplyZone: (UserAccount) -> Unit,
    onOpenMatchChat: (String) -> Unit = {}
) {
    PrivacyHaloMapboxSheet(
        viewModel = viewModel,
        account = account,
        mapboxResults = mapboxResults,
        isSearching = isSearching,
        isSaving = isSaving,
        onDismiss = onDismiss,
        onApplyZone = onApplyZone,
        onOpenMatchChat = onOpenMatchChat
    )
}
