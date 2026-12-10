package com.example.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.catalog.FaithTierSelection
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.matching.ontology.CanonicalResolutionResult
import com.example.domain.matching.ontology.ConceptCategory
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.matching.ontology.ResolutionMatchType
import com.example.ui.theme.OrynAmber
import com.example.ui.theme.OrynAmberSoft
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynUmber

/**
 * Applies a uniquely resolved or user-disambiguated canonical ontology concept onto
 * [FaithTierSelection], preserving parent Religion -> Branch -> School chain.
 */
fun applyConceptToFaithSelection(
    conceptId: String,
    current: FaithTierSelection,
    registry: ReligiousOntologyRegistry = ReligiousOntologyRegistry.defaultRegistry
): FaithTierSelection {
    val concept = registry.getConcept(conceptId) ?: return current
    if (concept.isUnknownOrUnspecified) {
        return when (concept.id) {
            ReligiousOntologyRegistry.META_NO_PARTICULAR_SCHOOL ->
                current.copy(schoolOfThought = "No particular school")
            ReligiousOntologyRegistry.META_NOT_SPECIFIED,
            ReligiousOntologyRegistry.META_UNKNOWN ->
                current.copy(schoolOfThought = "No particular school")
            else -> current
        }
    }
    return when (concept.category) {
        ConceptCategory.RELIGION -> {
            val t = concept.canonicalLabel.takeIf { it in OrynFaithCatalog.tier1Traditions } ?: "Other"
            val b = OrynFaithCatalog.branchesFor(t).firstOrNull() ?: "Other"
            val s = OrynFaithCatalog.schoolsFor(b).firstOrNull() ?: "No particular school"
            current.copy(
                tradition = t,
                branch = b,
                schoolOfThought = s,
                customTraditionWriteIn = if (t == "Other") concept.canonicalLabel else ""
            )
        }
        ConceptCategory.BRANCH -> {
            val parentRel = concept.parentId?.let { registry.getConcept(it)?.canonicalLabel }
                ?.takeIf { it in OrynFaithCatalog.tier1Traditions }
                ?: current.tradition
            val branchOptions = OrynFaithCatalog.branchesFor(parentRel)
            val matchedBranch = branchOptions.firstOrNull { it.equals(concept.canonicalLabel, ignoreCase = true) }
            val finalBranch = matchedBranch ?: "Other"
            val finalSchool = OrynFaithCatalog.schoolsFor(finalBranch).firstOrNull() ?: "No particular school"
            current.copy(
                tradition = parentRel,
                branch = finalBranch,
                customBranchWriteIn = if (matchedBranch == null) concept.canonicalLabel else "",
                schoolOfThought = finalSchool
            )
        }
        ConceptCategory.SCHOOL -> {
            val parentBranchConcept = concept.parentId?.let { registry.getConcept(it) }
            val parentRelConcept = parentBranchConcept?.parentId?.let { registry.getConcept(it) }
                ?: concept.parentId?.let { registry.getConcept(it) }?.takeIf { it.category == ConceptCategory.RELIGION }

            val resolvedTradition = parentRelConcept?.canonicalLabel
                ?.takeIf { it in OrynFaithCatalog.tier1Traditions }
                ?: current.tradition
            val branchOptions = OrynFaithCatalog.branchesFor(resolvedTradition)
            val matchedBranch = parentBranchConcept?.canonicalLabel?.let { label ->
                branchOptions.firstOrNull { it.equals(label, ignoreCase = true) }
            }
            val finalBranch = matchedBranch ?: if (parentBranchConcept != null) "Other" else current.branch
            val schoolOptions = OrynFaithCatalog.schoolsFor(finalBranch)
            val matchedSchool = schoolOptions.firstOrNull { it.equals(concept.canonicalLabel, ignoreCase = true) }
            current.copy(
                tradition = resolvedTradition,
                branch = finalBranch,
                customBranchWriteIn = if (matchedBranch == null && parentBranchConcept != null) {
                    parentBranchConcept.canonicalLabel
                } else current.customBranchWriteIn,
                schoolOfThought = matchedSchool ?: "Other",
                customSchoolWriteIn = if (matchedSchool == null) concept.canonicalLabel else ""
            )
        }
        ConceptCategory.BELIEF -> {
            val next = (current.beliefs + concept.canonicalLabel).distinct().take(6)
            current.copy(beliefs = next)
        }
        ConceptCategory.PRACTICE -> {
            val next = (current.religiousPractices + concept.canonicalLabel).distinct().take(7)
            current.copy(religiousPractices = next)
        }
        else -> current
    }
}

/**
 * Multilingual Worldview Quick-Resolver bar accepting Arabic, English, transliteration,
 * and Arabizi (e.g. حنفي, 7anafi, Shāfiʿī, Orthodox). Preserves ambiguity and shows
 * structured clarification chips rather than guessing when multiple traditions match.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultilingualWorldviewResolverCard(
    selection: FaithTierSelection,
    onSelectionChange: (FaithTierSelection) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var lastResolution by remember { mutableStateOf<CanonicalResolutionResult?>(null) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = OrynLinen,
        border = BorderStroke(1.dp, OrynOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Translate,
                    contentDescription = null,
                    tint = OrynTerracotta,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "MULTILINGUAL IDENTITY RESOLVER",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynTerracotta
                )
            }
            OrynInputField(
                label = "Quick Search (Arabic, English, or Arabizi)",
                value = query,
                onValueChange = { next ->
                    query = next.take(64)
                    if (next.trim().length >= 2) {
                        val res = OrynCompatibilityEngine.resolveWorldviewConcept(next)
                        lastResolution = res
                        if (!res.isAmbiguous && !res.resolvedConceptId.isNullOrBlank()) {
                            onSelectionChange(applyConceptToFaithSelection(res.resolvedConceptId, selection))
                        }
                    } else {
                        lastResolution = null
                    }
                },
                placeholder = "e.g. حنفي, 7anafi, Shafi'i, Orthodox, Reformed",
                testTag = "worldview_multilingual_search_input"
            )

            val res = lastResolution
            if (res != null && query.trim().length >= 2) {
                when {
                    res.requiresClarification -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = OrynAmberSoft,
                            border = BorderStroke(1.dp, OrynAmber.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().testTag("worldview_clarification_card")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                        contentDescription = null,
                                        tint = OrynAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = res.clarificationPrompt ?: "Multiple traditions match this term. Select yours:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OrynInk,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    res.candidateInterpretations.forEach { cand ->
                                        val chipLabel = if (!cand.parentLabel.isNullOrBlank()) {
                                            "${cand.canonicalLabel} (${cand.parentLabel})"
                                        } else {
                                            cand.canonicalLabel
                                        }
                                        OrynSelectableChip(
                                            label = chipLabel,
                                            selected = false,
                                            onClick = {
                                                onSelectionChange(applyConceptToFaithSelection(cand.conceptId, selection))
                                                query = cand.canonicalLabel
                                                lastResolution = OrynCompatibilityEngine.resolveWorldviewConcept(cand.conceptId)
                                            },
                                            modifier = Modifier.testTag("clarify_${cand.conceptId}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                    !res.resolvedConceptId.isNullOrBlank() -> {
                        val concept = ReligiousOntologyRegistry.defaultRegistry.getConcept(res.resolvedConceptId)
                        val matchBadge = when (res.matchType) {
                            ResolutionMatchType.TRANSLITERATED_OR_ARABIZI -> "Arabizi / Transliteration"
                            ResolutionMatchType.FUZZY_MATCH -> "Fuzzy Match"
                            ResolutionMatchType.UNSPECIFIED_META -> "Open / Unspecified"
                            else -> "Canonical Concept"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OrynSageSoft,
                            modifier = Modifier.fillMaxWidth().testTag("worldview_resolved_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = OrynSage, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${res.canonicalLabel ?: ""}${concept?.arabicLabel?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OrynSage,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = matchBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrynUmber
                                )
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = "No canonical match found — select 'Other' below to enter your tradition.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OrynUmber
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared structured selectors for core beliefs, daily practices, marriage intention,
 * and family expectations used in both onboarding and profile editing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StructuredBeliefsAndIntentionsSection(
    selection: FaithTierSelection,
    onSelectionChange: (FaithTierSelection) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Core Beliefs & Values", style = MaterialTheme.typography.titleSmall, color = OrynInk)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OrynFaithCatalog.coreBeliefOptions.forEach { belief ->
                val selected = belief in selection.beliefs
                OrynSelectableChip(
                    label = belief,
                    selected = selected,
                    onClick = {
                        val next = if (selected) selection.beliefs - belief else (selection.beliefs + belief).take(6)
                        onSelectionChange(selection.copy(beliefs = next))
                    }
                )
            }
        }

        Text("Religious Practices", style = MaterialTheme.typography.titleSmall, color = OrynInk)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OrynFaithCatalog.structuredPracticeOptions.forEach { practice ->
                val selected = practice in selection.religiousPractices
                OrynSelectableChip(
                    label = practice,
                    selected = selected,
                    onClick = {
                        val next = if (selected) {
                            selection.religiousPractices - practice
                        } else {
                            (selection.religiousPractices + practice).take(7)
                        }
                        onSelectionChange(selection.copy(religiousPractices = next))
                    }
                )
            }
        }

        Text("Marriage & Partnership Intention", style = MaterialTheme.typography.titleSmall, color = OrynInk)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OrynFaithCatalog.marriageIntentionOptions.forEach { intention ->
                OrynSelectableChip(
                    label = intention,
                    selected = selection.marriageIntention == intention,
                    onClick = {
                        val next = if (selection.marriageIntention == intention) "" else intention
                        onSelectionChange(selection.copy(marriageIntention = next))
                    }
                )
            }
        }

        Text("Family Expectations", style = MaterialTheme.typography.titleSmall, color = OrynInk)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OrynFaithCatalog.familyExpectationOptions.forEach { fam ->
                val selected = fam in selection.familyExpectations
                OrynSelectableChip(
                    label = fam,
                    selected = selected,
                    onClick = {
                        val next = if (selected) {
                            selection.familyExpectations - fam
                        } else {
                            (selection.familyExpectations + fam).take(5)
                        }
                        onSelectionChange(selection.copy(familyExpectations = next))
                    }
                )
            }
        }
    }
}
