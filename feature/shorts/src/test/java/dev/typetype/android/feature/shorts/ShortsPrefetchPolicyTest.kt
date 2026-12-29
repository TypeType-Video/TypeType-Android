package dev.typetype.android.feature.shorts

import android.net.ConnectivityManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortsPrefetchPolicyTest {
    @Test
    fun `prefetch remains available when data saver is disabled`() {
        assertTrue(allowsShortsPlaybackPrefetch(ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED))
    }

    @Test
    fun `prefetch stops when data saver is enabled`() {
        assertFalse(allowsShortsPlaybackPrefetch(ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED))
    }
}
