package com.example.data

import com.example.domain.catalog.GeoAddressTier
import com.example.domain.catalog.OrynFaithCatalog
import com.example.domain.model.ChatMessage
import com.example.domain.model.ConnectionLike
import com.example.domain.model.DatingPreferences
import com.example.domain.model.DemoPersona
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.MatchThread
import com.example.domain.model.PhotoStorySlot
import com.example.domain.model.PreferenceCategoryFilter
import com.example.domain.model.UserAccount
import com.google.firebase.Timestamp
import java.util.Date

/**
 * Local interactive demo personas and conversations.
 * Used exclusively when `isLocalSession == true`; strictly excluded from live production discovery.
 */
object OrynDemoSeedData {

    fun mayaProfile(uid: String = DemoPersona.MAYA.userId): DiscoveryProfile = DiscoveryProfile(
        userId = uid,
        displayName = "Maya",
        age = 28L,
        dateOfBirthIso = "1998-03-28",
        gender = "Woman",
        interestedIn = listOf("Man"),
        maritalStatus = "Single",
        bio = "Architectural designer shaping quiet urban spaces, Sunday espresso rituals, and a sincere faith-grounded home.",
        faith = "Christianity",
        faithBranch = "Eastern Orthodox",
        schoolOfThought = "Greek Orthodox",
        practiceLevel = "Contemplative & Steady",
        dietaryLiving = "Balanced & Mindful",
        reflectionHabit = "Morning reflection and gratitude journal",
        hijabStatus = OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB,
        hasChildren = false,
        childrenCount = 0,
        willingToMarryWithChildren = "Open",
        heightCm = 170,
        fitnessRhythm = "Pilates & long Thames walks",
        heritage = "British & Mediterranean",
        primaryNationality = "GBR",
        dualNationality = "CAN",
        nationalities = listOf("GBR", "CAN"),
        originGeo = GeoAddressTier(
            region = "Europe",
            countryIso3 = "GBR",
            countryName = "United Kingdom",
            adminDivision = "London & South East",
            city = "Oxford",
            district = "Jericho"
        ),
        residenceGeo = GeoAddressTier(
            region = "Europe",
            countryIso3 = "GBR",
            countryName = "United Kingdom",
            adminDivision = "London & South East",
            city = "London",
            district = "Marylebone"
        ),
        nativeLanguage = "English",
        spokenLanguages = listOf("English", "Arabic", "French"),
        languagePreferences = listOf("English", "Arabic", "French"),
        hometown = "Oxford, United Kingdom",
        occupation = "Architectural Designer",
        companyOrStudio = "Studio Foster",
        education = "Master's Degree",
        almaMater = "The Bartlett, UCL",
        cityName = "London",
        neighborhoodName = "Marylebone",
        latitude = 51.5203,
        longitude = -0.1554,
        lifestyleTags = listOf("Architecture", "Quiet Mornings", "Ceramics", "Tea Rituals", "Bookshops"),
        promptQuestion = "My non-negotiable on values and intentional life...",
        promptAnswer = "Building a warm, honest marriage anchored in mutual respect, grace, and intentional presence.",
        secondaryPromptQuestion = "A typical weekend morning looks like...",
        secondaryPromptAnswer = "Brewing single-origin pour-over and wandering through architectural bookstores.",
        voiceIntroLabel = "Why slow mornings matter most",
        voiceIntroSeconds = 26,
        photoUrl = "drawable://img_maya_portrait",
        galleryPhotos = listOf(
            PhotoStorySlot(1, "drawable://img_maya_portrait", "Morning espresso & studio sketches in Marylebone"),
            PhotoStorySlot(2, "drawable://img_soraya_portrait", "Afternoon light after ceramic glazing"),
            PhotoStorySlot(3, "drawable://img_oryn_welcome_emblem", "Hand-drawn botanical motif from my journal")
        ),
        phoneVerified = true,
        photoVerified = true,
        idVerified = true,
        discoverable = true,
        compatibilityHighlights = listOf("Contemplative Rhythm", "Marylebone • London", "Verified Member"),
        marriageIntention = "Seeking marriage within 1–2 years",
        datingIntentions = "Seeking marriage within 1–2 years",
        childrenStatus = "No",
        familyPlans = "Want children",
        drugs = "No",
        smoking = "No",
        marijuana = "No",
        drinking = "Sometimes",
        politics = "Moderate",
        datingPreferences = DatingPreferences(
            heightOpenToAll = false,
            heightMinCm = 173,
            heightMaxCm = 196,
            heightDealbreaker = false,
            datingIntentions = PreferenceCategoryFilter(
                listOf("Seeking marriage within 1 year", "Seeking marriage within 1–2 years"),
                dealbreaker = false
            ),
            children = PreferenceCategoryFilter(listOf("No"), dealbreaker = false),
            familyPlans = PreferenceCategoryFilter(listOf("Want children", "Open to children"), dealbreaker = false),
            smoking = PreferenceCategoryFilter(listOf("No"), dealbreaker = false),
            drinking = PreferenceCategoryFilter(listOf("No", "Sometimes"), dealbreaker = false),
            education = PreferenceCategoryFilter(listOf("Undergrad", "Postgrad"), dealbreaker = false)
        )
    )

    fun omarProfile(uid: String = DemoPersona.OMAR.userId): DiscoveryProfile = DiscoveryProfile(
        userId = uid,
        displayName = "Omar",
        age = 30L,
        dateOfBirthIso = "1996-06-14",
        gender = "Man",
        interestedIn = listOf("Woman"),
        maritalStatus = "Single",
        bio = "Urban planner designing walkable, green neighborhoods. Seeking a sincere marriage built on faith, warmth, and thoughtful companionship.",
        faith = "Islam",
        faithBranch = "Sunni",
        schoolOfThought = "Hanafi",
        practiceLevel = "Practicing Regularly",
        dietaryLiving = "Halal / Conscious Dining",
        reflectionHabit = "Daily prayers & quiet stillness",
        hijabStatus = "",
        hasChildren = false,
        childrenCount = 0,
        willingToMarryWithChildren = "Open",
        heightCm = 181,
        fitnessRhythm = "Running & weekend rowing",
        heritage = "Levantine & British",
        primaryNationality = "GBR",
        dualNationality = "JOR",
        nationalities = listOf("GBR", "JOR"),
        originGeo = GeoAddressTier(
            region = "Middle East",
            countryIso3 = "JOR",
            countryName = "Jordan",
            adminDivision = "Amman Governorate",
            city = "Amman",
            district = "Abdoun"
        ),
        residenceGeo = GeoAddressTier(
            region = "Europe",
            countryIso3 = "GBR",
            countryName = "United Kingdom",
            adminDivision = "London & South East",
            city = "London",
            district = "Clerkenwell"
        ),
        nativeLanguage = "Arabic",
        spokenLanguages = listOf("Arabic", "English"),
        languagePreferences = listOf("Arabic", "English"),
        hometown = "Amman, Jordan",
        occupation = "Senior Urban Planner",
        companyOrStudio = "Civic Commons Lab",
        education = "MSc Urbanism",
        almaMater = "London School of Economics",
        cityName = "London",
        neighborhoodName = "Clerkenwell",
        latitude = 51.5238,
        longitude = -0.1045,
        lifestyleTags = listOf("Urban Design", "Chess", "Independent Bookshops", "Nature Walks", "Community Service"),
        promptQuestion = "Together, we could...",
        promptAnswer = "Trade book notes over mint tea, build a welcoming Muslim home, and play unhurried chess.",
        secondaryPromptQuestion = "What brings me peace right now...",
        secondaryPromptAnswer = "Fajr stillness before London wakes up and sketching transit plazas by hand.",
        voiceIntroLabel = "A favorite bookshop & morning mint tea",
        voiceIntroSeconds = 31,
        photoUrl = "drawable://img_omar_portrait",
        galleryPhotos = listOf(
            PhotoStorySlot(1, "drawable://img_omar_portrait", "Browsing urban monographs in Clerkenwell"),
            PhotoStorySlot(2, "drawable://img_daniel_portrait", "Sunday walk through Regent's Conservatory"),
            PhotoStorySlot(3, "drawable://img_oryn_ribbon_emblem", "Collected neighborhood field sketches")
        ),
        phoneVerified = true,
        photoVerified = true,
        idVerified = true,
        discoverable = true,
        compatibilityHighlights = listOf("Shared Values", "2 km away", "ID & Phone Verified"),
        marriageIntention = "Seeking marriage within 1 year",
        datingIntentions = "Seeking marriage within 1 year",
        childrenStatus = "No",
        familyPlans = "Want children",
        drugs = "No",
        smoking = "No",
        marijuana = "No",
        drinking = "No",
        politics = "Moderate",
        datingPreferences = DatingPreferences(
            heightOpenToAll = false,
            heightMinCm = 158,
            heightMaxCm = 178,
            heightDealbreaker = false,
            datingIntentions = PreferenceCategoryFilter(
                listOf("Seeking marriage within 1 year", "Seeking marriage within 1–2 years"),
                dealbreaker = false
            ),
            children = PreferenceCategoryFilter(listOf("No"), dealbreaker = false),
            familyPlans = PreferenceCategoryFilter(listOf("Want children", "Open to children"), dealbreaker = false),
            smoking = PreferenceCategoryFilter(listOf("No"), dealbreaker = false),
            drinking = PreferenceCategoryFilter(listOf("No"), dealbreaker = false),
            education = PreferenceCategoryFilter(listOf("Undergrad", "Postgrad"), dealbreaker = false)
        )
    )

    fun sorayaProfile(): DiscoveryProfile = DiscoveryProfile(
        userId = "demo_soraya_29",
        displayName = "Soraya",
        age = 29L,
        gender = "Woman",
        interestedIn = listOf("Man"),
        maritalStatus = "Single",
        bio = "Clinical psychologist specializing in mindfulness and family wellbeing. Seeking a marriage grounded in sincerity and emotional clarity.",
        faith = "Islam",
        faithBranch = "Other Islamic traditions",
        schoolOfThought = "Sufi / Contemplative",
        practiceLevel = "Contemplative & Steady",
        dietaryLiving = "Halal / Conscious Dining",
        reflectionHabit = "Morning reflection and gratitude journal",
        hijabStatus = OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB,
        hasChildren = false,
        childrenCount = 0,
        willingToMarryWithChildren = "Open",
        heightCm = 167,
        fitnessRhythm = "Vinyasa & cycling",
        heritage = "Syrian & British",
        primaryNationality = "SYR",
        dualNationality = "GBR",
        nationalities = listOf("SYR", "GBR"),
        originGeo = GeoAddressTier(
            region = "Middle East",
            countryIso3 = "SYR",
            countryName = "Syria",
            adminDivision = "Damascus Governorate",
            city = "Damascus",
            district = "Al Malki"
        ),
        residenceGeo = GeoAddressTier(
            region = "Europe",
            countryIso3 = "GBR",
            countryName = "United Kingdom",
            adminDivision = "London & South East",
            city = "London",
            district = "Kensington"
        ),
        nativeLanguage = "Arabic",
        spokenLanguages = listOf("Arabic", "English"),
        languagePreferences = listOf("Arabic", "English"),
        hometown = "Damascus, Syria",
        occupation = "Clinical Psychologist",
        companyOrStudio = "Harbour Practice",
        education = "DClinPsy",
        almaMater = "King's College London",
        cityName = "London",
        neighborhoodName = "Kensington",
        latitude = 51.5015,
        longitude = -0.1938,
        lifestyleTags = listOf("Mindfulness", "Botanicals", "Tea Rituals", "Poetry", "Quiet Mornings"),
        promptQuestion = "On Sunday mornings, you'll find me...",
        promptAnswer = "Journal open beside saffron cardamom tea before walking toward Kensington Gardens.",
        secondaryPromptQuestion = "I appreciate someone who...",
        secondaryPromptAnswer = "Listens to understand rather than rush, and values emotional clarity in marriage.",
        voiceIntroLabel = "Warm greetings & weekend reflections",
        voiceIntroSeconds = 22,
        photoUrl = "drawable://img_soraya_portrait",
        galleryPhotos = listOf(
            PhotoStorySlot(1, "drawable://img_soraya_portrait", "Morning herbal tea in Kensington"),
            PhotoStorySlot(2, "drawable://img_maya_portrait", "Gallery visit at the Serpentine Pavilion"),
            PhotoStorySlot(3, "drawable://img_oryn_welcome_emblem", "Evening reading notes")
        ),
        phoneVerified = true,
        photoVerified = true,
        idVerified = true,
        discoverable = true,
        marriageIntention = "Seeking marriage within 1–2 years",
        datingIntentions = "Seeking marriage within 1–2 years",
        childrenStatus = "No",
        familyPlans = "Want children",
        drugs = "No",
        smoking = "No",
        marijuana = "No",
        drinking = "No",
        politics = "Moderate",
        datingPreferences = DatingPreferences(
            heightOpenToAll = false,
            heightMinCm = 172,
            heightMaxCm = 194,
            heightDealbreaker = false,
            datingIntentions = PreferenceCategoryFilter(
                listOf("Seeking marriage within 1 year", "Seeking marriage within 1–2 years"),
                dealbreaker = false
            ),
            familyPlans = PreferenceCategoryFilter(listOf("Want children", "Open to children"), dealbreaker = false),
            smoking = PreferenceCategoryFilter(listOf("No"), dealbreaker = false),
            education = PreferenceCategoryFilter(listOf("Postgrad"), dealbreaker = false)
        )
    )

    fun danielProfile(): DiscoveryProfile = DiscoveryProfile(
        userId = "demo_daniel_31",
        displayName = "Daniel",
        age = 31L,
        gender = "Man",
        interestedIn = listOf("Woman"),
        maritalStatus = "Single",
        bio = "Botanical curator caring for heritage glasshouses. Grounded in Christian faith, family stewardship, home-cooked dinners, and acoustic folk.",
        faith = "Christianity",
        faithBranch = "Catholic",
        schoolOfThought = "Roman Catholic",
        practiceLevel = "Contemplative & Steady",
        dietaryLiving = "Balanced & Mindful",
        reflectionHabit = "Weekly church / mosque community gathering",
        hijabStatus = "",
        hasChildren = false,
        childrenCount = 0,
        willingToMarryWithChildren = "Yes",
        heightCm = 183,
        fitnessRhythm = "Rowing & coastal hikes",
        heritage = "Lebanese & British",
        primaryNationality = "GBR",
        dualNationality = "LBN",
        nationalities = listOf("GBR", "LBN"),
        originGeo = GeoAddressTier(
            region = "Middle East",
            countryIso3 = "LBN",
            countryName = "Lebanon",
            adminDivision = "Mount Lebanon Governorate",
            city = "Jounieh",
            district = "Kaslik"
        ),
        residenceGeo = GeoAddressTier(
            region = "Europe",
            countryIso3 = "GBR",
            countryName = "United Kingdom",
            adminDivision = "London & South East",
            city = "London",
            district = "Kew Gardens"
        ),
        nativeLanguage = "English",
        spokenLanguages = listOf("English", "Arabic", "French"),
        languagePreferences = listOf("English", "Arabic"),
        hometown = "Richmond, London",
        occupation = "Botanical Curator",
        companyOrStudio = "Royal Conservatory",
        education = "MSc Plant Conservation",
        almaMater = "Edinburgh University",
        cityName = "London",
        neighborhoodName = "Kew Gardens",
        latitude = 51.4787,
        longitude = -0.2956,
        lifestyleTags = listOf("Botanicals", "Acoustic Music", "Culinary Arts", "Nature Walks", "Volunteering"),
        promptQuestion = "My non-negotiable on values and intentional life...",
        promptAnswer = "Kindness under pressure, patience in marriage, and keeping phones away at the dinner table.",
        secondaryPromptQuestion = "Together, we could...",
        secondaryPromptAnswer = "Cook slow Mediterranean dinners and wander winter glasshouses while it rains outside.",
        voiceIntroLabel = "Walk through the palm house",
        voiceIntroSeconds = 19,
        photoUrl = "drawable://img_daniel_portrait",
        galleryPhotos = listOf(
            PhotoStorySlot(1, "drawable://img_daniel_portrait", "Golden hour inside the conservatory"),
            PhotoStorySlot(2, "drawable://img_omar_portrait", "Weekend bookshop stop near Richmond"),
            PhotoStorySlot(3, "drawable://img_oryn_ribbon_emblem", "Botanical field pressing")
        ),
        phoneVerified = true,
        photoVerified = true,
        idVerified = true,
        discoverable = true,
        marriageIntention = "Seeking marriage within 1 year",
        datingIntentions = "Seeking marriage within 1 year",
        childrenStatus = "No",
        familyPlans = "Want children",
        drugs = "No",
        smoking = "No",
        marijuana = "No",
        drinking = "Sometimes",
        politics = "Moderate",
        datingPreferences = DatingPreferences(
            heightOpenToAll = true,
            datingIntentions = PreferenceCategoryFilter(
                listOf("Seeking marriage within 1 year", "Seeking marriage within 1–2 years"),
                dealbreaker = false
            ),
            children = PreferenceCategoryFilter(listOf("No", "Yes"), dealbreaker = false),
            familyPlans = PreferenceCategoryFilter(listOf("Want children", "Open to children"), dealbreaker = false),
            smoking = PreferenceCategoryFilter(listOf("No"), dealbreaker = false)
        )
    )

    fun tariqProfile(): DiscoveryProfile = DiscoveryProfile(
        userId = "demo_tariq_32",
        displayName = "Tariq",
        age = 32L,
        gender = "Man",
        interestedIn = listOf("Woman"),
        maritalStatus = "Single",
        bio = "Acoustic engineer crafting concert halls and quiet sanctuaries. Seeking a family-oriented marriage grounded in kindness and faith.",
        faith = "Islam",
        faithBranch = "Sunni",
        schoolOfThought = "Maliki",
        practiceLevel = "Moderate & Growing",
        dietaryLiving = "Halal / Conscious Dining",
        reflectionHabit = "Morning reflection and gratitude journal",
        hijabStatus = "",
        hasChildren = false,
        childrenCount = 0,
        willingToMarryWithChildren = "Open",
        heightCm = 179,
        fitnessRhythm = "Swimming & bouldering",
        heritage = "Moroccan & Canadian",
        primaryNationality = "MAR",
        dualNationality = "CAN",
        nationalities = listOf("MAR", "CAN"),
        originGeo = GeoAddressTier(
            region = "North Africa",
            countryIso3 = "MAR",
            countryName = "Morocco",
            adminDivision = "Rabat-Salé-Kénitra",
            city = "Rabat",
            district = "Agdal"
        ),
        residenceGeo = GeoAddressTier(
            region = "Europe",
            countryIso3 = "GBR",
            countryName = "United Kingdom",
            adminDivision = "London & South East",
            city = "London",
            district = "Shoreditch"
        ),
        nativeLanguage = "Arabic",
        spokenLanguages = listOf("Arabic", "French", "English"),
        languagePreferences = listOf("Arabic", "French", "English"),
        hometown = "Rabat, Morocco",
        occupation = "Acoustic Engineer",
        companyOrStudio = "Resonance Studio",
        education = "MEng Acoustics",
        almaMater = "McGill University",
        cityName = "London",
        neighborhoodName = "Shoreditch",
        latitude = 51.5246,
        longitude = -0.0780,
        lifestyleTags = listOf("Architecture", "Analog Photo", "Travel", "Classical Music", "Tea Rituals"),
        promptQuestion = "A typical weekend morning looks like...",
        promptAnswer = "Pour-over coffee, listening to oud vinyls, and sketching acoustic baffles.",
        photoUrl = "drawable://img_omar_portrait",
        galleryPhotos = listOf(
            PhotoStorySlot(1, "drawable://img_omar_portrait", "Studio corner in Shoreditch"),
            PhotoStorySlot(2, "drawable://img_daniel_portrait", "Afternoon walk along Regent's Canal")
        ),
        phoneVerified = true,
        photoVerified = true,
        idVerified = true,
        discoverable = true,
        marriageIntention = "Serious marriage intention",
        datingIntentions = "Serious marriage intention",
        childrenStatus = "No",
        familyPlans = "Want children",
        drugs = "No",
        smoking = "No",
        marijuana = "No",
        drinking = "No",
        politics = "Moderate",
        datingPreferences = DatingPreferences(
            heightOpenToAll = false,
            heightMinCm = 156,
            heightMaxCm = 180,
            heightDealbreaker = false,
            datingIntentions = PreferenceCategoryFilter(
                listOf("Seeking marriage within 1–2 years", "Serious marriage intention"),
                dealbreaker = false
            ),
            smoking = PreferenceCategoryFilter(listOf("No"), dealbreaker = false)
        )
    )

    fun maryamProfile(): DiscoveryProfile = DiscoveryProfile(
        userId = "demo_maryam_27",
        displayName = "Maryam",
        age = 27L,
        gender = "Woman",
        interestedIn = listOf("Man"),
        maritalStatus = "Single",
        bio = "Documentary producer spotlighting architecture and craft traditions. Seeking sincerity, warmth, and a devout Muslim marriage.",
        faith = "Islam",
        faithBranch = "Sunni",
        schoolOfThought = "Shafi'i",
        practiceLevel = "Practicing Regularly",
        dietaryLiving = "Halal / Zabiha Strict",
        reflectionHabit = "Daily prayers & quiet stillness",
        hijabStatus = OrynFaithCatalog.HIJAB_STATUS_HIJAB,
        hasChildren = false,
        childrenCount = 0,
        willingToMarryWithChildren = "No",
        heightCm = 165,
        fitnessRhythm = "Morning jogs & stretching",
        heritage = "Egyptian & British",
        primaryNationality = "EGY",
        dualNationality = "GBR",
        nationalities = listOf("EGY", "GBR"),
        originGeo = GeoAddressTier(
            region = "North Africa",
            countryIso3 = "EGY",
            countryName = "Egypt",
            adminDivision = "Cairo Governorate",
            city = "Cairo",
            district = "Maadi"
        ),
        residenceGeo = GeoAddressTier(
            region = "Europe",
            countryIso3 = "GBR",
            countryName = "United Kingdom",
            adminDivision = "London & South East",
            city = "London",
            district = "Notting Hill"
        ),
        nativeLanguage = "Arabic",
        spokenLanguages = listOf("Arabic", "English"),
        languagePreferences = listOf("Arabic", "English"),
        hometown = "Cairo, Egypt",
        occupation = "Documentary Producer",
        companyOrStudio = "Crescent Frame Docs",
        education = "BA Film & Anthropology",
        almaMater = "SOAS London",
        cityName = "London",
        neighborhoodName = "Notting Hill",
        latitude = 51.5112,
        longitude = -0.2054,
        lifestyleTags = listOf("Cinema", "Bookshops", "Community Service", "Travel", "Culinary Arts"),
        promptQuestion = "Together, we could...",
        promptAnswer = "Visit small cinema retrospectives and compare notes over mint tea.",
        photoUrl = "drawable://img_maya_portrait",
        galleryPhotos = listOf(
            PhotoStorySlot(1, "drawable://img_maya_portrait", "Editing suite coffee break"),
            PhotoStorySlot(2, "drawable://img_soraya_portrait", "Afternoon at Portobello bookstall")
        ),
        phoneVerified = true,
        photoVerified = true,
        idVerified = true,
        discoverable = true,
        marriageIntention = "Family-involved marriage introduction",
        datingIntentions = "Family-involved marriage introduction",
        childrenStatus = "No",
        familyPlans = "Want children",
        drugs = "No",
        smoking = "No",
        marijuana = "No",
        drinking = "No",
        politics = "Moderate",
        datingPreferences = DatingPreferences(
            heightOpenToAll = false,
            heightMinCm = 174,
            heightMaxCm = 195,
            heightDealbreaker = false,
            datingIntentions = PreferenceCategoryFilter(
                listOf("Seeking marriage within 1 year", "Family-involved marriage introduction"),
                dealbreaker = false
            ),
            children = PreferenceCategoryFilter(listOf("No"), dealbreaker = false),
            familyPlans = PreferenceCategoryFilter(listOf("Want children"), dealbreaker = false),
            smoking = PreferenceCategoryFilter(listOf("No"), dealbreaker = false),
            drinking = PreferenceCategoryFilter(listOf("No"), dealbreaker = false)
        )
    )

    fun demoAccountFor(persona: DemoPersona, profile: DiscoveryProfile): UserAccount = UserAccount(
        userId = profile.userId,
        email = when (persona) {
            DemoPersona.MAYA -> "maya.demo@privaterelay.oryn.app"
            DemoPersona.OMAR -> "omar.almansoor@privaterelay.oryn.app"
            DemoPersona.CUSTOM -> "member@privaterelay.oryn.app"
        },
        phoneNumber = when (persona) {
            DemoPersona.MAYA -> "+447700900123"
            DemoPersona.OMAR -> "+447700900456"
            DemoPersona.CUSTOM -> "+16505553434"
        },
        phoneVerified = true,
        phoneChannel = "sms",
        idVerified = true,
        verifiedDocType = "national_id",
        passkeyEnabled = true,
        countryIso3 = "GBR",
        countryName = "United Kingdom",
        dialCode = "+44",
        minAge = 24L,
        maxAge = 38L,
        maxDistanceKm = 80L,
        distanceMiles = 50,
        locationPrecision = "neighborhood",
        reachMode = "local",
        priorityOrder = "local_first",
        spiritualReach = true,
        targetCountries = listOf("GBR", "EGY", "SAU", "ARE"),
        targetSubregions = listOf("London & South East"),
        acceptedTraditions = emptyList(),
        openToAllTraditions = true,
        verifiedMembersOnly = false,
        readReceiptsEnabled = true,
        quietHoursEnabled = false,
        discreetMode = false,
        latitude = profile.latitude,
        longitude = profile.longitude,
        cityName = profile.cityName,
        neighborhoodName = profile.neighborhoodName,
        datingPreferences = profile.datingPreferences,
        covenantAccepted = true,
        onboardingComplete = true
    )

    fun allDemoCandidates(): List<DiscoveryProfile> = listOf(
        omarProfile(),
        mayaProfile(),
        danielProfile(),
        sorayaProfile(),
        tariqProfile(),
        maryamProfile()
    )

    fun seededLikesFor(activeUid: String, myProfile: DiscoveryProfile): List<ConnectionLike> {
        val now = Timestamp(Date())
        return when (activeUid) {
            DemoPersona.MAYA.userId -> listOf(
                ConnectionLike(
                    id = "like_daniel_to_maya",
                    fromUid = "demo_daniel_31",
                    toUid = activeUid,
                    participantUids = listOf("demo_daniel_31", activeUid),
                    fromDisplayName = "Daniel",
                    fromAge = 31L,
                    fromCity = "Kew Gardens, London",
                    fromFaithSummary = "Christianity • Catholic • Roman Catholic",
                    fromVerified = true,
                    fromPhotoUrl = "drawable://img_daniel_portrait",
                    toDisplayName = myProfile.displayName,
                    toPhotoUrl = myProfile.photoUrl,
                    interactionType = "prompt_reply",
                    promptQuestion = myProfile.promptQuestion,
                    note = "That harmony between studio sketches and Sunday mornings feels wonderfully grounded. Would love to introduce ourselves sincerely.",
                    status = "pending",
                    createdAt = now
                ),
                ConnectionLike(
                    id = "like_tariq_to_maya",
                    fromUid = "demo_tariq_32",
                    toUid = activeUid,
                    participantUids = listOf("demo_tariq_32", activeUid),
                    fromDisplayName = "Tariq",
                    fromAge = 32L,
                    fromCity = "Shoreditch, London",
                    fromFaithSummary = "Islam • Sunni • Maliki",
                    fromVerified = true,
                    fromPhotoUrl = "drawable://img_omar_portrait",
                    toDisplayName = myProfile.displayName,
                    toPhotoUrl = myProfile.photoUrl,
                    interactionType = "photo_comment",
                    targetPhotoCaption = "Morning espresso & studio sketches in Marylebone",
                    note = "Acoustics and architecture are cousins—would enjoy hearing what spaces inspire you most in London.",
                    status = "pending",
                    createdAt = now
                )
            )

            DemoPersona.OMAR.userId -> listOf(
                ConnectionLike(
                    id = "like_soraya_to_omar",
                    fromUid = "demo_soraya_29",
                    toUid = activeUid,
                    participantUids = listOf("demo_soraya_29", activeUid),
                    fromDisplayName = "Soraya",
                    fromAge = 29L,
                    fromCity = "Kensington, London",
                    fromFaithSummary = "Islam • Sufi / Contemplative",
                    fromVerified = true,
                    fromPhotoUrl = "drawable://img_soraya_portrait",
                    toDisplayName = myProfile.displayName,
                    toPhotoUrl = myProfile.photoUrl,
                    interactionType = "prompt_reply",
                    promptQuestion = myProfile.promptQuestion,
                    note = "Walkable green neighborhoods plus mint tea and chess sounds like an ideal Saturday afternoon.",
                    status = "pending",
                    createdAt = now
                ),
                ConnectionLike(
                    id = "like_maryam_to_omar",
                    fromUid = "demo_maryam_27",
                    toUid = activeUid,
                    participantUids = listOf("demo_maryam_27", activeUid),
                    fromDisplayName = "Maryam",
                    fromAge = 27L,
                    fromCity = "Notting Hill, London",
                    fromFaithSummary = "Islam • Sunni • Shafi'i",
                    fromVerified = true,
                    fromPhotoUrl = "drawable://img_maya_portrait",
                    toDisplayName = myProfile.displayName,
                    toPhotoUrl = myProfile.photoUrl,
                    interactionType = "photo_comment",
                    targetPhotoCaption = "Browsing urban monographs in Clerkenwell",
                    note = "That Clerkenwell bookshop has the best architecture essays shelf in town!",
                    status = "pending",
                    createdAt = now
                )
            )

            else -> {
                if (myProfile.gender.equals("Man", ignoreCase = true) || myProfile.gender.equals("Male", ignoreCase = true)) {
                    listOf(
                        ConnectionLike(
                            id = "like_soraya_to_custom",
                            fromUid = "demo_soraya_29",
                            toUid = activeUid,
                            participantUids = listOf("demo_soraya_29", activeUid),
                            fromDisplayName = "Soraya",
                            fromAge = 29L,
                            fromCity = "Kensington, London",
                            fromFaithSummary = "Islam • Sufi / Contemplative",
                            fromVerified = true,
                            fromPhotoUrl = "drawable://img_soraya_portrait",
                            toDisplayName = myProfile.displayName,
                            toPhotoUrl = myProfile.photoUrl,
                            interactionType = "prompt_reply",
                            promptQuestion = myProfile.promptQuestion.ifBlank { "My values & rhythm..." },
                            note = "Loved reading your story—sincere marriage intentions resonate deeply.",
                            status = "pending",
                            createdAt = now
                        )
                    )
                } else {
                    listOf(
                        ConnectionLike(
                            id = "like_daniel_to_custom",
                            fromUid = "demo_daniel_31",
                            toUid = activeUid,
                            participantUids = listOf("demo_daniel_31", activeUid),
                            fromDisplayName = "Daniel",
                            fromAge = 31L,
                            fromCity = "Kew Gardens, London",
                            fromFaithSummary = "Christianity • Catholic • Roman Catholic",
                            fromVerified = true,
                            fromPhotoUrl = "drawable://img_daniel_portrait",
                            toDisplayName = myProfile.displayName,
                            toPhotoUrl = myProfile.photoUrl,
                            interactionType = "prompt_reply",
                            promptQuestion = myProfile.promptQuestion.ifBlank { "My values & rhythm..." },
                            note = "Loved reading your story—sincere marriage intentions resonate deeply.",
                            status = "pending",
                            createdAt = now
                        )
                    )
                }
            }
        }
    }

    fun seededMatchesFor(activeUid: String, myProfile: DiscoveryProfile): Pair<List<MatchThread>, Map<String, List<ChatMessage>>> {
        val nowMs = System.currentTimeMillis()
        val now = Timestamp(Date(nowMs))
        val minus14Min = Timestamp(Date(nowMs - 14 * 60_000L))
        val minus7Min = Timestamp(Date(nowMs - 7 * 60_000L))
        val minus25Min = Timestamp(Date(nowMs - 25 * 60_000L))
        return if (activeUid == DemoPersona.OMAR.userId ||
            myProfile.gender.equals("Man", ignoreCase = true) ||
            myProfile.gender.equals("Male", ignoreCase = true)
        ) {
            val matchId = "demo_match_maya_omar"
            val match = MatchThread(
                id = matchId,
                participantUids = listOf(activeUid, DemoPersona.MAYA.userId),
                createdByUid = activeUid,
                userAId = activeUid,
                userAName = myProfile.displayName,
                userAPhoto = myProfile.photoUrl,
                userBId = DemoPersona.MAYA.userId,
                userBName = "Maya",
                userBPhoto = "drawable://img_maya_portrait",
                icebreakerPrompt = "My non-negotiable on values and intentional life...",
                icebreakerNote = "Your reflection on quiet Sunday mornings really resonated with me.",
                lastMessage = "Shall we continue our Chess opening while we chat?",
                lastSenderUid = DemoPersona.MAYA.userId,
                unreadCount = 1,
                activeGameType = "chess",
                activeGameStatus = "in_progress",
                lastMessageAt = now,
                createdAt = minus14Min
            )
            val msgs = listOf(
                ChatMessage(
                    id = "m_1",
                    senderUid = activeUid,
                    participantUids = match.participantUids,
                    text = "Hi Maya — your note on building a grounded home felt refreshing. Which architecture book is beside your espresso lately?",
                    messageType = "text",
                    createdAt = minus14Min
                ),
                ChatMessage(
                    id = "m_2",
                    senderUid = DemoPersona.MAYA.userId,
                    participantUids = match.participantUids,
                    text = "Voice note: Morning studio check-in (0:24)",
                    messageType = "voice_note",
                    audioDurationSeconds = 24,
                    audioWaveform = listOf(0.3f, 0.7f, 0.9f, 0.5f, 0.8f, 0.4f, 0.65f, 0.85f, 0.45f, 0.6f, 0.35f, 0.75f),
                    createdAt = minus7Min
                ),
                ChatMessage(
                    id = "m_3",
                    senderUid = DemoPersona.MAYA.userId,
                    participantUids = match.participantUids,
                    text = "Shall we continue our Chess opening while we chat?",
                    messageType = "game_invite",
                    createdAt = now
                )
            )
            listOf(match) to mapOf(matchId to msgs)
        } else {
            val matchId = "demo_match_maya_omar"
            val match1 = MatchThread(
                id = matchId,
                participantUids = listOf(activeUid, DemoPersona.OMAR.userId),
                createdByUid = DemoPersona.OMAR.userId,
                userAId = activeUid,
                userAName = myProfile.displayName,
                userAPhoto = myProfile.photoUrl,
                userBId = DemoPersona.OMAR.userId,
                userBName = "Omar",
                userBPhoto = "drawable://img_omar_portrait",
                icebreakerPrompt = "My non-negotiable on values and intentional life...",
                icebreakerNote = "Your reflection on quiet Sunday mornings really resonated with me.",
                lastMessage = "Shall we play a quick game of Chess while we chat?",
                lastSenderUid = DemoPersona.OMAR.userId,
                unreadCount = 1,
                activeGameType = "chess",
                activeGameStatus = "in_progress",
                lastMessageAt = now,
                createdAt = minus14Min
            )
            val match2Id = "demo_match_soraya"
            val match2 = MatchThread(
                id = match2Id,
                participantUids = listOf(activeUid, "demo_soraya_29"),
                createdByUid = "demo_soraya_29",
                userAId = activeUid,
                userAName = myProfile.displayName,
                userAPhoto = myProfile.photoUrl,
                userBId = "demo_soraya_29",
                userBName = "Soraya",
                userBPhoto = "drawable://img_soraya_portrait",
                icebreakerPrompt = "On Sunday mornings, you'll find me...",
                icebreakerNote = "Let's swap favorite quiet teahouses in London.",
                lastMessage = "Sent an invitation for a Mindful 15-min Voice Call",
                lastSenderUid = "demo_soraya_29",
                unreadCount = 1,
                activeGameType = "alignment_quiz",
                activeGameStatus = "invitation_sent",
                lastMessageAt = minus25Min,
                createdAt = minus25Min
            )
            val msgs1 = listOf(
                ChatMessage(
                    id = "m_101",
                    senderUid = DemoPersona.OMAR.userId,
                    participantUids = match1.participantUids,
                    text = "Hi Maya — I'm glad we connected. Urban planning and architectural craft share so much quiet patience.",
                    messageType = "text",
                    createdAt = minus14Min
                ),
                ChatMessage(
                    id = "m_102",
                    senderUid = DemoPersona.OMAR.userId,
                    participantUids = match1.participantUids,
                    text = "Voice note from Clerkenwell bookshop",
                    messageType = "voice_note",
                    audioDurationSeconds = 28,
                    audioWaveform = listOf(0.25f, 0.55f, 0.85f, 0.65f, 0.9f, 0.45f, 0.7f, 0.5f, 0.8f, 0.6f, 0.4f, 0.3f),
                    createdAt = minus7Min
                ),
                ChatMessage(
                    id = "m_103",
                    senderUid = DemoPersona.OMAR.userId,
                    participantUids = match1.participantUids,
                    text = "Shall we play a quick game of Chess while we chat?",
                    messageType = "game_invite",
                    createdAt = now
                )
            )
            val msgs2 = listOf(
                ChatMessage(
                    id = "m_201",
                    senderUid = "demo_soraya_29",
                    participantUids = match2.participantUids,
                    text = "Would you enjoy a calm 15-minute Mindful Call this Sunday afternoon?",
                    messageType = "call_invite",
                    createdAt = minus25Min
                )
            )
            listOf(match1, match2) to mapOf(matchId to msgs1, match2Id to msgs2)
        }
    }

    fun generateSimulatedPartnerReply(partnerName: String, userText: String): String {
        val lower = userText.lowercase()
        return when {
            "chess" in lower || "game" in lower ->
                "I just made my move! Tap 'Open Chess Board' anytime to keep our correspondence rally going."
            "tea" in lower || "coffee" in lower || "espresso" in lower ->
                "Nothing beats an unhurried morning cup before the city gets busy. Which neighborhood cafe is your sanctuary?"
            "call" in lower || "voice" in lower ->
                "That sounds really thoughtful. Anytime this week works nicely for an unhurried mindful conversation."
            else ->
                "Thank you for sharing that thoughtfully, $partnerName appreciates sincere marriage intention and clarity. What has been inspiring your week most?"
        }
    }
}
