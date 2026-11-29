package dev.typetype.android.domain.twitch

import kotlinx.coroutines.flow.Flow

val TWITCH_LANGUAGES: List<String> = listOf(
    "AR", "ASL", "BG", "CA", "CS", "DA", "DE", "EL", "EN", "ES", "FI", "FR", "HI", "HU", "ID", "IT", "JA", "KO",
    "MS", "NL", "NO", "PL", "PT", "RO", "RU", "SK", "SV", "TH", "TL", "TR", "UK", "VI", "ZH", "ZH_HK", "OTHER",
)

const val TWITCH_LANGUAGE_OTHER = "OTHER"

fun sanitizeTwitchLanguages(codes: Collection<String>): List<String> = TWITCH_LANGUAGES.filter { it in codes }

fun toggleTwitchLanguage(current: List<String>, code: String): List<String> =
    if (code in current) current - code else sanitizeTwitchLanguages(current + code)

fun twitchLanguageQuery(languages: List<String>): String? =
    languages.takeIf { it.isNotEmpty() }?.joinToString(",")?.lowercase()

interface TwitchLanguageSettings {
    val languages: Flow<List<String>>

    suspend fun setLanguages(languages: List<String>)
}
