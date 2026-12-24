package dev.typetype.android.core.ui.components

import android.os.Build
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.typetype.android.R
import kotlin.random.Random

enum class ReactionKind(val pictures: List<Int>) {
    Loading(listOf(R.raw.reaction_loading_1, R.raw.reaction_loading_2, R.raw.reaction_loading_3)),
    Error(listOf(R.raw.reaction_error_1, R.raw.reaction_error_2, R.raw.reaction_error_3)),
    MembersOnly(
        listOf(R.raw.reaction_members_only_1, R.raw.reaction_members_only_2, R.raw.reaction_members_only_3),
    ),
}

// Same rule as the web: a screen draws one reaction when it shows, never the one shown last for that kind.
class ReactionPicker(private val random: Random = Random.Default) {
    private val lastShown = mutableMapOf<ReactionKind, Int>()

    @RawRes
    fun pick(kind: ReactionKind): Int {
        val choices = kind.pictures.filter { it != lastShown[kind] }.ifEmpty { kind.pictures }
        return choices[random.nextInt(choices.size)].also { lastShown[kind] = it }
    }
}

private val sharedPicker = ReactionPicker()

@RawRes
@Composable
fun rememberReaction(kind: ReactionKind): Int = remember(kind) { sharedPicker.pick(kind) }

// Android only decodes animated WebP from version 9. Before it the app's own TV stands in, so a wait or a failure is never blank.
internal val reactionsPlay: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
