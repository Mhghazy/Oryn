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
import com.example.domain.model.displayGenderLabel
import com.example.ui.components.AdaptiveGeoHierarchySelector
import com.example.ui.components.BilingualFaithSelectorSection
import com.example.ui.components.FamilyAndLanguageSection
import com.example.ui.components.FemaleHijabStatusSelector
import com.example.ui.components.IdentityScannerCard
import com.example.ui.components.MultiNationalitySelector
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
        mutableStateOf(if (raw.equals("Man", ignoreCase = true) || raw.equals("Male", ignoreCase = true)) "Man" else "Woman")
    }
    var hijabStatus by remember(profile.hijabStatus) {
        mutableStateOf(
            when {
                profile.hijabStatus.equals(OrynFaithCatalog.HIJAB_STATUS_HIJAB, ignoreCase = true) -> OrynFaithCatalog.HIJAB_STATUS_HIJAB
                profile.hijabStatus.equals(OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB, ignoreCase = true) -> OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB
                else -> OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED
            }
        )
    }
    var maritalStatus by remember(profile.maritalStatus) {
        mutableStateOf(profile.maritalStatus.ifBlank { "Single" })
    }
    var marriageIntention by remember(profile.marriageIntention) {
        mutableStateOf(profile.marriageIntention.ifBlank { OrynFaithCatalog.marriageIntentionOptions.first() })
    }
    var nativeLanguage by remember(profile.nativeLanguage) {
        mutableStateOf(profile.nativeLanguage.ifBlank { profile.languagePreferences.firstOrNull() ?: "English" })
    }
    var spokenLanguages by remember(profile.spokenLanguages) {
        mutableStateOf(profile.spokenLanguages.ifEmpty { profile.languagePreferences })
    }
    var hasChildren by remember(profile.hasChildren, profile.childrenCount) {
        mutableStateOf(profile.hasChildren == true || profile.childrenCount > 0)
    }
    var childrenCount by remember(profile.childrenCount) { mutableIntStateOf(profile.childrenCount.coerceIn(0, 15)) }
    var willingToMarryWithChildren by remember(profile.willingToMarryWithChildren) {
        mutableStateOf(profile.willingToMarryWithChildren.ifBlank { "Open" })
    }
    var nationalities by remember(profile.nationalities, profile.primaryNationality) {
        mutableStateOf(profile.resolvedNationalities())
    }
    var originGeo by remember(profile.originGeo) { mutableStateOf(profile.resolvedOriginGeo()) }
    var residenceGeo by remember(profile.residenceGeo) { mutableStateOf(profile.resolvedResidenceGeo()) }
    var occupation by remember(profile.occupation) { mutableStateOf(profile.occupation) }
    var education by remember(profile.education) { mutableStateOf(profile.education) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var heightCm by remember(profile.heightCm) { mutableIntStateOf(profile.heightCm.coerceIn(140, 215)) }
    var faithSel by remember(profile) {
        val initialTradition = when {
            profile.faith.equals("Muslim", ignoreCase = true) -> "Islam"
            profile.faith.equals("Christian", ignoreCase = true) -> "Christianity"
            profile.faith.isBlank() -> "Islam"
            else -> profile.faith
        }
        mutableStateOf(
            FaithTierSelection(
                tradition = initialTradition,
                branch = profile.faithBranch.ifBlank { OrynFaithCatalog.branchesFor(initialTradition).firstOrNull().orEmpty() },
                schoolOfThought = profile.schoolOfThought.ifBlank { "Hanafi" },
                practiceCadence = profile.practiceLevel.ifBlank { "Practicing Regularly" },
                dietaryLiving = profile.dietaryLiving,
                reflectionHabit = profile.reflectionHabit,
                customTraditionWriteIn = profile.customFaithWriteIn,
                beliefs = profile.beliefs,
                religiousPractices = profile.religiousPractices,
                marriageIntention = profile.marriageIntention.ifBlank { OrynFaithCatalog.marriageIntentionOptions.first() },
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
            Text("Edit Marriage Profile & Faith", style = MaterialTheme.typography.headlineMedium, color = OrynEspresso)

            OrynInputField(label = "Display Name", value = displayName, onValueChange = { displayName = it }, placeholder = "Your name")

            Text("IDENTITY", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Woman", "Man").forEach { option ->
                    OrynSelectableChip(
                        label = displayGenderLabel(option),
                        selected = gender.equals(option, ignoreCase = true),
                        onClick = { gender = option }
                    )
                }
            }

            if (gender.equals("Woman", ignoreCase = true)) {
                FemaleHijabStatusSelector(
                    selectedHijabStatus = hijabStatus,
                    onHijabStatusChange = { hijabStatus = it }
                )
            }

            FamilyAndLanguageSection(
                maritalStatus = maritalStatus,
                onMaritalStatusChange = { maritalStatus = it },
                marriageIntention = marriageIntention,
                onMarriageIntentionChange = { marriageIntention = it },
                nativeLanguage = nativeLanguage,
                onNativeLanguageChange = { nativeLanguage = it },
                spokenLanguages = spokenLanguages,
                onSpokenLanguagesChange = { spokenLanguages = it },
                hasChildren = hasChildren,
                onHasChildrenChange = { hasChildren = it },
                childrenCount = childrenCount,
                onChildrenCountChange = { childrenCount = it },
                willingToMarryWithChildren = willingToMarryWithChildren,
                onWillingToMarryWithChildrenChange = { willingToMarryWithChildren = it }
            )

            MultiNationalitySelector(
                title = "Current Nationality / Nationalities",
                subtitle = "Stored independently from origin and residence.",
                selectedNationalities = nationalities,
                onNationalitiesChange = { nationalities = it },
                testTagPrefix = "edit_nat"
            )

            AdaptiveGeoHierarchySelector(
                title = "Country & Location of Origin (5-Tier)",
                value = originGeo,
                onValueChange = { originGeo = it },
                testTagPrefix = "edit_origin_geo"
            )

            AdaptiveGeoHierarchySelector(
                title = "Current Residence Hierarchy (5-Tier)",
                value = residenceGeo,
                onValueChange = { residenceGeo = it },
                testTagPrefix = "edit_residence_geo"
            )

            OrynInputField(label = "Occupation", value = occupation, onValueChange = { occupation = it }, placeholder = "e.g. Architectural Designer")
            OrynInputField(label = "Education", value = education, onValueChange = { education = it }, placeholder = "e.g. Master's Degree")
            OrynOutlinedButton(
                text = "Height & Stature: $heightFormatted",
                leadingIcon = Icons.Filled.Height,
                onClick = { showHeightModal = true },
                modifier = Modifier.fillMaxWidth()
            )
            OrynInputField(label = "Marriage Bio", value = bio, onValueChange = { bio = it.take(450) }, placeholder = "Your values and vision for marriage...", singleLine = false)

            MultilingualWorldviewResolverCard(
                selection = faithSel,
                onSelectionChange = {
                    faithSel = it
                    validationError = null
                }
            )

            BilingualFaithSelectorSection(
                tradition = faithSel.tradition,
                customTraditionWriteIn = faithSel.customTraditionWriteIn,
                branch = faithSel.branch,
                customBranchWriteIn = faithSel.customBranchWriteIn,
                schoolOfThought = faithSel.schoolOfThought,
                customSchoolWriteIn = faithSel.customSchoolWriteIn,
                onTraditionChange = { faithSel = faithSel.copy(tradition = it); validationError = null },
                onCustomTraditionWriteInChange = { faithSel = faithSel.copy(customTraditionWriteIn = it); validationError = null },
                onBranchChange = { faithSel = faithSel.copy(branch = it); validationError = null },
                onCustomBranchWriteInChange = { faithSel = faithSel.copy(customBranchWriteIn = it); validationError = null },
                onSchoolChange = { faithSel = faithSel.copy(schoolOfThought = it); validationError = null },
                onCustomSchoolWriteInChange = { faithSel = faithSel.copy(customSchoolWriteIn = it); validationError = null }
            )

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
                    val resolvedLanguages = (listOf(nativeLanguage) + spokenLanguages).filter { it.isNotBlank() }.distinct()
                    val effectiveIntention = marriageIntention.ifBlank { faithSel.marriageIntention }
                    onSaveProfile(
                        profile.copy(
                            displayName = displayName.trim().ifBlank { profile.displayName },
                            gender = gender,
                            interestedIn = defaultInterestedInForGender(gender),
                            hijabStatus = if (gender.equals("Woman", ignoreCase = true)) hijabStatus else "",
                            maritalStatus = maritalStatus,
                            hasChildren = hasChildren,
                            childrenCount = if (hasChildren) childrenCount.coerceAtLeast(1) else 0,
                            childrenStatus = if (hasChildren) "Yes" else "No",
                            willingToMarryWithChildren = willingToMarryWithChildren,
                            nativeLanguage = nativeLanguage,
                            spokenLanguages = spokenLanguages,
                            languagePreferences = resolvedLanguages.ifEmpty { profile.languagePreferences },
                            nationalities = nationalities,
                            primaryNationality = nationalities.firstOrNull() ?: profile.primaryNationality,
                            dualNationality = nationalities.getOrNull(1).orEmpty(),
                            originGeo = originGeo,
                            residenceGeo = residenceGeo,
                            cityName = residenceGeo.city.ifBlank { profile.cityName },
                            neighborhoodName = residenceGeo.district.ifBlank { profile.neighborhoodName },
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
                            marriageIntention = effectiveIntention,
                            datingIntentions = effectiveIntention,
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
