package dev.typetype.android.domain.twitch

import dev.typetype.android.domain.livechat.ChatEmote
import dev.typetype.android.domain.livechat.EmoteProvider

enum class EmoteTab { Recent, Channel, Twitch, SevenTv, BetterTtv, FrankerFaceZ }

/** The emotes to pick from: one list per tab, without the tabs that would be empty. */
object TwitchEmoteGroups {
    const val MAX_MESSAGE = 500

    fun of(account: List<ChatEmote>, thirdParty: Collection<ChatEmote>, recentNames: List<String>): Map<EmoteTab, List<ChatEmote>> {
        // The same word can name an emote of two services; the chat shows the first one, so only that one is offered.
        val known = LinkedHashMap<String, ChatEmote>()
        // An emote drawn over the previous one says nothing alone.
        for (emote in account + thirdParty.filterNot { it.zeroWidth }) known.putIfAbsent(emote.name, emote)
        val channel = known.values.filter { it.ofChannel }
        val recent = recentNames.mapNotNull(known::get)
        val byProvider = known.values.groupBy { it.provider }
        return linkedMapOf(
            EmoteTab.Recent to recent,
            EmoteTab.Channel to channel,
            EmoteTab.Twitch to byProvider[EmoteProvider.Twitch].orEmpty().filterNot { it.ofChannel },
            EmoteTab.SevenTv to byProvider[EmoteProvider.SevenTv].orEmpty(),
            EmoteTab.BetterTtv to byProvider[EmoteProvider.BetterTtv].orEmpty(),
            EmoteTab.FrankerFaceZ to byProvider[EmoteProvider.FrankerFaceZ].orEmpty(),
        ).filterValues { it.isNotEmpty() }
    }

    /** Puts an emote in the message as a word of its own; null when the message has no room left for it. */
    fun insert(draft: String, start: Int, end: Int, name: String): EmoteInsertion? {
        val before = draft.take(start)
        val after = draft.drop(end)
        val lead = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
        val tail = if (after.firstOrNull()?.isWhitespace() == true) "" else " "
        val text = before + lead + name + tail + after
        if (text.trimEnd().length > MAX_MESSAGE) return null
        return EmoteInsertion(text, before.length + lead.length + name.length + tail.length)
    }
}

data class EmoteInsertion(val text: String, val caret: Int)
