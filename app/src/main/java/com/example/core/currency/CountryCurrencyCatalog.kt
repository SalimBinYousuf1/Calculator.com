package com.example.core.currency

enum class WorldRegion(val label: String) {
    ALL("All"),
    AMERICAS("Americas"),
    EUROPE("Europe"),
    ASIA("Asia"),
    MIDDLE_EAST("Middle East"),
    AFRICA("Africa"),
    OCEANIA("Oceania")
}

data class CurrencyMetadata(
    val code: String,
    val name: String,
    val countries: String,
    val region: WorldRegion
)

object CountryCurrencyCatalog {
    val entries: List<CurrencyMetadata> = listOf(
        // Major & Europe
        CurrencyMetadata("EUR", "Euro", "Eurozone (Austria, Belgium, Croatia, Cyprus, Estonia, Finland, France, Germany, Greece, Ireland, Italy, Latvia, Lithuania, Luxembourg, Malta, Netherlands, Portugal, Slovakia, Slovenia, Spain, Andorra, Monaco, San Marino, Vatican City, Montenegro)", WorldRegion.EUROPE),
        CurrencyMetadata("GBP", "British Pound", "United Kingdom, Jersey, Guernsey, Isle of Man", WorldRegion.EUROPE),
        CurrencyMetadata("CHF", "Swiss Franc", "Switzerland, Liechtenstein", WorldRegion.EUROPE),
        CurrencyMetadata("SEK", "Swedish Krona", "Sweden", WorldRegion.EUROPE),
        CurrencyMetadata("NOK", "Norwegian Krone", "Norway", WorldRegion.EUROPE),
        CurrencyMetadata("DKK", "Danish Krone", "Denmark, Greenland, Faroe Islands", WorldRegion.EUROPE),
        CurrencyMetadata("ISK", "Icelandic Króna", "Iceland", WorldRegion.EUROPE),
        CurrencyMetadata("PLN", "Polish Zloty", "Poland", WorldRegion.EUROPE),
        CurrencyMetadata("CZK", "Czech Koruna", "Czechia (Czech Republic)", WorldRegion.EUROPE),
        CurrencyMetadata("HUF", "Hungarian Forint", "Hungary", WorldRegion.EUROPE),
        CurrencyMetadata("RON", "Romanian Leu", "Romania", WorldRegion.EUROPE),
        CurrencyMetadata("BGN", "Bulgarian Lev", "Bulgaria", WorldRegion.EUROPE),
        CurrencyMetadata("RSD", "Serbian Dinar", "Serbia", WorldRegion.EUROPE),
        CurrencyMetadata("BAM", "Bosnia-Herzegovina Mark", "Bosnia and Herzegovina", WorldRegion.EUROPE),
        CurrencyMetadata("ALL", "Albanian Lek", "Albania", WorldRegion.EUROPE),
        CurrencyMetadata("MKD", "Macedonian Denar", "North Macedonia", WorldRegion.EUROPE),
        CurrencyMetadata("MDL", "Moldovan Leu", "Moldova", WorldRegion.EUROPE),
        CurrencyMetadata("UAH", "Ukrainian Hryvnia", "Ukraine", WorldRegion.EUROPE),
        CurrencyMetadata("BYN", "Belarusian Ruble", "Belarus", WorldRegion.EUROPE),
        CurrencyMetadata("RUB", "Russian Ruble", "Russia", WorldRegion.EUROPE),
        CurrencyMetadata("GEL", "Georgian Lari", "Georgia", WorldRegion.EUROPE),
        CurrencyMetadata("AMD", "Armenian Dram", "Armenia", WorldRegion.EUROPE),
        CurrencyMetadata("AZN", "Azerbaijani Manat", "Azerbaijan", WorldRegion.EUROPE),
        CurrencyMetadata("TRY", "Turkish Lira", "Turkey", WorldRegion.EUROPE),
        CurrencyMetadata("GIP", "Gibraltar Pound", "Gibraltar", WorldRegion.EUROPE),

        // Americas
        CurrencyMetadata("USD", "US Dollar", "United States, Ecuador, El Salvador, Panama, Puerto Rico, Timor-Leste, Marshall Islands, Micronesia, Palau", WorldRegion.AMERICAS),
        CurrencyMetadata("CAD", "Canadian Dollar", "Canada", WorldRegion.AMERICAS),
        CurrencyMetadata("MXN", "Mexican Peso", "Mexico", WorldRegion.AMERICAS),
        CurrencyMetadata("BRL", "Brazilian Real", "Brazil", WorldRegion.AMERICAS),
        CurrencyMetadata("ARS", "Argentine Peso", "Argentina", WorldRegion.AMERICAS),
        CurrencyMetadata("CLP", "Chilean Peso", "Chile", WorldRegion.AMERICAS),
        CurrencyMetadata("COP", "Colombian Peso", "Colombia", WorldRegion.AMERICAS),
        CurrencyMetadata("PEN", "Peruvian Sol", "Peru", WorldRegion.AMERICAS),
        CurrencyMetadata("UYU", "Uruguayan Peso", "Uruguay", WorldRegion.AMERICAS),
        CurrencyMetadata("PYG", "Paraguayan Guaraní", "Paraguay", WorldRegion.AMERICAS),
        CurrencyMetadata("BOB", "Bolivian Boliviano", "Bolivia", WorldRegion.AMERICAS),
        CurrencyMetadata("VES", "Venezuelan Bolívar", "Venezuela", WorldRegion.AMERICAS),
        CurrencyMetadata("CRC", "Costa Rican Colón", "Costa Rica", WorldRegion.AMERICAS),
        CurrencyMetadata("GTQ", "Guatemalan Quetzal", "Guatemala", WorldRegion.AMERICAS),
        CurrencyMetadata("HNL", "Honduran Lempira", "Honduras", WorldRegion.AMERICAS),
        CurrencyMetadata("NIO", "Nicaraguan Córdoba", "Nicaragua", WorldRegion.AMERICAS),
        CurrencyMetadata("PAB", "Panamanian Balboa", "Panama", WorldRegion.AMERICAS),
        CurrencyMetadata("DOP", "Dominican Peso", "Dominican Republic", WorldRegion.AMERICAS),
        CurrencyMetadata("CUP", "Cuban Peso", "Cuba", WorldRegion.AMERICAS),
        CurrencyMetadata("HTG", "Haitian Gourde", "Haiti", WorldRegion.AMERICAS),
        CurrencyMetadata("JMD", "Jamaican Dollar", "Jamaica", WorldRegion.AMERICAS),
        CurrencyMetadata("TTD", "Trinidad & Tobago Dollar", "Trinidad and Tobago", WorldRegion.AMERICAS),
        CurrencyMetadata("BBD", "Barbadian Dollar", "Barbados", WorldRegion.AMERICAS),
        CurrencyMetadata("BSD", "Bahamian Dollar", "Bahamas", WorldRegion.AMERICAS),
        CurrencyMetadata("BZD", "Belize Dollar", "Belize", WorldRegion.AMERICAS),
        CurrencyMetadata("GYD", "Guyanese Dollar", "Guyana", WorldRegion.AMERICAS),
        CurrencyMetadata("SRD", "Surinamese Dollar", "Suriname", WorldRegion.AMERICAS),
        CurrencyMetadata("XCD", "East Caribbean Dollar", "Antigua and Barbuda, Dominica, Grenada, Saint Kitts and Nevis, Saint Lucia, Saint Vincent and the Grenadines", WorldRegion.AMERICAS),
        CurrencyMetadata("AWG", "Aruban Florin", "Aruba", WorldRegion.AMERICAS),
        CurrencyMetadata("ANG", "Caribbean Guilder", "Curaçao, Sint Maarten", WorldRegion.AMERICAS),
        CurrencyMetadata("KYD", "Cayman Islands Dollar", "Cayman Islands", WorldRegion.AMERICAS),
        CurrencyMetadata("BMD", "Bermudian Dollar", "Bermuda", WorldRegion.AMERICAS),
        CurrencyMetadata("FKP", "Falkland Islands Pound", "Falkland Islands", WorldRegion.AMERICAS),

        // Asia
        CurrencyMetadata("INR", "Indian Rupee", "India", WorldRegion.ASIA),
        CurrencyMetadata("CNY", "Chinese Yuan", "China", WorldRegion.ASIA),
        CurrencyMetadata("JPY", "Japanese Yen", "Japan", WorldRegion.ASIA),
        CurrencyMetadata("KRW", "South Korean Won", "South Korea", WorldRegion.ASIA),
        CurrencyMetadata("KPW", "North Korean Won", "North Korea", WorldRegion.ASIA),
        CurrencyMetadata("SGD", "Singapore Dollar", "Singapore", WorldRegion.ASIA),
        CurrencyMetadata("HKD", "Hong Kong Dollar", "Hong Kong", WorldRegion.ASIA),
        CurrencyMetadata("TWD", "New Taiwan Dollar", "Taiwan", WorldRegion.ASIA),
        CurrencyMetadata("MOP", "Macanese Pataca", "Macau", WorldRegion.ASIA),
        CurrencyMetadata("IDR", "Indonesian Rupiah", "Indonesia", WorldRegion.ASIA),
        CurrencyMetadata("MYR", "Malaysian Ringgit", "Malaysia", WorldRegion.ASIA),
        CurrencyMetadata("THB", "Thai Baht", "Thailand", WorldRegion.ASIA),
        CurrencyMetadata("PHP", "Philippine Peso", "Philippines", WorldRegion.ASIA),
        CurrencyMetadata("VND", "Vietnamese Dong", "Vietnam", WorldRegion.ASIA),
        CurrencyMetadata("PKR", "Pakistani Rupee", "Pakistan", WorldRegion.ASIA),
        CurrencyMetadata("BDT", "Bangladeshi Taka", "Bangladesh", WorldRegion.ASIA),
        CurrencyMetadata("LKR", "Sri Lankan Rupee", "Sri Lanka", WorldRegion.ASIA),
        CurrencyMetadata("NPR", "Nepalese Rupee", "Nepal", WorldRegion.ASIA),
        CurrencyMetadata("BTN", "Bhutanese Ngultrum", "Bhutan", WorldRegion.ASIA),
        CurrencyMetadata("MVR", "Maldivian Rufiyaa", "Maldives", WorldRegion.ASIA),
        CurrencyMetadata("AFN", "Afghan Afghani", "Afghanistan", WorldRegion.ASIA),
        CurrencyMetadata("MMK", "Myanmar Kyat", "Myanmar", WorldRegion.ASIA),
        CurrencyMetadata("KHR", "Cambodian Riel", "Cambodia", WorldRegion.ASIA),
        CurrencyMetadata("LAK", "Lao Kip", "Laos", WorldRegion.ASIA),
        CurrencyMetadata("BND", "Brunei Dollar", "Brunei", WorldRegion.ASIA),
        CurrencyMetadata("MNT", "Mongolian Tögrög", "Mongolia", WorldRegion.ASIA),
        CurrencyMetadata("KZT", "Kazakhstani Tenge", "Kazakhstan", WorldRegion.ASIA),
        CurrencyMetadata("UZS", "Uzbekistani Som", "Uzbekistan", WorldRegion.ASIA),
        CurrencyMetadata("KGS", "Kyrgyzstani Som", "Kyrgyzstan", WorldRegion.ASIA),
        CurrencyMetadata("TJS", "Tajikistani Somoni", "Tajikistan", WorldRegion.ASIA),
        CurrencyMetadata("TMT", "Turkmenistani Manat", "Turkmenistan", WorldRegion.ASIA),

        // Middle East
        CurrencyMetadata("AED", "UAE Dirham", "United Arab Emirates", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("SAR", "Saudi Riyal", "Saudi Arabia", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("QAR", "Qatari Riyal", "Qatar", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("KWD", "Kuwaiti Dinar", "Kuwait", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("BHD", "Bahraini Dinar", "Bahrain", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("OMR", "Omani Rial", "Oman", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("JOD", "Jordanian Dinar", "Jordan", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("ILS", "Israeli Shekel", "Israel, Palestine", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("IQD", "Iraqi Dinar", "Iraq", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("IRR", "Iranian Rial", "Iran", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("LBP", "Lebanese Pound", "Lebanon", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("SYP", "Syrian Pound", "Syria", WorldRegion.MIDDLE_EAST),
        CurrencyMetadata("YER", "Yemeni Rial", "Yemen", WorldRegion.MIDDLE_EAST),

        // Africa
        CurrencyMetadata("ZAR", "South African Rand", "South Africa", WorldRegion.AFRICA),
        CurrencyMetadata("EGP", "Egyptian Pound", "Egypt", WorldRegion.AFRICA),
        CurrencyMetadata("NGN", "Nigerian Naira", "Nigeria", WorldRegion.AFRICA),
        CurrencyMetadata("KES", "Kenyan Shilling", "Kenya", WorldRegion.AFRICA),
        CurrencyMetadata("GHS", "Ghanaian Cedi", "Ghana", WorldRegion.AFRICA),
        CurrencyMetadata("MAD", "Moroccan Dirham", "Morocco", WorldRegion.AFRICA),
        CurrencyMetadata("DZD", "Algerian Dinar", "Algeria", WorldRegion.AFRICA),
        CurrencyMetadata("TND", "Tunisian Dinar", "Tunisia", WorldRegion.AFRICA),
        CurrencyMetadata("LYD", "Libyan Dinar", "Libya", WorldRegion.AFRICA),
        CurrencyMetadata("ETB", "Ethiopian Birr", "Ethiopia", WorldRegion.AFRICA),
        CurrencyMetadata("TZS", "Tanzanian Shilling", "Tanzania", WorldRegion.AFRICA),
        CurrencyMetadata("UGX", "Ugandan Shilling", "Uganda", WorldRegion.AFRICA),
        CurrencyMetadata("RWF", "Rwandan Franc", "Rwanda", WorldRegion.AFRICA),
        CurrencyMetadata("BIF", "Burundian Franc", "Burundi", WorldRegion.AFRICA),
        CurrencyMetadata("MUR", "Mauritian Rupee", "Mauritius", WorldRegion.AFRICA),
        CurrencyMetadata("SCR", "Seychellois Rupee", "Seychelles", WorldRegion.AFRICA),
        CurrencyMetadata("BWP", "Botswana Pula", "Botswana", WorldRegion.AFRICA),
        CurrencyMetadata("NAD", "Namibian Dollar", "Namibia", WorldRegion.AFRICA),
        CurrencyMetadata("ZMW", "Zambian Kwacha", "Zambia", WorldRegion.AFRICA),
        CurrencyMetadata("MWK", "Malawian Kwacha", "Malawi", WorldRegion.AFRICA),
        CurrencyMetadata("MZN", "Mozambican Metical", "Mozambique", WorldRegion.AFRICA),
        CurrencyMetadata("AOA", "Angolan Kwanza", "Angola", WorldRegion.AFRICA),
        CurrencyMetadata("CDF", "Congolese Franc", "DR Congo (Democratic Republic of the Congo)", WorldRegion.AFRICA),
        CurrencyMetadata("SDG", "Sudanese Pound", "Sudan", WorldRegion.AFRICA),
        CurrencyMetadata("SSP", "South Sudanese Pound", "South Sudan", WorldRegion.AFRICA),
        CurrencyMetadata("SOS", "Somali Shilling", "Somalia", WorldRegion.AFRICA),
        CurrencyMetadata("DJF", "Djiboutian Franc", "Djibouti", WorldRegion.AFRICA),
        CurrencyMetadata("ERN", "Eritrean Nakfa", "Eritrea", WorldRegion.AFRICA),
        CurrencyMetadata("GMD", "Gambian Dalasi", "Gambia", WorldRegion.AFRICA),
        CurrencyMetadata("GNF", "Guinean Franc", "Guinea", WorldRegion.AFRICA),
        CurrencyMetadata("SLE", "Sierra Leonean Leone", "Sierra Leone", WorldRegion.AFRICA),
        CurrencyMetadata("LRD", "Liberian Dollar", "Liberia", WorldRegion.AFRICA),
        CurrencyMetadata("MRU", "Mauritanian Ouguiya", "Mauritania", WorldRegion.AFRICA),
        CurrencyMetadata("CVE", "Cape Verdean Escudo", "Cabo Verde (Cape Verde)", WorldRegion.AFRICA),
        CurrencyMetadata("STN", "São Tomé Dobra", "São Tomé and Príncipe", WorldRegion.AFRICA),
        CurrencyMetadata("MGA", "Malagasy Ariary", "Madagascar", WorldRegion.AFRICA),
        CurrencyMetadata("KMF", "Comorian Franc", "Comoros", WorldRegion.AFRICA),
        CurrencyMetadata("SZL", "Swazi Lilangeni", "Eswatini", WorldRegion.AFRICA),
        CurrencyMetadata("LSL", "Lesotho Loti", "Lesotho", WorldRegion.AFRICA),
        CurrencyMetadata("ZWG", "Zimbabwe Gold", "Zimbabwe", WorldRegion.AFRICA),
        CurrencyMetadata("XOF", "West African CFA Franc", "Benin, Burkina Faso, Côte d'Ivoire, Guinea-Bissau, Mali, Niger, Senegal, Togo", WorldRegion.AFRICA),
        CurrencyMetadata("XAF", "Central African CFA Franc", "Cameroon, Central African Republic, Chad, Republic of the Congo, Equatorial Guinea, Gabon", WorldRegion.AFRICA),

        // Oceania
        CurrencyMetadata("AUD", "Australian Dollar", "Australia, Kiribati, Nauru, Tuvalu", WorldRegion.OCEANIA),
        CurrencyMetadata("NZD", "New Zealand Dollar", "New Zealand, Cook Islands, Niue", WorldRegion.OCEANIA),
        CurrencyMetadata("FJD", "Fijian Dollar", "Fiji", WorldRegion.OCEANIA),
        CurrencyMetadata("PGK", "Papua New Guinean Kina", "Papua New Guinea", WorldRegion.OCEANIA),
        CurrencyMetadata("WST", "Samoan Tālā", "Samoa", WorldRegion.OCEANIA),
        CurrencyMetadata("TOP", "Tongan Paʻanga", "Tonga", WorldRegion.OCEANIA),
        CurrencyMetadata("VUV", "Vanuatu Vatu", "Vanuatu", WorldRegion.OCEANIA),
        CurrencyMetadata("SBD", "Solomon Islands Dollar", "Solomon Islands", WorldRegion.OCEANIA),
        CurrencyMetadata("XPF", "CFP Franc", "French Polynesia, New Caledonia, Wallis and Futuna", WorldRegion.OCEANIA)
    )

    private val byCode: Map<String, CurrencyMetadata> = entries.associateBy { it.code }

    fun find(code: String): CurrencyMetadata? = byCode[code.uppercase()]

    fun countriesFor(code: String): String = byCode[code.uppercase()]?.countries ?: ""

    fun regionFor(code: String): WorldRegion = byCode[code.uppercase()]?.region ?: WorldRegion.ALL

    fun nameFor(code: String): String? = byCode[code.uppercase()]?.name

    fun matches(info: CurrencyInfo, query: String, region: WorldRegion = WorldRegion.ALL): Boolean {
        val meta = byCode[info.code.uppercase()]
        if (region != WorldRegion.ALL && meta?.region != region) return false
        if (query.isBlank()) return true
        return info.code.contains(query, ignoreCase = true) ||
            info.name.contains(query, ignoreCase = true) ||
            (meta?.countries?.contains(query, ignoreCase = true) == true)
    }
}
