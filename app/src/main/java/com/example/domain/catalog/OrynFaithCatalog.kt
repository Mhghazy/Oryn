package com.example.domain.catalog

data class FaithCatalogItem(
    val id: String,
    val labelEn: String,
    val labelAr: String = "",
    val descriptionEn: String = "",
    val descriptionAr: String = ""
) {
    fun bilingualLabel(): String =
        if (labelAr.isNotBlank()) "$labelEn • $labelAr" else labelEn
}

data class FaithTierSelection(
    val tradition: String = "Islam",
    val customTraditionWriteIn: String = "",
    val branch: String = "Sunni",
    val customBranchWriteIn: String = "",
    val schoolOfThought: String = "Hanafi",
    val customSchoolWriteIn: String = "",
    val practiceCadence: String = "Practicing Regularly",
    val dietaryLiving: String = "Halal / Conscious Dining",
    val reflectionHabit: String = "Daily prayers & quiet stillness",
    val beliefs: List<String> = emptyList(),
    val religiousPractices: List<String> = emptyList(),
    val marriageIntention: String = "Seeking marriage within 1–2 years",
    val familyExpectations: List<String> = emptyList()
) {
    fun validate(): String? {
        if (tradition.equals("Other", ignoreCase = true) && customTraditionWriteIn.trim().isEmpty()) {
            return "Please specify your faith or worldview tradition when 'Other' is selected."
        }
        if (branch.equals("Other", ignoreCase = true) && customBranchWriteIn.trim().isEmpty()) {
            return "Please describe your branch or denomination when 'Other' is selected."
        }
        if (schoolOfThought.equals("Other", ignoreCase = true) && customSchoolWriteIn.trim().isEmpty()) {
            return "Please write in your school of thought or tradition when 'Other' is selected."
        }
        return null
    }

    fun resolvedTradition(): String =
        if (tradition.equals("Other", ignoreCase = true)) {
            customTraditionWriteIn.trim().ifBlank { "Other" }
        } else {
            tradition
        }

    fun resolvedBranch(): String =
        if (branch.equals("Other", ignoreCase = true)) {
            customBranchWriteIn.trim().ifBlank { "Other" }
        } else {
            branch
        }

    fun resolvedSchool(): String =
        if (schoolOfThought.equals("Other", ignoreCase = true)) {
            customSchoolWriteIn.trim().ifBlank { "Other" }
        } else {
            schoolOfThought
        }

    fun summaryBadge(): String =
        listOf(resolvedTradition(), resolvedBranch(), resolvedSchool())
            .filter {
                it.isNotBlank() &&
                    !it.equals("Not applicable", ignoreCase = true) &&
                    !it.equals("No particular school", ignoreCase = true)
            }
            .distinct()
            .joinToString(" • ")
}

object OrynFaithCatalog {

    const val HIJAB_STATUS_HIJAB = "Hijab"
    const val HIJAB_STATUS_NO_HIJAB = "No Hijab"
    const val HIJAB_STATUS_UNDISCLOSED = "Undisclosed"

    val hijabStatuses: List<String> = listOf(
        HIJAB_STATUS_HIJAB,
        HIJAB_STATUS_NO_HIJAB,
        HIJAB_STATUS_UNDISCLOSED
    )

    const val PREFERRED_HIJAB_HIJAB = "Hijab"
    const val PREFERRED_HIJAB_NO_HIJAB = "No Hijab"
    const val PREFERRED_HIJAB_NO_PREFERENCE = "No Preference"

    val preferredHijabOptions: List<String> = listOf(
        PREFERRED_HIJAB_NO_PREFERENCE,
        PREFERRED_HIJAB_HIJAB,
        PREFERRED_HIJAB_NO_HIJAB
    )

    val maritalStatusOptions: List<String> = listOf(
        "Single",
        "Divorced",
        "Widowed"
    )

    val willingWithChildrenOptions: List<String> = listOf(
        "Yes",
        "No",
        "Open"
    )

    val supportedLanguages: List<String> = listOf(
        "Arabic",
        "English",
        "French",
        "Turkish",
        "Urdu",
        "Spanish",
        "German",
        "Indonesian",
        "Malay",
        "Persian",
        "Amharic",
        "Bengali",
        "Russian"
    )

    /**
     * Focused primary UI selector tailored for ORYN's core marriage communities
     * plus inclusive Other and explicit non-disclosure.
     */
    val primaryUiTraditions: List<String> = listOf(
        "Islam",
        "Christianity",
        "Other",
        "Prefer not to disclose"
    )

    val primaryUiTraditionItems: List<FaithCatalogItem> = listOf(
        FaithCatalogItem(
            id = "rel_islam",
            labelEn = "Islam",
            labelAr = "الإسلام",
            descriptionEn = "Sunni (Hanafi, Maliki, Shafi'i, Hanbali), Shia, and other Islamic traditions",
            descriptionAr = "أهل السنة (حنفي، مالكي، شافعي، حنبلي)، الشيعة، وتقاليد إسلامية أخرى"
        ),
        FaithCatalogItem(
            id = "rel_christianity",
            labelEn = "Christianity",
            labelAr = "المسيحية",
            descriptionEn = "Catholic, Eastern Orthodox, Oriental Orthodox, Protestant, and other denominations",
            descriptionAr = "كاثوليك، أرثوذكس شرقيون، أرثوذكس مشرقيون، بروتستانت، وطوائف أخرى"
        ),
        FaithCatalogItem(
            id = "rel_other",
            labelEn = "Other",
            labelAr = "أخرى",
            descriptionEn = "Specify your faith or spiritual tradition explicitly",
            descriptionAr = "تحديد الديانة أو التقليد الروحي بشكل مخصص"
        ),
        FaithCatalogItem(
            id = "meta_unknown",
            labelEn = "Prefer not to disclose",
            labelAr = "أفضل عدم الإفصاح",
            descriptionEn = "Private — excluded automatically if a member requires mandatory faith matching",
            descriptionAr = "خاص — يُستبعد تلقائياً عند تفعيل شرط تطابق الديانة الإلزامي"
        )
    )

    // Preserved legacy alias list so existing profile/ontology callers stay compatible
    val tier1Traditions: List<String> = primaryUiTraditions

    private val bilingualCatalogByLabel: Map<String, FaithCatalogItem> = mapOf(
        "Islam" to primaryUiTraditionItems[0],
        "Muslim" to primaryUiTraditionItems[0].copy(labelEn = "Islam"),
        "Christianity" to primaryUiTraditionItems[1],
        "Christian" to primaryUiTraditionItems[1].copy(labelEn = "Christianity"),
        "Other" to primaryUiTraditionItems[2],
        "Prefer not to disclose" to primaryUiTraditionItems[3],
        // Islam branches
        "Sunni" to FaithCatalogItem("branch_islam_sunni", "Sunni", "أهل السنة", "Mainstream Sunni tradition", "أهل السنة والجماعة"),
        "Shia" to FaithCatalogItem("branch_islam_shia", "Shia", "الشيعة", "Ja'fari, Ismaili, Zaydi traditions", "الجعفرية والإسماعيلية والزيدية"),
        "Other Islamic traditions" to FaithCatalogItem("branch_islam_other", "Other Islamic traditions", "تقاليد إسلامية أخرى", "Sufi contemplative or non-denominational Muslim", "تصوف أو مسلم غير مذهبي"),
        "Sufi / Contemplative" to FaithCatalogItem("branch_islam_sufi", "Sufi / Contemplative", "صوفي", "Contemplative tasawwuf path", "الطريق الصوفي"),
        "Non-denominational Muslim" to FaithCatalogItem("branch_islam_nondenom", "Non-denominational Muslim", "مسلم غير طائفي", "Quran & Sunnah without sectarian label", "مسلم بدون انتماء مذهبي"),
        // Islam schools
        "Hanafi" to FaithCatalogItem("school_islam_hanafi", "Hanafi", "حنفي", "Hanafi fiqh school", "المذهب الحنفي"),
        "Maliki" to FaithCatalogItem("school_islam_maliki", "Maliki", "مالكي", "Maliki fiqh school", "المذهب المالكي"),
        "Shafi'i" to FaithCatalogItem("school_islam_shafii", "Shafi'i", "شافعي", "Shafi'i fiqh school", "المذهب الشافعي"),
        "Hanbali" to FaithCatalogItem("school_islam_hanbali", "Hanbali", "حنبلي", "Hanbali fiqh school", "المذهب الحنبلي"),
        "Ja'fari" to FaithCatalogItem("school_islam_jafari", "Ja'fari", "جعفري", "Twelver Ja'fari school", "المذهب الجعفري"),
        "Ismaili" to FaithCatalogItem("school_islam_ismaili", "Ismaili", "إسماعيلي", "Ismaili tradition", "الإسماعيلية"),
        "Zaydi" to FaithCatalogItem("school_islam_zaydi", "Zaydi", "زيدي", "Zaydi tradition", "الزيدية"),
        // Christianity denominations
        "Catholic" to FaithCatalogItem("branch_christian_catholic", "Catholic", "كاثوليكي", "Roman & Eastern Catholic Churches", "الكنيسة الكاثوليكية"),
        "Eastern Orthodox" to FaithCatalogItem("branch_christian_eastern_orthodox", "Eastern Orthodox", "أرثوذكس شرقيون", "Greek, Antiochian, Eastern Orthodox Churches", "الكنيسة الأرثوذكسية الشرقية"),
        "Oriental Orthodox" to FaithCatalogItem("branch_christian_oriental_orthodox", "Oriental Orthodox", "أرثوذكس مشرقيون", "Coptic, Syriac, Armenian, Ethiopian Orthodox", "الكنيسة الأرثوذكسية المشرقية"),
        "Protestant" to FaithCatalogItem("branch_christian_protestant", "Protestant", "بروتستانتي", "Reformed, Evangelical, Baptist, Methodist, Anglican", "الكنائس البروتستانتية والإنجيلية"),
        "Other Christian denominations" to FaithCatalogItem("branch_christian_other", "Other Christian denominations", "طوائف مسيحية أخرى", "Non-denominational or independent Christian", "طوائف مسيحية مستقلة أو عامة")
    )

    private val branchesByTradition: Map<String, List<String>> = mapOf(
        "Islam" to listOf("Sunni", "Shia", "Other Islamic traditions"),
        "Muslim" to listOf("Sunni", "Shia", "Other Islamic traditions"),
        "Christianity" to listOf(
            "Catholic",
            "Eastern Orthodox",
            "Oriental Orthodox",
            "Protestant",
            "Other Christian denominations"
        ),
        "Christian" to listOf(
            "Catholic",
            "Eastern Orthodox",
            "Oriental Orthodox",
            "Protestant",
            "Other Christian denominations"
        ),
        "Prefer not to disclose" to listOf("Prefer not to disclose"),
        "Other" to listOf("Other")
    )

    private val schoolsByBranch: Map<String, List<String>> = mapOf(
        "Sunni" to listOf("Hanafi", "Maliki", "Shafi'i", "Hanbali", "No particular school", "Other"),
        "Shia" to listOf("Ja'fari", "Ismaili", "Zaydi", "No particular school", "Other"),
        "Other Islamic traditions" to listOf("Sufi / Contemplative", "Non-denominational Muslim", "No particular school", "Other"),
        "Sufi / Contemplative" to listOf("Naqshbandi", "Mevlevi", "Chishti", "Universal Reflection", "Other"),
        "Catholic" to listOf("Roman Catholic", "Maronite / Eastern Catholic", "Ignatian Contemplative", "No particular school", "Other"),
        "Eastern Orthodox" to listOf("Greek Orthodox", "Antiochian Orthodox", "Traditional Liturgical", "No particular school", "Other"),
        "Oriental Orthodox" to listOf("Coptic Orthodox", "Syriac Orthodox", "Armenian Apostolic", "No particular school", "Other"),
        "Protestant" to listOf("Reformed", "Evangelical", "Baptist", "Methodist", "Anglican / Episcopal", "No particular school", "Other"),
        "Other Christian denominations" to listOf("Non-denominational", "No particular school", "Other"),
        "Orthodox" to listOf("Eastern Orthodox", "Oriental Orthodox", "No particular school", "Other")
    )

    private val defaultSchools = listOf(
        "No particular school",
        "Traditional Practice",
        "Values & Service-Led",
        "Other"
    )

    val practiceCadences: List<String> = listOf(
        "Practicing Regularly",
        "Contemplative & Steady",
        "Moderate & Growing",
        "Quiet & Personal",
        "Prefer not to disclose"
    )

    val dietaryOptions: List<String> = listOf(
        "Halal / Zabiha Strict",
        "Halal / Conscious Dining",
        "Balanced & Mindful",
        "Vegetarian / Plant-Forward",
        "No Specific Restriction"
    )

    val reflectionHabits: List<String> = listOf(
        "Daily prayers & quiet stillness",
        "Morning reflection & gratitude journal",
        "Weekly church / mosque community gathering",
        "Scripture reading & contemplation"
    )

    val coreBeliefOptions: List<String> = listOf(
        "Monotheistic Faith",
        "Scripture-Centered Guidance",
        "Marriage & Family Covenant",
        "Charity & Social Justice",
        "Modesty & Integrity",
        "Interfaith Mutual Respect"
    )

    val structuredPracticeOptions: List<String> = listOf(
        "Daily Prayer",
        "Halal / Zabiha Dining",
        "Alcohol-Free Lifestyle",
        "Modesty & Mindful Conduct",
        "Seasonal Fasting",
        "Weekly Worship / Service"
    )

    /**
     * Strictly marriage-only intentions (no casual dating, hookups, or short-term options).
     */
    val marriageIntentionOptions: List<String> = listOf(
        "Seeking marriage within 1 year",
        "Seeking marriage within 1–2 years",
        "Family-involved marriage introduction",
        "Serious marriage intention"
    )

    val familyExpectationOptions: List<String> = listOf(
        "Want Children",
        "Co-Leading Family Faith",
        "Extended Family Harmony",
        "Support Dual Careers",
        "Hospitality & Faith-Centered Home"
    )

    fun bilingualLabelFor(label: String): String {
        val item = bilingualCatalogByLabel[label] ?: return label
        return item.bilingualLabel()
    }

    fun itemFor(label: String): FaithCatalogItem? = bilingualCatalogByLabel[label]

    fun branchesFor(tradition: String): List<String> =
        branchesByTradition[tradition]
            ?: branchesByTradition.entries.firstOrNull { it.key.equals(tradition.trim(), ignoreCase = true) }?.value
            ?: if (tradition.equals("Prefer not to disclose", ignoreCase = true)) {
                listOf("Prefer not to disclose")
            } else {
                listOf("Traditional", "Non-denominational", "Other")
            }

    fun schoolsFor(branch: String): List<String> {
        if (branch.equals("Prefer not to disclose", ignoreCase = true)) {
            return listOf("Prefer not to disclose")
        }
        val base = schoolsByBranch[branch]
            ?: schoolsByBranch.entries.firstOrNull { it.key.equals(branch.trim(), ignoreCase = true) }?.value
            ?: defaultSchools
        return if ("No particular school" in base) base else listOf("No particular school") + base
    }
}
