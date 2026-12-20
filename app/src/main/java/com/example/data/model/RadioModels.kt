package com.example.data.model

import kotlin.math.abs

enum class NavTab(val label: String) {
    TUNER("Tuner"),
    LOCAL("Local"),
    WORLD("World"),
    AI_SCAN("AI Scan"),
    SAVED("Saved")
}

enum class WorldRegion(val label: String) {
    ALL("All"),
    AMERICAS("Americas"),
    EUROPE("Europe"),
    ASIA_PACIFIC("Asia-Pacific"),
    AFRICA("Africa"),
    MIDDLE_EAST("Middle East"),
    OCEANIA("Oceania")
}

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    MIN_15("15m", 15),
    MIN_30("30m", 30),
    MIN_60("60m", 60)
}

data class RadioStation(
    val stationUuid: String,
    val name: String,
    val streamUrl: String,
    val homepage: String = "",
    val favicon: String = "",
    val country: String = "",
    val countryCode: String = "",
    val state: String = "",
    val language: String = "",
    val tags: List<String> = emptyList(),
    val codec: String = "",
    val bitrate: Int = 0,
    val votes: Int = 0,
    val clickCount: Int = 0,
    val isHls: Boolean = false
) {
    /** Deterministic synthetic FM dial readout (87.5 - 107.9) for analog-digital tuning UX. */
    val dialFrequency: Float
        get() {
            val hash = abs(stationUuid.hashCode()) % 205
            return (875 + hash) / 10f
        }

    val dialLabel: String
        get() = String.format(java.util.Locale.US, "%.1f", dialFrequency)

    val flagEmoji: String
        get() = countryCodeToFlag(countryCode)

    val locationSubtitle: String
        get() = listOfNotNull(
            state.trim().takeIf { it.isNotEmpty() && !it.equals(country, ignoreCase = true) },
            country.trim().takeIf { it.isNotEmpty() }
        ).joinToString(" · ").ifEmpty { "Global Broadcast" }

    val techBadge: String
        get() {
            val cleanCodec = codec.trim().uppercase().takeIf { it.isNotEmpty() } ?: "LIVE"
            return if (bitrate > 0) "$cleanCodec · ${bitrate}k" else cleanCodec
        }

    val primaryTag: String
        get() = tags.firstOrNull()?.replaceFirstChar { it.uppercase() } ?: "Radio"

    val isHttps: Boolean
        get() = streamUrl.startsWith("https://", ignoreCase = true)
}

data class CountrySummary(
    val name: String,
    val isoCode: String,
    val stationCount: Int
) {
    val flagEmoji: String
        get() = countryCodeToFlag(isoCode)

    val region: WorldRegion
        get() = mapIsoToRegion(isoCode)
}

sealed interface PlaybackState {
    data object Idle : PlaybackState
    data object Buffering : PlaybackState
    data object Playing : PlaybackState
    data object Paused : PlaybackState
    data class Error(val message: String) : PlaybackState
}

sealed interface AiScanState {
    data object Idle : AiScanState
    data object Thinking : AiScanState
    data class Ready(
        val plan: AiScanPlan,
        val stations: List<RadioStation>,
        val userPrompt: String
    ) : AiScanState
    data class Error(val message: String) : AiScanState
}

data class AiScanPlan(
    val headline: String,
    val vibeSummary: String,
    val moodTag: String,
    val suggestedCountryCodes: List<String>,
    val suggestedTags: List<String>,
    val searchKeywords: List<String>
)

sealed interface AiBriefState {
    data object Idle : AiBriefState
    data object Loading : AiBriefState
    data class Streaming(val text: String) : AiBriefState
    data class Ready(val brief: AiStationBrief) : AiBriefState
    data class Error(val message: String) : AiBriefState
}

data class AiStationBrief(
    val stationUuid: String,
    val sceneTitle: String,
    val description: String,
    val bestTimeToListen: String,
    val soundProfile: List<String>,
    val nextScanPrompts: List<String>
)

fun countryCodeToFlag(isoCode: String): String {
    val code = isoCode.trim().uppercase()
    if (code.length != 2 || code.any { it !in 'A'..'Z' }) return "\uD83C\uDF10"
    val first = Character.codePointAt(code, 0) - 0x41 + 0x1F1E6
    val second = Character.codePointAt(code, 1) - 0x41 + 0x1F1E6
    return String(Character.toChars(first)) + String(Character.toChars(second))
}

fun mapIsoToRegion(isoCode: String): WorldRegion {
    return when (isoCode.trim().uppercase()) {
        "US", "CA", "MX", "BR", "AR", "CL", "CO", "PE", "UY", "EC", "VE", "CU", "JM", "PR", "DO", "GT", "CR", "PA", "BO", "PY", "HN", "SV", "NI", "TT", "BS" -> WorldRegion.AMERICAS
        "GB", "FR", "DE", "IT", "ES", "PT", "NL", "BE", "CH", "AT", "SE", "NO", "DK", "FI", "IS", "IE", "PL", "CZ", "SK", "HU", "RO", "BG", "GR", "HR", "RS", "UA", "SI", "EE", "LV", "LT", "LU", "MT", "CY", "BY", "MD", "AL", "BA", "MK", "ME", "RU" -> WorldRegion.EUROPE
        "JP", "KR", "CN", "TW", "HK", "SG", "IN", "TH", "VN", "MY", "ID", "PH", "PK", "BD", "LK", "NP", "MM", "KH", "MN", "KZ", "UZ" -> WorldRegion.ASIA_PACIFIC
        "ZA", "NG", "KE", "GH", "EG", "MA", "DZ", "TN", "ET", "TZ", "UG", "SN", "CI", "CM", "ZW", "ZM", "RW", "AO", "MZ", "BW", "NA", "SD", "MU", "MG" -> WorldRegion.AFRICA
        "AE", "SA", "IL", "TR", "QA", "KW", "BH", "OM", "JO", "LB", "IQ", "IR", "GE", "AM", "AZ" -> WorldRegion.MIDDLE_EAST
        "AU", "NZ", "FJ", "PG", "WS", "GU", "PF", "NC" -> WorldRegion.OCEANIA
        else -> WorldRegion.ALL
    }
}
