package dev.typetype.android.core.ui.components

import dev.typetype.android.core.ui.components.VideoCardFormat.Large
import dev.typetype.android.core.ui.components.VideoCardFormat.Row
import dev.typetype.android.domain.preferences.ThumbnailSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoGridStyleTest {
    @Test
    fun onlyTheNormalSizeOfAPhoneSetsTheFirstVideoApart() {
        assertEquals(Large to Row, formats(ThumbnailSize.Standard, wide = false))
        assertEquals(Large to Large, formats(ThumbnailSize.Standard, wide = true))
        assertEquals(Row to Row, formats(ThumbnailSize.Small, wide = false))
        assertEquals(Row to Row, formats(ThumbnailSize.Small, wide = true))
        assertEquals(Large to Large, formats(ThumbnailSize.Large, wide = false))
    }

    @Test
    fun aRankingKeepsItsNumberedLinesUnlessLargePicturesAreAskedFor() {
        assertEquals(Row to Row, formats(ThumbnailSize.Standard, wide = true, ranking = true))
        assertEquals(Large to Large, formats(ThumbnailSize.Large, wide = true, ranking = true))
    }

    @Test
    fun largerPicturesMeanFewerColumnsOnATablet() {
        val standard = videoGridStyle(ThumbnailSize.Standard, wide = true, ranking = false)
        val large = videoGridStyle(ThumbnailSize.Large, wide = true, ranking = false)

        assertTrue(large.minCellWidth > standard.minCellWidth)
    }

    private fun formats(size: ThumbnailSize, wide: Boolean, ranking: Boolean = false): Pair<VideoCardFormat, VideoCardFormat> =
        videoGridStyle(size, wide, ranking).let { it.format(leads = true) to it.format() }
}
