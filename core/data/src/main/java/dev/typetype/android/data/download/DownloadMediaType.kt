package dev.typetype.android.data.download

/**
 * The media type a player needs to accept a downloaded file. The instance sends the file as plain bytes, so the
 * system records no type for it and, asked to open it, finds no app: the name of the file is what tells.
 */
internal fun downloadMediaTypeOf(fileName: String): String? =
    when (fileName.substringAfterLast('.', "").lowercase()) {
        "mp4", "m4v" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "m4a" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "opus", "ogg" -> "audio/ogg"
        else -> null
    }
