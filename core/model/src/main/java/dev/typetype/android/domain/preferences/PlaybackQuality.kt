package dev.typetype.android.domain.preferences

private val QUALITY_HEIGHT = Regex("""(\d{3,4})p""", RegexOption.IGNORE_CASE)

val PLAYBACK_QUALITY_OPTIONS = listOf(
    "auto",
    "144p",
    "240p",
    "360p",
    "480p",
    "720p",
    "1080p",
    "1440p",
    "2160p",
)

val PLAYBACK_MOBILE_QUALITY_OPTIONS = listOf(
    "480p",
    "720p",
    "1080p",
    "1440p",
    "2160p",
)

fun normalizePlaybackQuality(value: String): String {
    val cleaned = value.trim().lowercase()
    if (cleaned == "auto" || cleaned == "best") return "auto"
    val height = QUALITY_HEIGHT.find(cleaned)?.groupValues?.get(1)?.toIntOrNull()
        ?: return "1080p"
    return "${height}p"
}

// The speed each size needs to start and keep playing: about one and a half times what YouTube sends for it.
// Same table as the web player, so Auto picks the same size on both for the same connection.
private val SPEED_NEEDED_BITS_PER_SECOND = listOf(
    2160 to 25_000_000L,
    1440 to 13_000_000L,
    1080 to 6_500_000L,
    720 to 3_500_000L,
    480 to 1_800_000L,
)
private const val SLOWEST_AUTO_HEIGHT = 360

fun speedQualityHeight(measuredBitsPerSecond: Long?): Int? {
    if (measuredBitsPerSecond == null || measuredBitsPerSecond <= 0L) return null
    return SPEED_NEEDED_BITS_PER_SECOND.firstOrNull { (_, needed) -> measuredBitsPerSecond >= needed }?.first
        ?: SLOWEST_AUTO_HEIGHT
}

fun effectivePlaybackQualityCap(
    defaultQuality: String,
    mobileDataQuality: String,
    isMetered: Boolean,
    measuredBitsPerSecond: Long? = null,
): String {
    val normalizedDefault = normalizePlaybackQuality(defaultQuality)
    val speedHeight = speedQualityHeight(measuredBitsPerSecond)
        ?.takeIf { normalizedDefault == "auto" }
        ?: Int.MAX_VALUE
    val wanted = if (isMetered) {
        minOf(normalizedDefault.capHeight(), normalizePlaybackQuality(mobileDataQuality).capHeight())
    } else {
        normalizedDefault.capHeight()
    }
    return "${minOf(wanted, speedHeight)}p"
}

private fun String.capHeight(): Int =
    if (this == "auto") 2160 else substringBefore('p').toIntOrNull() ?: 1080
