package dev.typetype.android.feature.setup.addserver

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressCheckTest {
    @Test
    fun aWholeAddressIsWorthChecking() {
        assertTrue(addressLooksComplete("video.example"))
        assertTrue(addressLooksComplete("https://video.example/typetype"))
        assertTrue(addressLooksComplete("video.example:8443"))
        assertTrue(addressLooksComplete("192.168.1.20:8080"))
        assertTrue(addressLooksComplete("localhost:8080"))
    }

    @Test
    fun theBeginningOfAnAddressIsNotAskedAbout() {
        assertFalse(addressLooksComplete(""))
        assertFalse(addressLooksComplete("video"))
        assertFalse(addressLooksComplete("video."))
        assertFalse(addressLooksComplete("video.e"))
        assertFalse(addressLooksComplete("192.168.1"))
        assertFalse(addressLooksComplete("https://"))
    }
}
