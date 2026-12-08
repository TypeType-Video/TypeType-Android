package dev.typetype.android.data.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InstanceMediaPathTest {
    @Test
    fun `resolves plugin media and icons on the instance`() {
        assertEquals(
            "https://instance.example/api/plugins/media/thumb?s=1",
            resolveInstanceMediaPath(BASE_URL, "/plugins/media/thumb?s=1"),
        )
        assertEquals(
            "https://instance.example/api/plugins/icons/1000?v=2",
            resolveInstanceMediaPath(BASE_URL, "/plugins/icons/1000?v=2"),
        )
    }

    @Test
    fun `leaves local files and full addresses to the image loader`() {
        assertNull(resolveInstanceMediaPath(BASE_URL, "/data/user/0/app/files/thumb.jpg"))
        assertNull(resolveInstanceMediaPath(BASE_URL, "https://i.ytimg.com/vi/x/hq.jpg"))
    }

    private companion object {
        const val BASE_URL = "https://instance.example/api/"
    }
}
