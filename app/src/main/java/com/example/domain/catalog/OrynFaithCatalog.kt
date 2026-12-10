package com.example.domain.catalog

data class FaithTierSelection(
    val tradition: String = "Muslim",
    val customTraditionWriteIn: String = "",
    val branch: String = "Sunni",
    val customBranchWriteIn: String = "",
    val schoolOfThought: String = "Hanafi",
    val customSchoolWriteIn: String = "",
    val practiceCadence: String = "Practicing Regularly",
    val dietaryLiving: String = "Mindful & Traditional",
    val reflectionHabit: String = "Morning reflection and gratitude",
    val beliefs: List<String> = emptyList(),
    val religiousPractices: List<String> = emptyList(),
    val marriageIntention: String = "",
    val familyExpectations: List<String> = emptyList()
) {
    fun validate(): String? {
        if (tradition.equals("Other", ignoreCase = true) && customTraditionWriteIn.trim().isEmpty()) {
            return "Please specify your faith or worldview tradition when 'Other' is selected."
        }
        if (branch.equals("Other", ignoreCase = true) && customBranchWriteIn.trim().isEmpty()) {
            return "Please describe your branch or tradition when 'Other' is selected."
        }
        if (schoolOfThought.equals("Other", ignoreCase = true) && customSchoolWriteIn.trim().isEmpty()) {
            return "Please write in your school of thought or practice rhythm when 'Other' is selected."
        }
        return null
    }

    fun resolvedTradition(): String =
        if (tradition == "Other") customTraditionWriteIn.trim().ifBlank { "Other" } else tradition

    fun resolvedBranch(): String =
        if (branch == "Other") customBranchWriteIn.trim().ifBlank { "Other" } else branch

    fun resolvedSchool(): String =
        if (schoolOfThought == "Other") customSchoolWriteIn.trim().ifBlank { "Other" } else schoolOfThought

    fun summaryBadge(): String =
        listOf(resolvedTradition(), resolvedBranch(), resolvedSchool())
            .filter { it.isNotBlank() && it != "Not applicable" }
            .distinct()
            .joinToString(" • ")
}

object OrynFaithCatalog {
    val tier1Traditions: List<String> = listOf(
        "Muslim",
        "Christian",
        "Hindu",
        "Jewish",
        "Buddhist",
        "Sikh",
        "Agnostic",
        "Atheist",
        "Spiritual",
        "Other"
    )

    private val branchesByTradition: Map<String, List<String>> = mapOf(
        "Muslim" to listOf("Sunni", "Shia", "Sufi / Contemplative", "Non-denominational Muslim", "Other"),
        "Christian" to listOf("Catholic", "Protestant", "Orthodox", "Anglican", "Non-denominational", "Other"),
        "Hindu" to listOf("Vaishnavism", "Shaivism", "Shaktism", "Advaita Vedanta", "Philosophical / Cultural", "Other"),
        "Jewish" to listOf("Conservative", "Reform", "Modern Orthodox", "Reconstructionist", "Cultural", "Other"),
        "Buddhist" to listOf("Theravada", "Mahayana", "Zen / Chan", "Vajrayana", "Secular Mindfulness", "Other"),
        "Sikh" to listOf("Khalsa / Amritdhari", "Sahajdhari", "Values & Seva-Focused", "Other"),
        "Agnostic" to listOf("Secular Humanism", "Existentialism", "Reflective Inquiry", "Other"),
        "Atheist" to listOf("Secular Humanism", "Scientific Naturalism", "Existentialism", "Other"),
        "Spiritual" to listOf("Contemplative Living", "Interfaith Roots", "Nature & Mindfulness", "Other"),
        "Other" to listOf("Other")
    )

    private val schoolsByBranch: Map<String, List<String>> = mapOf(
        "Sunni" to listOf("Hanafi", "Shafi'i", "Maliki", "Hanbali", "Balanced / Unaffiliated", "Other"),
        "Shia" to listOf("Ja'fari", "Ismaili", "Zaydi", "Contemplative", "Other"),
        "Sufi / Contemplative" to listOf("Naqshbandi", "Mevlevi", "Chishti", "Universal Reflection", "Other"),
        "Catholic" to listOf("Ignatian Contemplative", "Franciscan Service", "Parish Practicing", "Cultural", "Other"),
        "Protestant" to listOf("Reformed", "Methodist", "Baptist", "Quaker / Quiet Reflection", "Other"),
        "Orthodox" to listOf("Eastern Orthodox", "Oriental Orthodox", "Traditional Liturgical", "Other"),
        "Vaishnavism" to listOf("Contemplative Bhakti", "Vedanta Inquiry", "Daily Sadhana", "Other"),
        "Secular Humanism" to listOf("Stoic Ethics", "Scientific Rationalism", "Civic Compassion", "Other"),
        "Existentialism" to listOf("Creative Meaning", "Stoic Inquiry", "Mindful Presence", "Other")
    )

    private val defaultSchools = listOf(
        "No particular school",
        "Daily Contemplative",
        "Values & Service-Led",
        "Philosophical Inquiry",
        "Cultural & Family-Rooted",
        "Other"
    )

    val practiceCadences: List<String> = listOf(
        "Practicing Regularly",
        "Contemplative & Steady",
        "Moderate & Growing",
        "Philosophical & Values-Focused",
        "Quiet & Personal",
        "Prefer not to say"
    )

    val dietaryOptions: List<String> = listOf(
        "Halal / Conscious Dining",
        "Kosher / Mindful",
        "Vegetarian / Plant-Forward",
        "Balanced & Mindful",
        "No Specific Restriction"
    )

    val reflectionHabits: List<String> = listOf(
        "Daily prayers & quiet stillness",
        "Morning reflection & gratitude journal",
        "Weekly community gathering & reading",
        "Mindful walks & contemplative silence"
    )

    val coreBeliefOptions: List<String> = listOf(
        "Monotheistic Faith",
        "Scripture-Centered Guidance",
        "Marriage & Family Covenant",
        "Interfaith Mutual Respect",
        "Charity & Social Justice",
        "Ethical & Reason-Led Values"
    )

    val structuredPracticeOptions: List<String> = listOf(
        "Daily Prayer",
        "Halal / Zabiha Dining",
        "Kosher Dining",
        "Alcohol-Free Lifestyle",
        "Modesty & Mindful Conduct",
        "Seasonal Fasting",
        "Mindful Reflection & Gratitude"
    )

    val marriageIntentionOptions: List<String> = listOf(
        "Marriage within 1–2 years",
        "Intentional Courtship",
        "Family-Involved Introduction",
        "Long-Term Partnership",
        "Not specified"
    )

    val familyExpectationOptions: List<String> = listOf(
        "Want Children",
        "Co-Leading Family Faith",
        "Extended Family Harmony",
        "Support Dual Careers",
        "Hospitality & Community Home"
    )

    fun branchesFor(tradition: String): List<String> =
        branchesByTradition[tradition] ?: listOf("Values-Focused", "Contemplative", "Not specified", "Other")

    fun schoolsFor(branch: String): List<String> {
        val base = schoolsByBranch[branch] ?: defaultSchools
        return if ("No particular school" in base) base else listOf("No particular school") + base
    }
}
