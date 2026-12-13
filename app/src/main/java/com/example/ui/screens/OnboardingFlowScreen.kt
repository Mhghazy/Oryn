package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PhoneNumberFormatter
import com.example.data.findActivity
import com.example.domain.catalog.FaithTierSelection
import com.example.domain.catalog.GeoAddressTier
import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.model.DatingPreferences
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.PhotoStorySlot
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender
import com.example.ui.components.OrynPrimaryButton
import com.example.ui.components.OrynRibbonEmblem
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynCrimson
import com.example.ui.theme.OrynCrimsonSoft
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.OrynViewModel
import kotlin.math.roundToLong

@Composable
fun OnboardingFlowScreen(
    viewModel: OrynViewModel,
    existingAccount: UserAccount,
    existingProfile: DiscoveryProfile
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val otpState by viewModel.phoneOtpState.collectAsStateWithLifecycle()
    val idTelemetry by viewModel.idTelemetry.collectAsStateWithLifecycle()
    val mapboxResults by viewModel.mapboxResults.collectAsStateWithLifecycle()
    val isSearchingPlaces by viewModel.isSearchingPlaces.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    // Steps 1-3 align with PDFs 4, 5, 6 (Phone Verification, Identity Verification, Set Profile Picture),
    // followed by Steps 4-8 (Community Covenant, Faith, About You, Location, Partner Prefs).
    var currentStep by remember { mutableIntStateOf(1) }
    var stepValidationError by remember { mutableStateOf<String?>(null) }

    val hydrationKey = "${existingAccount.userId}_${existingProfile.userId}"

    // Step 3: Visual Story Photos (cover + 6 slots)
    var photoSlots by remember(hydrationKey) {
        val initial = existingProfile.galleryPhotos
        val merged = (0..5).map { idx ->
            initial.getOrNull(idx) ?: if (idx == 0 && existingProfile.photoUrl.isNotBlank()) {
                PhotoStorySlot(0, existingProfile.photoUrl, "Primary portrait")
            } else {
                PhotoStorySlot(idx)
            }
        }
        mutableStateOf(merged)
    }
    var pendingPhotoSlotIndex by remember { mutableIntStateOf(0) }

    // Step 4: Community Covenant
    var covenantAccepted by remember(hydrationKey) { mutableStateOf(existingAccount.covenantAccepted) }

    // Step 5: 3-Tier Faith & Worldview
    var faithSelection by remember(hydrationKey) {
        val initialTradition = when {
            existingProfile.faith.equals("Muslim", ignoreCase = true) -> "Islam"
            existingProfile.faith.equals("Christian", ignoreCase = true) -> "Christianity"
            existingProfile.faith.isBlank() -> "Islam"
            else -> existingProfile.faith
        }
        mutableStateOf(
            FaithTierSelection(
                tradition = initialTradition,
                branch = existingProfile.faithBranch.ifBlank { OrynFaithCatalog.branchesFor(initialTradition).firstOrNull().orEmpty() },
                schoolOfThought = existingProfile.schoolOfThought.ifBlank { "Hanafi" },
                practiceCadence = existingProfile.practiceLevel.ifBlank { "Practicing Regularly" },
                dietaryLiving = existingProfile.dietaryLiving.ifBlank { "Halal / Conscious Dining" },
                reflectionHabit = existingProfile.reflectionHabit.ifBlank { "Daily prayers & quiet stillness" },
                customTraditionWriteIn = existingProfile.customFaithWriteIn,
                beliefs = existingProfile.beliefs,
                religiousPractices = existingProfile.religiousPractices,
                marriageIntention = existingProfile.marriageIntention.ifBlank { OrynFaithCatalog.marriageIntentionOptions.first() },
                familyExpectations = existingProfile.familyExpectations
            )
        )
    }

    // Step 6: About You
    var displayName by remember(hydrationKey) {
        mutableStateOf(
            existingProfile.displayName.ifBlank {
                if (existingProfile.gender.equals("Man", ignoreCase = true) || existingProfile.gender.equals("Male", ignoreCase = true)) "Omar" else "Maya"
            }
        )
    }
    var ageText by remember(hydrationKey) { mutableStateOf(existingProfile.age.toString()) }
    var gender by remember(hydrationKey) {
        val raw = existingProfile.gender.trim()
        mutableStateOf(
            when {
                raw.equals("Man", ignoreCase = true) || raw.equals("Male", ignoreCase = true) -> "Man"
                else -> "Woman"
            }
        )
    }
    var hijabStatus by remember(hydrationKey) {
        val initialHijab = when {
            existingProfile.hijabStatus.equals(OrynFaithCatalog.HIJAB_STATUS_HIJAB, ignoreCase = true) -> OrynFaithCatalog.HIJAB_STATUS_HIJAB
            existingProfile.hijabStatus.equals(OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB, ignoreCase = true) -> OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB
            else -> OrynFaithCatalog.HIJAB_STATUS_UNDISCLOSED
        }
        mutableStateOf(initialHijab)
    }
    var lifeChapter by remember(hydrationKey) {
        val normalized = when {
            existingProfile.maritalStatus.equals("Divorced", ignoreCase = true) ||
                existingProfile.maritalStatus.contains("Previously", ignoreCase = true) -> "Divorced"
            existingProfile.maritalStatus.equals("Widowed", ignoreCase = true) -> "Widowed"
            else -> "Single"
        }
        mutableStateOf(normalized)
    }
    var marriageIntention by remember(hydrationKey) {
        mutableStateOf(
            existingProfile.marriageIntention.ifBlank {
                existingProfile.datingIntentions.ifBlank { OrynFaithCatalog.marriageIntentionOptions.first() }
            }
        )
    }
    var nativeLanguage by remember(hydrationKey) {
        mutableStateOf(existingProfile.nativeLanguage.ifBlank { existingProfile.languagePreferences.firstOrNull() ?: "English" })
    }
    var spokenLanguages by remember(hydrationKey) {
        mutableStateOf(existingProfile.spokenLanguages.ifEmpty { existingProfile.languagePreferences })
    }
    var hasChildren by remember(hydrationKey) {
        mutableStateOf(existingProfile.hasChildren == true || existingProfile.childrenCount > 0)
    }
    var childrenCount by remember(hydrationKey) {
        mutableIntStateOf(existingProfile.childrenCount.coerceIn(0, 15))
    }
    var willingToMarryWithChildren by remember(hydrationKey) {
        mutableStateOf(existingProfile.willingToMarryWithChildren.ifBlank { "Open" })
    }
    var heightCm by remember(hydrationKey) { mutableIntStateOf(existingProfile.heightCm.coerceIn(140, 215)) }
    var fitnessRhythm by remember(hydrationKey) { mutableStateOf(existingProfile.fitnessRhythm.ifBlank { "Active & Grounded" }) }
    var primaryNationalityIso by remember(hydrationKey) { mutableStateOf(existingProfile.primaryNationality.ifBlank { "GBR" }) }
    var nationalities by remember(hydrationKey) {
        mutableStateOf(
            existingProfile.resolvedNationalities().ifEmpty {
                listOf(existingProfile.primaryNationality.ifBlank { "GBR" })
            }
        )
    }
    var originGeo by remember(hydrationKey) {
        mutableStateOf(
            existingProfile.resolvedOriginGeo().let { orig ->
                if (orig.countryIso3.isNotBlank() && orig.region.isBlank()) {
                    val country = OrynCountriesCatalog.findByIsoOrName(orig.countryIso3)
                    orig.copy(region = country?.region.orEmpty(), countryName = country?.name.orEmpty())
                } else orig
            }
        )
    }
    var residenceGeo by remember(hydrationKey) {
        mutableStateOf(
            existingProfile.resolvedResidenceGeo().let { res ->
                if (res.countryIso3.isBlank()) {
                    val country = OrynCountriesCatalog.findByIsoOrName(existingAccount.countryIso3)
                    res.copy(
                        region = country?.region.orEmpty(),
                        countryIso3 = existingAccount.countryIso3,
                        countryName = country?.name ?: existingAccount.countryName,
                        city = res.city.ifBlank { existingAccount.cityName }
                    )
                } else res
            }
        )
    }
    var heritage by remember(hydrationKey) { mutableStateOf(existingProfile.heritage.ifBlank { "British South Asian" }) }
    var hometown by remember(hydrationKey) { mutableStateOf(existingProfile.hometown.ifBlank { "London, United Kingdom" }) }
    var occupation by remember(hydrationKey) { mutableStateOf(existingProfile.occupation.ifBlank { "Architectural Designer" }) }
    var companyOrStudio by remember(hydrationKey) { mutableStateOf(existingProfile.companyOrStudio.ifBlank { "Studio Foster" }) }
    var education by remember(hydrationKey) { mutableStateOf(existingProfile.education.ifBlank { "Master's Degree" }) }
    var almaMater by remember(hydrationKey) { mutableStateOf(existingProfile.almaMater.ifBlank { "UCL" }) }
    var bio by remember(hydrationKey) {
        mutableStateOf(existingProfile.bio.ifBlank { "Seeking a warm, faith-centered marriage built on mutual respect, kindness, and shared family values." })
    }
    var promptQuestion by remember(hydrationKey) {
        mutableStateOf(existingProfile.promptQuestion.ifBlank { "My non-negotiable on values and intentional life..." })
    }
    var promptAnswer by remember(hydrationKey) {
        mutableStateOf(existingProfile.promptAnswer.ifBlank { "Sincerity under pressure, shared faith, and unhurried presence." })
    }
    var selectedTags by remember(hydrationKey) {
        mutableStateOf(existingProfile.lifestyleTags.ifEmpty { listOf("Quiet Mornings", "Architecture", "Tea Rituals") })
    }

    // Step 7: Where Are You Rooted
    var latitude by remember(hydrationKey) { mutableStateOf(existingAccount.latitude) }
    var longitude by remember(hydrationKey) { mutableStateOf(existingAccount.longitude) }
    var cityName by remember(hydrationKey) { mutableStateOf(existingAccount.cityName.ifBlank { "London" }) }
    var neighborhoodName by remember(hydrationKey) { mutableStateOf(existingAccount.neighborhoodName.ifBlank { "Marylebone" }) }
    var maxDistanceKm by remember(hydrationKey) { mutableLongStateOf(existingAccount.maxDistanceKm) }
    var locationPrecision by remember(hydrationKey) { mutableStateOf(existingAccount.locationPrecision) }
    var reachMode by remember(hydrationKey) { mutableStateOf(existingAccount.reachMode) }
    var priorityOrder by remember(hydrationKey) { mutableStateOf(existingAccount.priorityOrder) }
    var selectedCountries by remember(hydrationKey) { mutableStateOf(existingAccount.targetCountries) }
    var selectedSubregions by remember(hydrationKey) { mutableStateOf(existingAccount.targetSubregions) }

    // Step 8: Marriage Partner Preferences
    var minPrefAge by remember(hydrationKey) { mutableFloatStateOf(existingAccount.minAge.toFloat()) }
    var maxPrefAge by remember(hydrationKey) { mutableFloatStateOf(existingAccount.maxAge.toFloat()) }
    var openToAllTraditions by remember(hydrationKey) { mutableStateOf(existingAccount.openToAllTraditions) }
    var acceptedTraditions by remember(hydrationKey) { mutableStateOf(existingAccount.acceptedTraditions) }
    var requireSameReligion by remember(hydrationKey) { mutableStateOf(existingAccount.requireSameReligion) }
    var requireSameBranch by remember(hydrationKey) { mutableStateOf(existingAccount.requireSameBranch) }
    var requireSameSchool by remember(hydrationKey) { mutableStateOf(existingAccount.requireSameSchool) }
    var acceptUnknownReligiousDetails by remember(hydrationKey) { mutableStateOf(existingAccount.acceptUnknownReligiousDetails) }
    var allowPartialReligiousHierarchyMatch by remember(hydrationKey) { mutableStateOf(existingAccount.allowPartialReligiousHierarchyMatch) }
    var verifiedOnly by remember(hydrationKey) { mutableStateOf(existingAccount.verifiedMembersOnly) }
    var datingPreferences by remember(hydrationKey) { mutableStateOf(existingAccount.datingPreferences) }
    var preferredHijabStatus by remember(hydrationKey) { mutableStateOf(existingAccount.preferredHijabStatus) }
    var hijabMandatory by remember(hydrationKey) { mutableStateOf(existingAccount.hijabMandatory) }
    var preferredNationalities by remember(hydrationKey) { mutableStateOf(existingAccount.preferredNationalities) }
    var nationalityMandatory by remember(hydrationKey) { mutableStateOf(existingAccount.nationalityMandatory) }
    var preferredResidenceLocations by remember(hydrationKey) { mutableStateOf(existingAccount.preferredResidenceLocations) }
    var residenceLocationMandatory by remember(hydrationKey) { mutableStateOf(existingAccount.residenceLocationMandatory) }
    var preferredOriginLocations by remember(hydrationKey) { mutableStateOf(existingAccount.preferredOriginLocations) }
    var originLocationMandatory by remember(hydrationKey) { mutableStateOf(existingAccount.originLocationMandatory) }
    var preferredCompoundGeoQueries by remember(hydrationKey) { mutableStateOf(existingAccount.preferredCompoundGeoQueries) }
    var compoundGeoMandatory by remember(hydrationKey) { mutableStateOf(existingAccount.compoundGeoMandatory) }
    var preferredMaritalStatuses by remember(hydrationKey) { mutableStateOf(existingAccount.preferredMaritalStatuses) }
    var maritalStatusMandatory by remember(hydrationKey) { mutableStateOf(existingAccount.maritalStatusMandatory) }
    var acceptedLanguages by remember(hydrationKey) { mutableStateOf(existingAccount.acceptedLanguages) }
    var languageMandatory by remember(hydrationKey) { mutableStateOf(existingAccount.languageMandatory) }
    var marriageIntentionMandatory by remember(hydrationKey) { mutableStateOf(existingAccount.marriageIntentionMandatory) }
    var childrenMandatory by remember(hydrationKey) { mutableStateOf(existingAccount.childrenMandatory) }

    val defaultPortraitUrl = remember(gender) {
        if (gender.equals("Man", ignoreCase = true)) {
            "drawable://img_omar_portrait"
        } else {
            "drawable://img_maya_portrait"
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoSlots = photoSlots.map {
                if (it.slotIndex == pendingPhotoSlotIndex) it.copy(url = uri.toString()) else it
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.resolveDeviceGpsLocation(context) { place ->
                latitude = place.latitude
                longitude = place.longitude
                cityName = place.cityName
                neighborhoodName = place.neighborhoodName
            }
        }
    }

    fun finalizeOnboarding() {
        val parsedAge = ageText.toLongOrNull()?.coerceIn(18L, 99L) ?: 28L
        val normalizedDraftPhone = PhoneNumberFormatter.normalizeToE164(otpState.phoneNumber).orEmpty()
        val nonEmptyPhotos = photoSlots.filter { it.url.isNotBlank() }
        val heroPhoto = nonEmptyPhotos.firstOrNull()?.url ?: defaultPortraitUrl

        val resolvedTradition = faithSelection.resolvedTradition()
        val resolvedBranch = faithSelection.resolvedBranch()
        val resolvedSchool = faithSelection.resolvedSchool()
        val ontologyHierarchy = ReligiousOntologyRegistry.defaultRegistry.resolveWorldviewHierarchy(
            resolvedTradition,
            resolvedBranch,
            resolvedSchool
        )
        val resolvedNats = nationalities.ifEmpty { listOfNotNull(primaryNationalityIso.takeIf { it.isNotBlank() }) }
        val resolvedResidence = if (residenceGeo.city.isBlank()) residenceGeo.copy(city = cityName) else residenceGeo
        val resolvedAllLanguages = (listOf(nativeLanguage) + spokenLanguages).filter { it.isNotBlank() }.distinct()
        val effectiveMarriageIntention = marriageIntention.ifBlank { faithSelection.marriageIntention }

        val updatedAccount = existingAccount.copy(
            phoneNumber = normalizedDraftPhone.ifBlank { existingAccount.phoneNumber },
            phoneVerified = otpState.verified || existingAccount.phoneVerified,
            phoneChannel = otpState.channel,
            idVerified = idTelemetry.status == "verified" || idTelemetry.selfieCaptured || existingAccount.idVerified,
            verifiedDocType = idTelemetry.documentType.name.lowercase(),
            countryIso3 = resolvedResidence.countryIso3.ifBlank { existingAccount.countryIso3 },
            countryName = resolvedResidence.countryName.ifBlank { existingAccount.countryName },
            minAge = minPrefAge.roundToLong(),
            maxAge = maxPrefAge.roundToLong(),
            maxDistanceKm = maxDistanceKm,
            locationPrecision = locationPrecision,
            reachMode = reachMode,
            priorityOrder = priorityOrder,
            targetCountries = selectedCountries,
            targetSubregions = selectedSubregions,
            openToAllTraditions = openToAllTraditions,
            acceptedTraditions = acceptedTraditions,
            requireSameReligion = requireSameReligion,
            requireSameBranch = requireSameBranch,
            requireSameSchool = requireSameSchool,
            acceptUnknownReligiousDetails = acceptUnknownReligiousDetails,
            allowPartialReligiousHierarchyMatch = allowPartialReligiousHierarchyMatch,
            preferredHijabStatus = preferredHijabStatus,
            hijabMandatory = hijabMandatory,
            preferredNationalities = preferredNationalities,
            nationalityMandatory = nationalityMandatory,
            preferredResidenceLocations = preferredResidenceLocations.filter { it.hasAny() },
            residenceLocationMandatory = residenceLocationMandatory,
            preferredOriginLocations = preferredOriginLocations.filter { it.hasAny() },
            originLocationMandatory = originLocationMandatory,
            preferredCompoundGeoQueries = preferredCompoundGeoQueries,
            compoundGeoMandatory = compoundGeoMandatory,
            preferredMaritalStatuses = preferredMaritalStatuses,
            maritalStatusMandatory = maritalStatusMandatory,
            acceptedLanguages = acceptedLanguages,
            languageMandatory = languageMandatory,
            marriageIntentionMandatory = marriageIntentionMandatory,
            childrenMandatory = childrenMandatory,
            verifiedMembersOnly = verifiedOnly,
            latitude = latitude,
            longitude = longitude,
            cityName = cityName,
            neighborhoodName = neighborhoodName,
            datingPreferences = datingPreferences,
            covenantAccepted = covenantAccepted,
            onboardingComplete = true
        )
        val updatedProfile = existingProfile.copy(
            displayName = displayName.trim().ifBlank { "Oryn Member" },
            age = parsedAge,
            gender = gender,
            interestedIn = defaultInterestedInForGender(gender),
            maritalStatus = lifeChapter,
            hijabStatus = if (gender.equals("Woman", ignoreCase = true)) hijabStatus else "",
            bio = bio.trim(),
            faith = resolvedTradition,
            faithBranch = resolvedBranch,
            schoolOfThought = resolvedSchool,
            practiceLevel = faithSelection.practiceCadence,
            dietaryLiving = faithSelection.dietaryLiving,
            reflectionHabit = faithSelection.reflectionHabit,
            customFaithWriteIn = faithSelection.customTraditionWriteIn,
            religionId = ontologyHierarchy.first.resolvedConceptId.orEmpty(),
            branchId = ontologyHierarchy.second.resolvedConceptId.orEmpty(),
            schoolId = ontologyHierarchy.third.resolvedConceptId.orEmpty(),
            beliefs = faithSelection.beliefs,
            religiousPractices = faithSelection.religiousPractices,
            marriageIntention = effectiveMarriageIntention,
            datingIntentions = effectiveMarriageIntention,
            familyExpectations = faithSelection.familyExpectations,
            hasChildren = hasChildren,
            childrenCount = if (hasChildren) childrenCount.coerceAtLeast(1) else 0,
            childrenStatus = if (hasChildren) "Yes" else "No",
            willingToMarryWithChildren = willingToMarryWithChildren,
            nativeLanguage = nativeLanguage,
            spokenLanguages = spokenLanguages,
            languagePreferences = resolvedAllLanguages.ifEmpty { listOf("English") },
            heightCm = heightCm,
            fitnessRhythm = fitnessRhythm,
            heritage = heritage.trim(),
            primaryNationality = resolvedNats.firstOrNull() ?: primaryNationalityIso,
            dualNationality = resolvedNats.getOrNull(1).orEmpty(),
            nationalities = resolvedNats,
            originGeo = originGeo,
            residenceGeo = resolvedResidence,
            hometown = hometown.trim(),
            occupation = occupation.trim(),
            companyOrStudio = companyOrStudio.trim(),
            education = education.trim(),
            almaMater = almaMater.trim(),
            cityName = resolvedResidence.city.ifBlank { cityName },
            neighborhoodName = resolvedResidence.district.ifBlank { neighborhoodName },
            latitude = latitude,
            longitude = longitude,
            lifestyleTags = selectedTags,
            promptQuestion = promptQuestion,
            promptAnswer = promptAnswer.trim(),
            photoUrl = heroPhoto,
            galleryPhotos = nonEmptyPhotos,
            phoneVerified = otpState.verified || existingAccount.phoneVerified,
            photoVerified = nonEmptyPhotos.isNotEmpty(),
            idVerified = idTelemetry.status == "verified" || idTelemetry.selfieCaptured || existingProfile.idVerified,
            discoverable = !existingAccount.discreetMode,
            datingPreferences = datingPreferences
        )
        viewModel.completeOnboarding(updatedAccount, updatedProfile)
    }

    BackHandler(enabled = currentStep > 1) {
        stepValidationError = null
        currentStep -= 1
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OrynCream)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            // Top Bar: matches Profile Setup header on Steps 1-3 and STEP X OF 8 on Steps 4-8
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentStep > 1) {
                            IconButton(
                                onClick = {
                                    stepValidationError = null
                                    currentStep -= 1
                                },
                                modifier = Modifier.testTag("onboarding_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Previous step",
                                    tint = OrynInk
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        OrynRibbonEmblem(sizeDp = 28)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when (currentStep) {
                                1, 2 -> "Profile Setup"
                                3 -> "STEP 4 OF 4 • PHOTOS"
                                else -> "STEP $currentStep OF 8"
                            },
                            style = if (currentStep == 3 || currentStep >= 4) {
                                MaterialTheme.typography.labelSmall
                            } else {
                                MaterialTheme.typography.titleLarge
                            },
                            color = if (currentStep == 3 || currentStep >= 4) OrynTerracotta else OrynInk
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (currentStep == 3) {
                            IconButton(
                                onClick = {
                                    viewModel.showBanner("Choose a bright, natural solo portrait centered in the circle.")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                    contentDescription = "Framing tips",
                                    tint = OrynUmber,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        TextButton(
                            onClick = { finalizeOnboarding() },
                            modifier = Modifier.testTag("onboarding_skip_demo_button")
                        ) {
                            Text(
                                text = if (viewModel.isLocalSession) "Skip to Demo" else "Skip for Now",
                                style = MaterialTheme.typography.labelMedium,
                                color = OrynTerracotta
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = OrynEspresso,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { finalizeOnboarding() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = "Finish setup",
                                    tint = OrynCream,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (currentStep >= 4) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { currentStep / 8f },
                        color = OrynEspresso,
                        trackColor = OrynSand,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                when (currentStep) {
                    1 -> OnboardingPhoneStepView(
                        otpState = otpState,
                        phoneAlreadyVerified = existingAccount.phoneVerified,
                        activity = activity,
                        onChannelChange = viewModel::updatePhoneChannel,
                        onUpdatePhoneAndResend = viewModel::updatePhoneAndIssueSandboxOtp,
                        onSendOtp = { if (activity != null) viewModel.sendPhoneOtp(activity) },
                        onOtpChange = viewModel::updateOtpCode,
                        onVerifyAndAdvance = {
                            viewModel.verifyOtpCode(onVerified = {
                                stepValidationError = null
                                currentStep = 2
                            })
                        },
                        onUsePasskey = {
                            viewModel.showBanner("Passkey verification confirmed for this device")
                            currentStep = 2
                        },
                        onSkipLater = {
                            stepValidationError = null
                            currentStep = 2
                        }
                    )

                    2 -> OnboardingIdentityStepView(
                        telemetry = idTelemetry,
                        onSelectDocumentType = viewModel::selectIdDocumentType,
                        onCaptureDocument = viewModel::captureIdScannerSide,
                        onCaptureSelfie = viewModel::markSelfieVerified,
                        onToggleLowLightIssue = viewModel::toggleLowLightSimulation,
                        onContinueToPhotos = {
                            stepValidationError = null
                            currentStep = 3
                        },
                        onSkipLater = {
                            stepValidationError = null
                            currentStep = 3
                        }
                    )

                    3 -> OnboardingVisualStoryStepView(
                        slots = photoSlots,
                        defaultPortraitUrl = defaultPortraitUrl,
                        onPickPhotoForSlot = { slotIdx ->
                            pendingPhotoSlotIndex = slotIdx
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onApplyPresetForSlot = { slotIdx, uri, cap ->
                            photoSlots = photoSlots.map {
                                if (it.slotIndex == slotIdx) it.copy(url = uri, caption = cap) else it
                            }
                        },
                        onCaptionChanged = { slotIdx, cap ->
                            photoSlots = photoSlots.map {
                                if (it.slotIndex == slotIdx) it.copy(caption = cap) else it
                            }
                        },
                        onSaveAndContinue = {
                            stepValidationError = null
                            currentStep = 4
                        }
                    )

                    4 -> OnboardingCovenantStepView(
                        covenantAccepted = covenantAccepted,
                        onToggleCovenant = {
                            covenantAccepted = it
                            stepValidationError = null
                        }
                    )

                    5 -> OnboardingFaithStepView(
                        selection = faithSelection,
                        onSelectionChange = {
                            faithSelection = it
                            stepValidationError = null
                        }
                    )

                    6 -> OnboardingAboutStepView(
                        displayName = displayName,
                        onDisplayNameChange = { displayName = it; stepValidationError = null },
                        ageText = ageText,
                        onAgeChange = { ageText = it },
                        gender = gender,
                        onGenderChange = { newGender -> gender = newGender },
                        hijabStatus = hijabStatus,
                        onHijabStatusChange = { hijabStatus = it },
                        lifeChapter = lifeChapter,
                        onLifeChapterChange = { lifeChapter = it },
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
                        onWillingToMarryWithChildrenChange = { willingToMarryWithChildren = it },
                        heightCm = heightCm,
                        onHeightChange = { heightCm = it },
                        fitnessRhythm = fitnessRhythm,
                        onFitnessChange = { fitnessRhythm = it },
                        nationalities = nationalities,
                        onNationalitiesChange = { nationalities = it },
                        originGeo = originGeo,
                        onOriginGeoChange = { originGeo = it },
                        residenceGeo = residenceGeo,
                        onResidenceGeoChange = {
                            residenceGeo = it
                            if (it.city.isNotBlank()) cityName = it.city
                            if (it.district.isNotBlank()) neighborhoodName = it.district
                        },
                        primaryNationalityIso = primaryNationalityIso,
                        onPrimaryNationalityChange = { primaryNationalityIso = it },
                        heritage = heritage,
                        onHeritageChange = { heritage = it },
                        hometown = hometown,
                        onHometownChange = { hometown = it },
                        occupation = occupation,
                        onOccupationChange = { occupation = it },
                        companyOrStudio = companyOrStudio,
                        onCompanyChange = { companyOrStudio = it },
                        education = education,
                        onEducationChange = { education = it },
                        almaMater = almaMater,
                        onAlmaMaterChange = { almaMater = it },
                        bio = bio,
                        onBioChange = { bio = it },
                        promptQuestion = promptQuestion,
                        onPromptQuestionChange = { promptQuestion = it },
                        promptAnswer = promptAnswer,
                        onPromptAnswerChange = { promptAnswer = it },
                        selectedTags = selectedTags,
                        onToggleTag = { tag ->
                            selectedTags = if (tag in selectedTags) {
                                selectedTags - tag
                            } else if (selectedTags.size < 5) {
                                selectedTags + tag
                            } else selectedTags
                        }
                    )

                    7 -> OnboardingLocationStepView(
                        latitude = latitude,
                        longitude = longitude,
                        cityName = cityName,
                        neighborhoodName = neighborhoodName,
                        maxDistanceKm = maxDistanceKm,
                        locationPrecision = locationPrecision,
                        reachMode = reachMode,
                        priorityOrder = priorityOrder,
                        selectedCountries = selectedCountries,
                        selectedSubregions = selectedSubregions,
                        hasLiveMapboxToken = viewModel.mapboxRepository.hasLiveToken(),
                        staticMapUrl = viewModel.mapboxRepository.buildStaticMapUrl(latitude, longitude, maxDistanceKm),
                        searchResults = mapboxResults,
                        isSearching = isSearchingPlaces,
                        onSearchQuery = viewModel::searchMapboxPlaces,
                        onSelectPlace = { place ->
                            latitude = place.latitude
                            longitude = place.longitude
                            cityName = place.cityName
                            neighborhoodName = place.neighborhoodName
                        },
                        onRequestGps = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onRadiusChanged = { maxDistanceKm = it },
                        onCoordinatesPan = { lat, lon -> latitude = lat; longitude = lon },
                        onPrecisionChanged = { locationPrecision = it },
                        onReachModeChanged = { reachMode = it },
                        onPriorityOrderChanged = { priorityOrder = it },
                        onToggleCountry = { iso ->
                            selectedCountries = if (iso in selectedCountries) selectedCountries - iso else selectedCountries + iso
                        },
                        onToggleSubregion = { sub ->
                            selectedSubregions = if (sub in selectedSubregions) selectedSubregions - sub else selectedSubregions + sub
                        }
                    )

                    8 -> OnboardingPartnerPrefsStepView(
                        minAge = minPrefAge,
                        maxAge = maxPrefAge,
                        onAgeRangeChange = { a, b -> minPrefAge = a; maxPrefAge = b },
                        openToAllTraditions = openToAllTraditions,
                        onOpenToAllChange = { openToAllTraditions = it },
                        acceptedTraditions = acceptedTraditions,
                        onToggleTradition = { t ->
                            acceptedTraditions = if (t in acceptedTraditions) acceptedTraditions - t else acceptedTraditions + t
                        },
                        verifiedOnly = verifiedOnly,
                        onVerifiedOnlyChange = { verifiedOnly = it },
                        datingPreferences = datingPreferences,
                        onDatingPreferencesChange = { datingPreferences = it },
                        requireSameReligion = requireSameReligion,
                        onRequireSameReligionChange = { requireSameReligion = it },
                        requireSameBranch = requireSameBranch,
                        onRequireSameBranchChange = { requireSameBranch = it },
                        requireSameSchool = requireSameSchool,
                        onRequireSameSchoolChange = { requireSameSchool = it },
                        acceptUnknownReligiousDetails = acceptUnknownReligiousDetails,
                        onAcceptUnknownReligiousDetailsChange = { acceptUnknownReligiousDetails = it },
                        allowPartialReligiousHierarchyMatch = allowPartialReligiousHierarchyMatch,
                        onAllowPartialReligiousHierarchyMatchChange = { allowPartialReligiousHierarchyMatch = it },
                        preferredHijabStatus = preferredHijabStatus,
                        hijabMandatory = hijabMandatory,
                        onPreferredHijabChange = { preferredHijabStatus = it },
                        onHijabMandatoryChange = { hijabMandatory = it },
                        preferredNationalities = preferredNationalities,
                        nationalityMandatory = nationalityMandatory,
                        onPreferredNationalitiesChange = { preferredNationalities = it },
                        onNationalityMandatoryChange = { nationalityMandatory = it },
                        preferredResidenceLocations = preferredResidenceLocations,
                        residenceLocationMandatory = residenceLocationMandatory,
                        onPreferredResidenceLocationsChange = { preferredResidenceLocations = it },
                        onResidenceLocationMandatoryChange = { residenceLocationMandatory = it },
                        preferredOriginLocations = preferredOriginLocations,
                        originLocationMandatory = originLocationMandatory,
                        onPreferredOriginLocationsChange = { preferredOriginLocations = it },
                        onOriginLocationMandatoryChange = { originLocationMandatory = it },
                        preferredCompoundGeoQueries = preferredCompoundGeoQueries,
                        compoundGeoMandatory = compoundGeoMandatory,
                        onPreferredCompoundGeoQueriesChange = { preferredCompoundGeoQueries = it },
                        onCompoundGeoMandatoryChange = { compoundGeoMandatory = it },
                        preferredMaritalStatuses = preferredMaritalStatuses,
                        maritalStatusMandatory = maritalStatusMandatory,
                        onPreferredMaritalStatusesChange = { preferredMaritalStatuses = it },
                        onMaritalStatusMandatoryChange = { maritalStatusMandatory = it },
                        acceptedLanguages = acceptedLanguages,
                        languageMandatory = languageMandatory,
                        onAcceptedLanguagesChange = { acceptedLanguages = it },
                        onLanguageMandatoryChange = { languageMandatory = it },
                        marriageIntentionMandatory = marriageIntentionMandatory,
                        onMarriageIntentionMandatoryChange = { marriageIntentionMandatory = it },
                        childrenMandatory = childrenMandatory,
                        onChildrenMandatoryChange = { childrenMandatory = it }
                    )
                }

                if (!stepValidationError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = OrynCrimsonSoft,
                        border = BorderStroke(1.dp, OrynCrimson.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stepValidationError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynCrimson,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Steps 1-3 have their own PDF-matched inline action buttons inside their scrollable view.
            // Steps 4-8 use the pinned Continue / Complete My Profile footer.
            if (currentStep >= 4) {
                Surface(
                    color = OrynCream,
                    border = BorderStroke(1.dp, OrynOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        if (currentStep < 8) {
                            OrynPrimaryButton(
                                text = "Continue",
                                onClick = {
                                    val error = when (currentStep) {
                                        4 -> if (!covenantAccepted) "Please affirm the Community Covenant to continue." else null
                                        5 -> faithSelection.validate()
                                        6 -> if (displayName.trim().isEmpty()) "Please enter your first name." else null
                                        else -> null
                                    }
                                    if (error != null) {
                                        stepValidationError = error
                                    } else {
                                        stepValidationError = null
                                        currentStep += 1
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_continue_button")
                            )
                        } else {
                            OrynPrimaryButton(
                                text = "Complete My Profile",
                                isLoading = isSaving,
                                onClick = { finalizeOnboarding() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("complete_profile_button")
                            )
                        }
                    }
                }
            }
        }
    }
}
