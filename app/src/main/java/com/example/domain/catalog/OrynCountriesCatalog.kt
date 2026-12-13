package com.example.domain.catalog

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class GeoAddressTier(
    val region: String = "",
    val countryIso3: String = "",
    val countryName: String = "",
    val adminDivision: String = "",
    val city: String = "",
    val district: String = ""
) {
    fun hasAny(): Boolean = listOf(region, countryIso3, countryName, adminDivision, city, district)
        .any { it.isNotBlank() }

    fun resolvedCountryName(): String {
        if (countryName.isNotBlank()) return countryName.trim()
        if (countryIso3.isNotBlank()) {
            return OrynCountriesCatalog.findByIsoOrName(countryIso3)?.name ?: countryIso3.trim()
        }
        return ""
    }

    fun resolvedRegion(): String {
        if (region.isNotBlank()) return region.trim()
        val found = OrynCountriesCatalog.findByIsoOrName(countryIso3.ifBlank { countryName })
        return found?.region.orEmpty()
    }

    fun summaryLabel(): String = listOf(
        district.trim(),
        city.trim(),
        adminDivision.trim(),
        resolvedCountryName().ifBlank { region.trim() }
    ).filter { it.isNotBlank() }.distinct().joinToString(", ")

    fun specificityTierCount(): Int = listOf(
        region.isNotBlank(),
        countryIso3.isNotBlank() || countryName.isNotBlank(),
        adminDivision.isNotBlank(),
        city.isNotBlank(),
        district.isNotBlank()
    ).count { it }

    /**
     * Checks whether this candidate location satisfies a structured query constraint across all
     * non-blank hierarchy tiers: Region -> Country -> AdminDivision -> City -> District.
     * Any non-blank tier in [query] MUST be present and match on `this` (fail-closed if missing).
     */
    fun matchesQueryFailClosed(query: GeoAddressTier): Boolean {
        if (!query.hasAny()) return true
        if (query.region.isNotBlank()) {
            val myRegion = resolvedRegion()
            if (myRegion.isBlank() || !myRegion.equals(query.region.trim(), ignoreCase = true)) {
                return false
            }
        }
        val queryCountry = query.countryIso3.trim().ifBlank { query.countryName.trim() }
        if (queryCountry.isNotBlank()) {
            val myIso = countryIso3.trim().ifBlank {
                OrynCountriesCatalog.findByIsoOrName(countryName)?.iso3.orEmpty()
            }
            val queryIso = OrynCountriesCatalog.findByIsoOrName(queryCountry)?.iso3 ?: queryCountry
            val countryMatch = (myIso.isNotBlank() && myIso.equals(queryIso, ignoreCase = true)) ||
                (countryName.isNotBlank() && countryName.trim().equals(query.countryName.trim(), ignoreCase = true))
            if (!countryMatch) return false
        }
        if (query.adminDivision.isNotBlank()) {
            if (adminDivision.isBlank() || !adminDivision.trim().equals(query.adminDivision.trim(), ignoreCase = true)) {
                return false
            }
        }
        if (query.city.isNotBlank()) {
            if (city.isBlank() || !city.trim().equals(query.city.trim(), ignoreCase = true)) {
                return false
            }
        }
        if (query.district.isNotBlank()) {
            if (district.isBlank() || !district.trim().equals(query.district.trim(), ignoreCase = true)) {
                return false
            }
        }
        return true
    }

    /**
     * Returns similarity in [0.0, 1.0] based on deepest shared administrative hierarchy tier.
     */
    fun hierarchicalProximityScore(other: GeoAddressTier): Double {
        if (!hasAny() || !other.hasAny()) return 0.0
        if (district.isNotBlank() && district.equals(other.district, ignoreCase = true) &&
            city.isNotBlank() && city.equals(other.city, ignoreCase = true) &&
            resolvedCountryName().equals(other.resolvedCountryName(), ignoreCase = true)
        ) return 1.0
        if (city.isNotBlank() && city.equals(other.city, ignoreCase = true) &&
            resolvedCountryName().equals(other.resolvedCountryName(), ignoreCase = true)
        ) return 0.88
        if (adminDivision.isNotBlank() && adminDivision.equals(other.adminDivision, ignoreCase = true) &&
            resolvedCountryName().equals(other.resolvedCountryName(), ignoreCase = true)
        ) return 0.72
        if (resolvedCountryName().isNotBlank() &&
            resolvedCountryName().equals(other.resolvedCountryName(), ignoreCase = true)
        ) return 0.56
        if (resolvedRegion().isNotBlank() &&
            resolvedRegion().equals(other.resolvedRegion(), ignoreCase = true)
        ) return 0.34
        return 0.0
    }

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "region" to region.trim().take(64),
        "countryIso3" to countryIso3.trim().uppercase().take(8),
        "countryName" to countryName.trim().take(80),
        "adminDivision" to adminDivision.trim().take(80),
        "city" to city.trim().take(80),
        "district" to district.trim().take(80)
    )

    companion object {
        fun fromMap(map: Map<*, *>?): GeoAddressTier {
            if (map == null) return GeoAddressTier()
            return GeoAddressTier(
                region = (map["region"] as? String)?.trim().orEmpty(),
                countryIso3 = (map["countryIso3"] as? String)?.trim().orEmpty(),
                countryName = (map["countryName"] as? String)?.trim().orEmpty(),
                adminDivision = (map["adminDivision"] as? String)?.trim().orEmpty(),
                city = (map["city"] as? String)?.trim().orEmpty(),
                district = (map["district"] as? String)?.trim().orEmpty()
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CompoundGeoNationalityRule(
    val nationalities: List<String> = emptyList(),
    val targetLocations: List<GeoAddressTier> = emptyList(),
    val locationScope: String = "residence" // residence | origin | any
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "nationalities" to nationalities.map { it.trim().take(12) }.filter { it.isNotEmpty() }.distinct().take(12),
        "targetLocations" to targetLocations.take(12).map { it.toFirestoreMap() },
        "locationScope" to when (locationScope.trim().lowercase()) {
            "origin" -> "origin"
            "any" -> "any"
            else -> "residence"
        }
    )

    companion object {
        fun fromMap(map: Map<*, *>?): CompoundGeoNationalityRule {
            if (map == null) return CompoundGeoNationalityRule()
            val nats = (map["nationalities"] as? List<*>)?.mapNotNull { (it as? String)?.trim() } ?: emptyList()
            val locs = (map["targetLocations"] as? List<*>)?.mapNotNull {
                (it as? Map<*, *>)?.let { m -> GeoAddressTier.fromMap(m) }
            } ?: emptyList()
            val scope = (map["locationScope"] as? String)?.trim().orEmpty().ifBlank { "residence" }
            return CompoundGeoNationalityRule(
                nationalities = nats,
                targetLocations = locs,
                locationScope = scope
            )
        }
    }
}

data class AdminCityEntry(
    val name: String,
    val districts: List<String> = emptyList()
)

data class AdminDivisionEntry(
    val name: String,
    val cities: List<AdminCityEntry> = emptyList()
)

data class CountryGeoStructure(
    val countryIso3: String,
    val divisionLabelEn: String,
    val divisionLabelAr: String,
    val divisions: List<AdminDivisionEntry>
)

data class OrynCountry(
    val iso3: String,
    val name: String,
    val dialCode: String,
    val flag: String,
    val region: String,
    val subregions: List<String> = emptyList(),
    val arabicName: String = ""
)

object OrynCountriesCatalog {
    val allCountries: List<OrynCountry> = listOf(
        OrynCountry("AFG", "Afghanistan", "+93", "🇦🇫", "South Asia"),
        OrynCountry("ALB", "Albania", "+355", "🇦🇱", "Europe"),
        OrynCountry("DZA", "Algeria", "+213", "🇩🇿", "North Africa", listOf("Algiers", "Oran", "Constantine"), "الجزائر"),
        OrynCountry("AND", "Andorra", "+376", "🇦🇩", "Europe"),
        OrynCountry("AGO", "Angola", "+244", "🇦🇴", "Sub-Saharan Africa"),
        OrynCountry("ATG", "Antigua and Barbuda", "+1-268", "🇦🇬", "Caribbean"),
        OrynCountry("ARG", "Argentina", "+54", "🇦🇷", "South America"),
        OrynCountry("ARM", "Armenia", "+374", "🇦🇲", "Caucasus"),
        OrynCountry("AUS", "Australia", "+61", "🇦🇺", "Oceania", listOf("New South Wales", "Victoria", "Queensland")),
        OrynCountry("AUT", "Austria", "+43", "🇦🇹", "Europe"),
        OrynCountry("AZE", "Azerbaijan", "+994", "🇦🇿", "Caucasus"),
        OrynCountry("BHS", "Bahamas", "+1-242", "🇧🇸", "Caribbean"),
        OrynCountry("BHR", "Bahrain", "+973", "🇧🇭", "Middle East", listOf("Capital Governorate", "Muharraq Governorate"), "البحرين"),
        OrynCountry("BGD", "Bangladesh", "+880", "🇧🇩", "South Asia"),
        OrynCountry("BRB", "Barbados", "+1-246", "🇧🇧", "Caribbean"),
        OrynCountry("BLR", "Belarus", "+375", "🇧🇾", "Europe"),
        OrynCountry("BEL", "Belgium", "+32", "🇧🇪", "Europe"),
        OrynCountry("BLZ", "Belize", "+501", "🇧🇿", "Central America"),
        OrynCountry("BEN", "Benin", "+229", "🇧🇯", "West Africa"),
        OrynCountry("BTN", "Bhutan", "+975", "🇧🇹", "South Asia"),
        OrynCountry("BOL", "Bolivia", "+591", "🇧🇴", "South America"),
        OrynCountry("BIH", "Bosnia and Herzegovina", "+387", "🇧🇦", "Europe"),
        OrynCountry("BWA", "Botswana", "+267", "🇧🇼", "Southern Africa"),
        OrynCountry("BRA", "Brazil", "+55", "🇧🇷", "South America"),
        OrynCountry("BRN", "Brunei", "+673", "🇧🇳", "Southeast Asia"),
        OrynCountry("BGR", "Bulgaria", "+359", "🇧🇬", "Europe"),
        OrynCountry("BFA", "Burkina Faso", "+226", "🇧🇫", "West Africa"),
        OrynCountry("BDI", "Burundi", "+257", "🇧🇮", "East Africa"),
        OrynCountry("CPV", "Cabo Verde", "+238", "🇨🇻", "West Africa"),
        OrynCountry("KHM", "Cambodia", "+855", "🇰🇭", "Southeast Asia"),
        OrynCountry("CMR", "Cameroon", "+237", "🇨🇲", "Central Africa"),
        OrynCountry("CAN", "Canada", "+1", "🇨🇦", "North America", listOf("Ontario", "Quebec", "British Columbia", "Alberta"), "كندا"),
        OrynCountry("CAF", "Central African Republic", "+236", "🇨🇫", "Central Africa"),
        OrynCountry("TCD", "Chad", "+235", "🇹🇩", "Central Africa"),
        OrynCountry("CHL", "Chile", "+56", "🇨🇱", "South America"),
        OrynCountry("CHN", "China", "+86", "🇨🇳", "East Asia"),
        OrynCountry("COL", "Colombia", "+57", "🇨🇴", "South America"),
        OrynCountry("COM", "Comoros", "+269", "🇰🇲", "East Africa"),
        OrynCountry("COG", "Congo", "+242", "🇨🇬", "Central Africa"),
        OrynCountry("COD", "Congo (DRC)", "+243", "🇨🇩", "Central Africa"),
        OrynCountry("CRI", "Costa Rica", "+506", "🇨🇷", "Central America"),
        OrynCountry("CIV", "Côte d'Ivoire", "+225", "🇨🇮", "West Africa"),
        OrynCountry("HRV", "Croatia", "+385", "🇭🇷", "Europe"),
        OrynCountry("CUB", "Cuba", "+53", "🇨🇺", "Caribbean"),
        OrynCountry("CYP", "Cyprus", "+357", "🇨🇾", "Mediterranean"),
        OrynCountry("CZE", "Czechia", "+420", "🇨🇿", "Europe"),
        OrynCountry("DNK", "Denmark", "+45", "🇩🇰", "Europe"),
        OrynCountry("DJI", "Djibouti", "+253", "🇩🇯", "East Africa"),
        OrynCountry("DMA", "Dominica", "+1-767", "🇩🇲", "Caribbean"),
        OrynCountry("DOM", "Dominican Republic", "+1-809", "🇩🇴", "Caribbean"),
        OrynCountry("ECU", "Ecuador", "+593", "🇪🇨", "South America"),
        OrynCountry("EGY", "Egypt", "+20", "🇪🇬", "North Africa", listOf("Cairo Governorate", "Giza Governorate", "Alexandria Governorate"), "مصر"),
        OrynCountry("SLV", "El Salvador", "+503", "🇸🇻", "Central America"),
        OrynCountry("GNQ", "Equatorial Guinea", "+240", "🇬🇶", "Central Africa"),
        OrynCountry("ERI", "Eritrea", "+291", "🇪🇷", "East Africa"),
        OrynCountry("EST", "Estonia", "+372", "🇪🇪", "Europe"),
        OrynCountry("SWZ", "Eswatini", "+268", "🇸🇿", "Southern Africa"),
        OrynCountry("ETH", "Ethiopia", "+251", "🇪🇹", "East Africa"),
        OrynCountry("FJI", "Fiji", "+679", "🇫🇯", "Oceania"),
        OrynCountry("FIN", "Finland", "+358", "🇫🇮", "Europe"),
        OrynCountry("FRA", "France", "+33", "🇫🇷", "Europe", listOf("Île-de-France", "Auvergne-Rhône-Alpes", "Provence-Alpes-Côte d'Azur"), "فرنسا"),
        OrynCountry("GAB", "Gabon", "+241", "🇬🇦", "Central Africa"),
        OrynCountry("GMB", "Gambia", "+220", "🇬🇲", "West Africa"),
        OrynCountry("GEO", "Georgia", "+995", "🇬🇪", "Caucasus"),
        OrynCountry("DEU", "Germany", "+49", "🇩🇪", "Europe", listOf("Berlin", "Bavaria", "Hamburg", "North Rhine-Westphalia"), "ألمانيا"),
        OrynCountry("GHA", "Ghana", "+233", "🇬🇭", "West Africa"),
        OrynCountry("GRC", "Greece", "+30", "🇬🇷", "Europe"),
        OrynCountry("GRD", "Grenada", "+1-473", "🇬🇩", "Caribbean"),
        OrynCountry("GTM", "Guatemala", "+502", "🇬🇹", "Central America"),
        OrynCountry("GIN", "Guinea", "+224", "🇬🇳", "West Africa"),
        OrynCountry("GNB", "Guinea-Bissau", "+245", "🇬🇼", "West Africa"),
        OrynCountry("GUY", "Guyana", "+592", "🇬🇾", "South America"),
        OrynCountry("HTI", "Haiti", "+509", "🇭🇹", "Caribbean"),
        OrynCountry("HND", "Honduras", "+504", "🇭🇳", "Central America"),
        OrynCountry("HUN", "Hungary", "+36", "🇭🇺", "Europe"),
        OrynCountry("ISL", "Iceland", "+354", "🇮🇸", "Europe"),
        OrynCountry("IND", "India", "+91", "🇮🇳", "South Asia", listOf("Maharashtra", "Karnataka", "Delhi NCT", "Telangana")),
        OrynCountry("IDN", "Indonesia", "+62", "🇮🇩", "Southeast Asia", listOf("Jakarta", "West Java", "Bali")),
        OrynCountry("IRN", "Iran", "+98", "🇮🇷", "Middle East"),
        OrynCountry("IRQ", "Iraq", "+964", "🇮🇶", "Middle East", listOf("Baghdad Governorate", "Erbil Governorate", "Basra Governorate"), "العراق"),
        OrynCountry("IRL", "Ireland", "+353", "🇮🇪", "Europe", listOf("Leinster", "Munster", "Connacht")),
        OrynCountry("ISR", "Israel", "+972", "🇮🇱", "Middle East"),
        OrynCountry("ITA", "Italy", "+39", "🇮🇹", "Europe", listOf("Lombardy", "Lazio", "Tuscany")),
        OrynCountry("JAM", "Jamaica", "+1-876", "🇯🇲", "Caribbean"),
        OrynCountry("JPN", "Japan", "+81", "🇯🇵", "East Asia", listOf("Tokyo", "Kyoto", "Osaka")),
        OrynCountry("JOR", "Jordan", "+962", "🇯🇴", "Middle East", listOf("Amman Governorate", "Irbid Governorate", "Aqaba Governorate"), "الأردن"),
        OrynCountry("KAZ", "Kazakhstan", "+7", "🇰🇿", "Central Asia"),
        OrynCountry("KEN", "Kenya", "+254", "🇰🇪", "East Africa"),
        OrynCountry("KIR", "Kiribati", "+686", "🇰🇮", "Oceania"),
        OrynCountry("PRK", "Korea (North)", "+850", "🇰🇵", "East Asia"),
        OrynCountry("KOR", "Korea (South)", "+82", "🇰🇷", "East Asia", listOf("Seoul", "Busan")),
        OrynCountry("XKX", "Kosovo", "+383", "🇽🇰", "Europe"),
        OrynCountry("KWT", "Kuwait", "+965", "🇰🇼", "Middle East", listOf("Capital Governorate", "Hawalli Governorate", "Ahmadi Governorate"), "الكويت"),
        OrynCountry("KGZ", "Kyrgyzstan", "+996", "🇰🇬", "Central Asia"),
        OrynCountry("LAO", "Laos", "+856", "🇱🇦", "Southeast Asia"),
        OrynCountry("LVA", "Latvia", "+371", "🇱🇻", "Europe"),
        OrynCountry("LBN", "Lebanon", "+961", "🇱🇧", "Middle East", listOf("Beirut Governorate", "Mount Lebanon Governorate", "North Governorate"), "لبنان"),
        OrynCountry("LSO", "Lesotho", "+266", "🇱🇸", "Southern Africa"),
        OrynCountry("LBR", "Liberia", "+231", "🇱🇷", "West Africa"),
        OrynCountry("LBY", "Libya", "+218", "🇱🇾", "North Africa", arabicName = "ليبيا"),
        OrynCountry("LIE", "Liechtenstein", "+423", "🇱🇮", "Europe"),
        OrynCountry("LTU", "Lithuania", "+370", "🇱🇹", "Europe"),
        OrynCountry("LUX", "Luxembourg", "+352", "🇱🇺", "Europe"),
        OrynCountry("MDG", "Madagascar", "+261", "🇲🇬", "East Africa"),
        OrynCountry("MWI", "Malawi", "+265", "🇲🇼", "East Africa"),
        OrynCountry("MYS", "Malaysia", "+60", "🇲🇾", "Southeast Asia", listOf("Kuala Lumpur", "Selangor", "Penang")),
        OrynCountry("MDV", "Maldives", "+960", "🇲🇻", "South Asia"),
        OrynCountry("MLI", "Mali", "+223", "🇲🇱", "West Africa"),
        OrynCountry("MLT", "Malta", "+356", "🇲🇹", "Mediterranean"),
        OrynCountry("MHL", "Marshall Islands", "+692", "🇲🇭", "Oceania"),
        OrynCountry("MRT", "Mauritania", "+222", "🇲🇷", "West Africa"),
        OrynCountry("MUS", "Mauritius", "+230", "🇲🇺", "East Africa"),
        OrynCountry("MEX", "Mexico", "+52", "🇲🇽", "North America", listOf("Mexico City", "Jalisco")),
        OrynCountry("FSM", "Micronesia", "+691", "🇫🇲", "Oceania"),
        OrynCountry("MDA", "Moldova", "+373", "🇲🇩", "Europe"),
        OrynCountry("MCO", "Monaco", "+377", "🇲🇨", "Europe"),
        OrynCountry("MNG", "Mongolia", "+976", "🇲🇳", "East Asia"),
        OrynCountry("MNE", "Montenegro", "+382", "🇲🇪", "Europe"),
        OrynCountry("MAR", "Morocco", "+212", "🇲🇦", "North Africa", listOf("Casablanca-Settat", "Rabat-Salé-Kénitra", "Marrakech-Safi"), "المغرب"),
        OrynCountry("MOZ", "Mozambique", "+258", "🇲🇿", "East Africa"),
        OrynCountry("MMR", "Myanmar", "+95", "🇲🇲", "Southeast Asia"),
        OrynCountry("NAM", "Namibia", "+264", "🇳🇦", "Southern Africa"),
        OrynCountry("NRU", "Nauru", "+674", "🇳🇷", "Oceania"),
        OrynCountry("NPL", "Nepal", "+977", "🇳🇵", "South Asia"),
        OrynCountry("NLD", "Netherlands", "+31", "🇳🇱", "Europe", listOf("North Holland", "South Holland", "Utrecht")),
        OrynCountry("NZL", "New Zealand", "+64", "🇳🇿", "Oceania"),
        OrynCountry("NIC", "Nicaragua", "+505", "🇳🇮", "Central America"),
        OrynCountry("NER", "Niger", "+227", "🇳🇪", "West Africa"),
        OrynCountry("NGA", "Nigeria", "+234", "🇳🇬", "West Africa", listOf("Lagos State", "Federal Capital Territory")),
        OrynCountry("MKD", "North Macedonia", "+389", "🇲🇰", "Europe"),
        OrynCountry("NOR", "Norway", "+47", "🇳🇴", "Europe"),
        OrynCountry("OMN", "Oman", "+968", "🇴🇲", "Middle East", listOf("Muscat Governorate", "Dhofar Governorate"), "عمان"),
        OrynCountry("PAK", "Pakistan", "+92", "🇵🇰", "South Asia", listOf("Punjab", "Sindh", "Islamabad Capital Territory"), "باكستان"),
        OrynCountry("PLW", "Palau", "+680", "🇵🇼", "Oceania"),
        OrynCountry("PSE", "Palestine", "+970", "🇵🇸", "Middle East", listOf("Ramallah & Al-Bireh", "Jerusalem", "Nablus"), "فلسطين"),
        OrynCountry("PAN", "Panama", "+507", "🇵🇦", "Central America"),
        OrynCountry("PNG", "Papua New Guinea", "+675", "🇵🇬", "Oceania"),
        OrynCountry("PRY", "Paraguay", "+595", "🇵🇾", "South America"),
        OrynCountry("PER", "Peru", "+51", "🇵🇪", "South America"),
        OrynCountry("PHL", "Philippines", "+63", "🇵🇭", "Southeast Asia"),
        OrynCountry("POL", "Poland", "+48", "🇵🇱", "Europe"),
        OrynCountry("PRT", "Portugal", "+351", "🇵🇹", "Europe", listOf("Lisbon", "Porto")),
        OrynCountry("QAT", "Qatar", "+974", "🇶🇦", "Middle East", listOf("Doha Municipality", "Al Rayyan", "Al Daayen"), "قطر"),
        OrynCountry("ROU", "Romania", "+40", "🇷🇴", "Europe"),
        OrynCountry("RUS", "Russia", "+7", "🇷🇺", "Eurasia"),
        OrynCountry("RWA", "Rwanda", "+250", "🇷🇼", "East Africa"),
        OrynCountry("KNA", "Saint Kitts and Nevis", "+1-869", "🇰🇳", "Caribbean"),
        OrynCountry("LCA", "Saint Lucia", "+1-758", "🇱🇨", "Caribbean"),
        OrynCountry("VCT", "Saint Vincent and the Grenadines", "+1-784", "🇻🇨", "Caribbean"),
        OrynCountry("WSM", "Samoa", "+685", "🇼🇸", "Oceania"),
        OrynCountry("SMR", "San Marino", "+378", "🇸🇲", "Europe"),
        OrynCountry("STP", "São Tomé and Príncipe", "+239", "🇸🇹", "Central Africa"),
        OrynCountry("SAU", "Saudi Arabia", "+966", "🇸🇦", "Middle East", listOf("Riyadh Province", "Makkah Province", "Eastern Province", "Madinah Province"), "السعودية"),
        OrynCountry("SEN", "Senegal", "+221", "🇸🇳", "West Africa"),
        OrynCountry("SRB", "Serbia", "+381", "🇷🇸", "Europe"),
        OrynCountry("SYC", "Seychelles", "+248", "🇸🇨", "East Africa"),
        OrynCountry("SLE", "Sierra Leone", "+232", "🇸🇱", "West Africa"),
        OrynCountry("SGP", "Singapore", "+65", "🇸🇬", "Southeast Asia", listOf("Central Region", "East Region")),
        OrynCountry("SVK", "Slovakia", "+421", "🇸🇰", "Europe"),
        OrynCountry("SVN", "Slovenia", "+386", "🇸🇮", "Europe"),
        OrynCountry("SLB", "Solomon Islands", "+677", "🇸🇧", "Oceania"),
        OrynCountry("SOM", "Somalia", "+252", "🇸🇴", "East Africa"),
        OrynCountry("ZAF", "South Africa", "+27", "🇿🇦", "Southern Africa", listOf("Western Cape", "Gauteng")),
        OrynCountry("SSD", "South Sudan", "+211", "🇸🇸", "East Africa"),
        OrynCountry("ESP", "Spain", "+34", "🇪🇸", "Europe", listOf("Community of Madrid", "Catalonia")),
        OrynCountry("LKA", "Sri Lanka", "+94", "🇱🇰", "South Asia"),
        OrynCountry("SDN", "Sudan", "+249", "🇸🇩", "North Africa", listOf("Khartoum State"), "السودان"),
        OrynCountry("SUR", "Suriname", "+597", "🇸🇷", "South America"),
        OrynCountry("SWE", "Sweden", "+46", "🇸🇪", "Europe", listOf("Stockholm County", "Västra Götaland")),
        OrynCountry("CHE", "Switzerland", "+41", "🇨🇭", "Europe", listOf("Zurich", "Geneva")),
        OrynCountry("SYR", "Syria", "+963", "🇸🇾", "Middle East", listOf("Damascus Governorate", "Rif Dimashq", "Aleppo Governorate", "Homs Governorate", "Latakia Governorate"), "سوريا"),
        OrynCountry("TWN", "Taiwan", "+886", "🇹🇼", "East Asia"),
        OrynCountry("TJK", "Tajikistan", "+992", "🇹🇯", "Central Asia"),
        OrynCountry("TZA", "Tanzania", "+255", "🇹🇿", "East Africa"),
        OrynCountry("THA", "Thailand", "+66", "🇹🇭", "Southeast Asia"),
        OrynCountry("TLS", "Timor-Leste", "+670", "🇹🇱", "Southeast Asia"),
        OrynCountry("TGO", "Togo", "+228", "🇹🇬", "West Africa"),
        OrynCountry("TON", "Tonga", "+676", "🇹🇴", "Oceania"),
        OrynCountry("TTO", "Trinidad and Tobago", "+1-868", "🇹🇹", "Caribbean"),
        OrynCountry("TUN", "Tunisia", "+216", "🇹🇳", "North Africa", listOf("Tunis Governorate", "Sousse Governorate"), "تونس"),
        OrynCountry("TUR", "Turkey", "+90", "🇹🇷", "Eurasia", listOf("Istanbul Province", "Ankara Province", "Izmir Province"), "تركيا"),
        OrynCountry("TKM", "Turkmenistan", "+993", "🇹🇲", "Central Asia"),
        OrynCountry("TUV", "Tuvalu", "+688", "🇹🇻", "Oceania"),
        OrynCountry("UGA", "Uganda", "+256", "🇺🇬", "East Africa"),
        OrynCountry("UKR", "Ukraine", "+380", "🇺🇦", "Europe"),
        OrynCountry("ARE", "United Arab Emirates", "+971", "🇦🇪", "Middle East", listOf("Dubai", "Abu Dhabi", "Sharjah", "Ajman"), "الإمارات"),
        OrynCountry("GBR", "United Kingdom", "+44", "🇬🇧", "Europe", listOf("London & South East", "Scotland", "Midlands", "North West"), "المملكة المتحدة"),
        OrynCountry("USA", "United States", "+1", "🇺🇸", "North America", listOf("New York", "California", "Illinois", "Texas", "Massachusetts"), "الولايات المتحدة"),
        OrynCountry("URY", "Uruguay", "+598", "🇺🇾", "South America"),
        OrynCountry("UZB", "Uzbekistan", "+998", "🇺🇿", "Central Asia"),
        OrynCountry("VUT", "Vanuatu", "+678", "🇻🇺", "Oceania"),
        OrynCountry("VAT", "Vatican City", "+379", "🇻🇦", "Europe"),
        OrynCountry("VEN", "Venezuela", "+58", "🇻🇪", "South America"),
        OrynCountry("VNM", "Vietnam", "+84", "🇻🇳", "Southeast Asia"),
        OrynCountry("YEM", "Yemen", "+967", "🇾🇪", "Middle East", arabicName = "اليمن"),
        OrynCountry("ZMB", "Zambia", "+260", "🇿🇲", "Southern Africa"),
        OrynCountry("ZWE", "Zimbabwe", "+263", "🇿🇼", "Southern Africa")
    )

    private val detailedStructures: Map<String, CountryGeoStructure> = mapOf(
        "EGY" to CountryGeoStructure(
            countryIso3 = "EGY",
            divisionLabelEn = "Governorate",
            divisionLabelAr = "المحافظة",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "Cairo Governorate",
                    cities = listOf(
                        AdminCityEntry("Cairo", listOf("Nasr City", "Maadi", "Zamalek", "Heliopolis", "New Cairo", "Mohandessin (East)")),
                        AdminCityEntry("New Administrative Capital", listOf("R3 District", "R7 District"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Giza Governorate",
                    cities = listOf(
                        AdminCityEntry("Giza", listOf("Dokki", "Mohandessin", "Agouza", "Haram")),
                        AdminCityEntry("6th of October", listOf("Central Axis", "Al Motamayez")),
                        AdminCityEntry("Sheikh Zayed", listOf("Beverly Hills", "Al Rabwa"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Alexandria Governorate",
                    cities = listOf(
                        AdminCityEntry("Alexandria", listOf("Smouha", "Gleem", "Roushdy", "Miami", "San Stefano"))
                    )
                )
            )
        ),
        "SAU" to CountryGeoStructure(
            countryIso3 = "SAU",
            divisionLabelEn = "Province",
            divisionLabelAr = "المنطقة",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "Riyadh Province",
                    cities = listOf(
                        AdminCityEntry("Riyadh", listOf("Al Olaya", "Al Malqa", "Al Nakheel", "Hittin", "Al Yasmin"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Makkah Province",
                    cities = listOf(
                        AdminCityEntry("Jeddah", listOf("Al Rawdah", "Al Shati", "Al Hamra", "Obhur")),
                        AdminCityEntry("Makkah", listOf("Al Aziziyah", "Al Shawqiyyah"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Eastern Province",
                    cities = listOf(
                        AdminCityEntry("Al Khobar", listOf("Al Corniche", "Al Aqrabiyah", "Al Raka")),
                        AdminCityEntry("Dammam", listOf("Al Faisaliyah", "Al Shati"))
                    )
                )
            )
        ),
        "ARE" to CountryGeoStructure(
            countryIso3 = "ARE",
            divisionLabelEn = "Emirate",
            divisionLabelAr = "الإمارة",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "Dubai",
                    cities = listOf(
                        AdminCityEntry("Dubai", listOf("Downtown Dubai", "Jumeirah", "Dubai Marina", "Mirdif", "DIFC", "Al Barsha"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Abu Dhabi",
                    cities = listOf(
                        AdminCityEntry("Abu Dhabi", listOf("Al Khalidiyah", "Al Reem Island", "Khalifa City", "Al Bateen")),
                        AdminCityEntry("Al Ain", listOf("Al Jimi", "Al Muwaiji"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Sharjah",
                    cities = listOf(
                        AdminCityEntry("Sharjah", listOf("Al Majaz", "Al Nahda", "Muwaileh"))
                    )
                )
            )
        ),
        "SYR" to CountryGeoStructure(
            countryIso3 = "SYR",
            divisionLabelEn = "Governorate",
            divisionLabelAr = "المحافظة",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "Damascus Governorate",
                    cities = listOf(
                        AdminCityEntry("Damascus", listOf("Al Malki", "Mazzeh", "Abu Rummaneh", "Al Muhajirin", "Baramkeh"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Aleppo Governorate",
                    cities = listOf(
                        AdminCityEntry("Aleppo", listOf("Al Aziziyah", "New Aleppo", "Al Shahbaa", "Al Jamiliyah"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Homs Governorate",
                    cities = listOf(
                        AdminCityEntry("Homs", listOf("Al Waer", "Al Ghouta", "Inshaat"))
                    )
                )
            )
        ),
        "MAR" to CountryGeoStructure(
            countryIso3 = "MAR",
            divisionLabelEn = "Region",
            divisionLabelAr = "الجهة",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "Casablanca-Settat",
                    cities = listOf(
                        AdminCityEntry("Casablanca", listOf("Maarif", "Anfa", "Gauthier", "Ain Diab"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Rabat-Salé-Kénitra",
                    cities = listOf(
                        AdminCityEntry("Rabat", listOf("Agdal", "Hay Riad", "Hassan", "Souissi"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Marrakech-Safi",
                    cities = listOf(
                        AdminCityEntry("Marrakech", listOf("Gueliz", "Hivernage", "Palmeraie"))
                    )
                )
            )
        ),
        "JOR" to CountryGeoStructure(
            countryIso3 = "JOR",
            divisionLabelEn = "Governorate",
            divisionLabelAr = "المحافظة",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "Amman Governorate",
                    cities = listOf(
                        AdminCityEntry("Amman", listOf("Abdoun", "Sweifieh", "Dabouq", "Jabal Amman", "Shmeisani"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Irbid Governorate",
                    cities = listOf(
                        AdminCityEntry("Irbid", listOf("University District", "Al Husn"))
                    )
                )
            )
        ),
        "LBN" to CountryGeoStructure(
            countryIso3 = "LBN",
            divisionLabelEn = "Governorate",
            divisionLabelAr = "المحافظة",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "Beirut Governorate",
                    cities = listOf(
                        AdminCityEntry("Beirut", listOf("Hamra", "Achrafieh", "Verdun", "Ras Beirut"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Mount Lebanon Governorate",
                    cities = listOf(
                        AdminCityEntry("Baabda", listOf("Hazmieh", "Yarzeh")),
                        AdminCityEntry("Jounieh", listOf("Kaslik", "Sarba"))
                    )
                )
            )
        ),
        "GBR" to CountryGeoStructure(
            countryIso3 = "GBR",
            divisionLabelEn = "Region / Nation",
            divisionLabelAr = "الإقليم",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "London & South East",
                    cities = listOf(
                        AdminCityEntry("London", listOf("Marylebone", "Kensington", "Clerkenwell", "Notting Hill", "Kew Gardens", "Shoreditch", "Greenwich")),
                        AdminCityEntry("Oxford", listOf("Jericho", "Summertown")),
                        AdminCityEntry("Cambridge", listOf("Newnham", "Chesterton"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Midlands",
                    cities = listOf(AdminCityEntry("Birmingham", listOf("Edgbaston", "Moseley")))
                ),
                AdminDivisionEntry(
                    name = "Scotland",
                    cities = listOf(AdminCityEntry("Edinburgh", listOf("New Town", "Stockbridge")))
                )
            )
        ),
        "USA" to CountryGeoStructure(
            countryIso3 = "USA",
            divisionLabelEn = "State",
            divisionLabelAr = "الولاية",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "New York",
                    cities = listOf(AdminCityEntry("New York City", listOf("Manhattan", "Brooklyn", "Queens")))
                ),
                AdminDivisionEntry(
                    name = "California",
                    cities = listOf(
                        AdminCityEntry("Los Angeles", listOf("Westwood", "Pasadena", "Santa Monica")),
                        AdminCityEntry("San Francisco", listOf("Pacific Heights", "Mission"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Texas",
                    cities = listOf(
                        AdminCityEntry("Dallas", listOf("Plano", "Uptown")),
                        AdminCityEntry("Houston", listOf("Sugar Land", "Museum District"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Illinois",
                    cities = listOf(AdminCityEntry("Chicago", listOf("Lincoln Park", "Loop", "Oak Brook")))
                )
            )
        ),
        "CAN" to CountryGeoStructure(
            countryIso3 = "CAN",
            divisionLabelEn = "Province",
            divisionLabelAr = "المقاطعة",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "Ontario",
                    cities = listOf(
                        AdminCityEntry("Toronto", listOf("Downtown", "North York")),
                        AdminCityEntry("Mississauga", listOf("Erin Mills", "Port Credit")),
                        AdminCityEntry("Ottawa", listOf("The Glebe", "Kanata"))
                    )
                ),
                AdminDivisionEntry(
                    name = "Quebec",
                    cities = listOf(AdminCityEntry("Montreal", listOf("Westmount", "Plateau-Mont-Royal")))
                ),
                AdminDivisionEntry(
                    name = "British Columbia",
                    cities = listOf(AdminCityEntry("Vancouver", listOf("Kitsilano", "Yaletown")))
                )
            )
        ),
        "TUR" to CountryGeoStructure(
            countryIso3 = "TUR",
            divisionLabelEn = "Province",
            divisionLabelAr = "الولاية",
            divisions = listOf(
                AdminDivisionEntry(
                    name = "Istanbul Province",
                    cities = listOf(AdminCityEntry("Istanbul", listOf("Beşiktaş", "Üsküdar", "Kadıköy", "Başakşehir")))
                ),
                AdminDivisionEntry(
                    name = "Ankara Province",
                    cities = listOf(AdminCityEntry("Ankara", listOf("Çankaya", "Yenimahalle")))
                )
            )
        )
    )

    val allRegions: List<String> by lazy {
        allCountries.map { it.region }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val popularCountries: List<OrynCountry>
        get() = listOf("EGY", "SAU", "ARE", "SYR", "MAR", "JOR", "GBR", "USA", "CAN", "TUR")
            .mapNotNull { code -> allCountries.firstOrNull { it.iso3 == code } }

    fun countriesInRegion(region: String): List<OrynCountry> {
        val clean = region.trim()
        if (clean.isEmpty()) return allCountries
        return allCountries.filter { it.region.equals(clean, ignoreCase = true) }
    }

    fun divisionLabelForCountry(iso3OrName: String): String {
        val iso = findByIsoOrName(iso3OrName)?.iso3 ?: iso3OrName.uppercase()
        return detailedStructures[iso]?.divisionLabelEn ?: "State / Province / Governorate"
    }

    fun adminDivisionsForCountry(iso3OrName: String): List<String> {
        val country = findByIsoOrName(iso3OrName) ?: return emptyList()
        val detailed = detailedStructures[country.iso3]
        return detailed?.divisions?.map { it.name } ?: country.subregions
    }

    fun citiesFor(iso3OrName: String, adminDivision: String): List<String> {
        val country = findByIsoOrName(iso3OrName) ?: return emptyList()
        val detailed = detailedStructures[country.iso3]
        if (detailed != null) {
            if (adminDivision.isNotBlank()) {
                val div = detailed.divisions.firstOrNull { it.name.equals(adminDivision.trim(), ignoreCase = true) }
                if (div != null) return div.cities.map { it.name }
            }
            return detailed.divisions.flatMap { it.cities }.map { it.name }.distinct()
        }
        return if (adminDivision.isNotBlank()) listOf(adminDivision) else country.subregions
    }

    fun districtsFor(iso3OrName: String, adminDivision: String, city: String): List<String> {
        val country = findByIsoOrName(iso3OrName) ?: return emptyList()
        val detailed = detailedStructures[country.iso3] ?: return emptyList()
        val matchingCities = detailed.divisions
            .filter { adminDivision.isBlank() || it.name.equals(adminDivision.trim(), ignoreCase = true) }
            .flatMap { it.cities }
            .filter { city.isBlank() || it.name.equals(city.trim(), ignoreCase = true) }
        return matchingCities.flatMap { it.districts }.distinct()
    }

    fun findByIsoOrName(query: String): OrynCountry? {
        val clean = query.trim()
        if (clean.isEmpty()) return null
        return allCountries.firstOrNull {
            it.iso3.equals(clean, ignoreCase = true) ||
                it.name.equals(clean, ignoreCase = true) ||
                (it.arabicName.isNotBlank() && it.arabicName == clean)
        }
    }

    fun search(query: String): List<OrynCountry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allCountries
        return allCountries.filter {
            it.name.lowercase().contains(q) ||
                it.iso3.lowercase().contains(q) ||
                it.dialCode.lowercase().contains(q) ||
                it.region.lowercase().contains(q) ||
                it.arabicName.contains(q)
        }
    }
}
