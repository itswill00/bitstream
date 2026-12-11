package com.bitstream.app.ui.i18n

/**
 * Maps a language tag (ISO 639-1 like "en" or ISO 639-2 like "eng", optionally
 * with a region such as "pt-BR") to a flag emoji, so pickers can show a flag
 * instead of a bare "EN" / "ID" alias.
 *
 * The country is the language's CLDR default region when the tag carries none,
 * so the flag is stable for a given language. Unknown languages return null and
 * callers fall back to the short code.
 */
private val LANGUAGE_REGIONS: Map<String, String> = buildMap {
    // ISO 639-1
    put("af", "ZA"); put("am", "ET"); put("ar", "SA"); put("az", "AZ")
    put("be", "BY"); put("bg", "BG"); put("bn", "BD"); put("bs", "BA")
    put("ca", "ES"); put("cs", "CZ"); put("cy", "GB"); put("da", "DK")
    put("de", "DE"); put("el", "GR"); put("en", "US"); put("es", "ES")
    put("et", "EE"); put("eu", "ES"); put("fa", "IR"); put("fi", "FI")
    put("fr", "FR"); put("ga", "IE"); put("gl", "ES"); put("gu", "IN")
    put("he", "IL"); put("hi", "IN"); put("hr", "HR"); put("hu", "HU")
    put("hy", "AM"); put("id", "ID"); put("is", "IS"); put("it", "IT")
    put("ja", "JP"); put("ka", "GE"); put("kk", "KZ"); put("km", "KH")
    put("kn", "IN"); put("ko", "KR"); put("ky", "KG"); put("lo", "LA")
    put("lt", "LT"); put("lv", "LV"); put("mk", "MK"); put("ml", "IN")
    put("mn", "MN"); put("mr", "IN"); put("ms", "MY"); put("mt", "MT")
    put("my", "MM"); put("nb", "NO"); put("ne", "NP"); put("nl", "NL")
    put("no", "NO"); put("pa", "IN"); put("pl", "PL"); put("ps", "AF")
    put("pt", "BR"); put("ro", "RO"); put("ru", "RU"); put("si", "LK")
    put("sk", "SK"); put("sl", "SI"); put("so", "SO"); put("sq", "AL")
    put("sr", "RS"); put("sv", "SE"); put("sw", "KE"); put("ta", "IN")
    put("te", "IN"); put("th", "TH"); put("tl", "PH"); put("tr", "TR")
    put("uk", "UA"); put("ur", "PK"); put("uz", "UZ"); put("vi", "VN")
    put("zh", "CN"); put("zu", "ZA")
    // Common ISO 639-2/B codes that media3 occasionally reports.
    put("eng", "US"); put("ind", "ID"); put("spa", "ES"); put("fra", "FR")
    put("fre", "FR"); put("deu", "DE"); put("ger", "DE"); put("por", "BR")
    put("ita", "IT"); put("jpn", "JP"); put("kor", "KR"); put("zho", "CN")
    put("chi", "CN"); put("rus", "RU"); put("ara", "SA"); put("tur", "TR")
    put("nld", "NL"); put("dut", "NL"); put("pol", "PL"); put("vie", "VN")
    put("tha", "TH"); put("hin", "IN"); put("msa", "MY"); put("may", "MY")
    put("fas", "IR"); put("per", "IR"); put("heb", "IL"); put("ukr", "UA")
    put("ell", "GR"); put("gre", "GR"); put("ces", "CZ"); put("cze", "CZ")
    put("swe", "SE"); put("dan", "DK"); put("nor", "NO"); put("fin", "FI")
    put("hun", "HU"); put("ron", "RO"); put("rum", "RO"); put("bul", "BG")
    put("hrv", "HR"); put("srp", "RS"); put("slk", "SK"); put("slo", "SK")
    put("slv", "SL"); put("lit", "LT"); put("lav", "LV"); put("est", "EE")
    put("cat", "ES"); put("glg", "ES"); put("eus", "ES"); put("baq", "ES")
    put("isl", "IS"); put("ice", "IS"); put("sqi", "AL"); put("mkd", "MK")
    put("mac", "MK"); put("kat", "GE"); put("geo", "GE"); put("hye", "AM")
    put("arm", "AM"); put("aze", "AZ"); put("kaz", "KZ"); put("uzb", "UZ")
    put("mon", "MN"); put("nep", "NP"); put("sin", "LK"); put("khm", "KH")
    put("lao", "LA"); put("mya", "MM"); put("bur", "MM"); put("mal", "IN")
    put("pan", "IN"); put("guj", "IN"); put("mar", "IN"); put("kan", "IN")
    put("tel", "IN"); put("tam", "IN"); put("ben", "BD"); put("urd", "PK")
    put("swa", "KE"); put("afr", "ZA"); put("zul", "ZA"); put("fil", "PH")
    put("tgl", "PH")
}

/** Emoji flag for [lang], or null when the language has no known flag. */
fun flagForLanguage(lang: String?): String? {
    val tag = lang?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val parts = tag.split('-', '_')
    val primary = parts[0].lowercase()
    // Honor an explicit region in the tag (pt-BR, en-GB) before the default.
    parts.getOrNull(1)?.takeIf { it.length == 2 }?.let { region ->
        regionToFlag(region)?.let { return it }
    }
    val country = LANGUAGE_REGIONS[primary] ?: return null
    return regionToFlag(country)
}

/** The two-letter code shown as a fallback when there is no flag. */
fun languageCodeLabel(lang: String?): String =
    lang?.trim()?.take(2)?.uppercase().orEmpty()

private fun regionToFlag(region: String): String? {
    val upper = region.uppercase()
    if (upper.length != 2) return null
    if (upper[0] !in 'A'..'Z' || upper[1] !in 'A'..'Z') return null
    val base = 0x1F1E6 // regional indicator symbol letter A
    val points = intArrayOf(base + (upper[0] - 'A'), base + (upper[1] - 'A'))
    return String(points, 0, points.size)
}
