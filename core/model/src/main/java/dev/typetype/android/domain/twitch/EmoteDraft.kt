package dev.typetype.android.domain.twitch

import dev.typetype.android.domain.livechat.ChatEmote

/** A word of a message being written that the chat will show as an image, from [start] to [end] excluded. */
data class EmoteWord(val start: Int, val end: Int, val emote: ChatEmote)

/** The message stays plain text, as Twitch wants it: only the field shows its emotes as images. */
object EmoteDraft {
    /** A word counts once a space follows it: until then it may be the beginning of another one. */
    fun words(text: CharSequence, emotes: Map<String, ChatEmote>): List<EmoteWord> {
        if (emotes.isEmpty()) return emptyList()
        val found = mutableListOf<EmoteWord>()
        var start = 0
        for (i in text.indices) {
            if (!text[i].isWhitespace()) continue
            if (i > start) emotes[text.substring(start, i)]?.let { found += EmoteWord(start, i, it) }
            start = i + 1
        }
        return found
    }

    /**
     * What is left of [before] when the one character missing from [after] belongs to an emote or to the space that
     * closes it: an image goes at once, not letter by letter. Null when nothing more has to go.
     */
    fun eraseWhole(before: CharSequence, after: CharSequence, emotes: Map<String, ChatEmote>): EmoteInsertion? {
        if (after.length != before.length - 1) return null
        val erased = after.indices.firstOrNull { before[it] != after[it] } ?: after.length
        if (before.subSequence(erased + 1, before.length).toString() != after.subSequence(erased, after.length).toString()) return null
        val word = words(before, emotes).firstOrNull { erased in it.start..it.end } ?: return null
        return EmoteInsertion(before.removeRange(word.start, word.end + 1).toString(), word.start)
    }
}
