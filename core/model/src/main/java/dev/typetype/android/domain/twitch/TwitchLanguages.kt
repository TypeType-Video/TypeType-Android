package dev.typetype.android.domain.twitch

import kotlinx.coroutines.flow.Flow

val TWITCH_LANGUAGES: List<String> = listOf(
    "AR", "ASL", "BG", "CA", "CS", "DA", "DE", "EL", "EN", "ES", "FI", "FR", "HI", "HU", "ID", "IT", "JA", "KO",
    "MS", "NL", "NO", "PL", "PT", "RO", "RU", "SK", "SV", "TH", "TL", "TR", "UK", "VI", "ZH", "ZH_HK", "OTHER",
)

const val TWITCH_LANGUAGE_OTHER = "OTHER"

fun sanitizeTwitchLanguages(codes: Collection<String>): List<String> = TWITCH_LANGUAGES.filter { it in codes }

/** The Twitch codes of the languages a device speaks ("fr-FR", "zh-HK"): what a first visit lists before any choice. */
fun twitchLanguagesOf(languageTags: List<String>): List<String> = sanitizeTwitchLanguages(
    languageTags.map { tag ->
        val parts = tag.uppercase().split('-', '_')
        when (val language = parts.first()) {
            "ZH" -> if ("HK" in parts || "HANT" in parts) "ZH_HK" else "ZH"
            "NB", "NN" -> "NO"
            "FIL" -> "TL"
            else -> language
        }
    },
)

fun toggleTwitchLanguage(current: List<String>, code: String): List<String> =
    if (code in current) current - code else sanitizeTwitchLanguages(current + code)

fun twitchLanguageQuery(languages: List<String>): String? =
    languages.takeIf { it.isNotEmpty() }?.joinToString(",")?.lowercase()

interface TwitchLanguageSettings {
    val languages: Flow<List<String>>

    suspend fun setLanguages(languages: List<String>)
}
