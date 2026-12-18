package com.example.ui.screens

import android.net.Uri
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MapsEmbedAllowlistTest {

    @Test
    fun `allows https google maps embed URLs`() {
        assertTrue(isAllowedMapsEmbedUri(Uri.parse("https://maps.google.com/maps?q=Swatantrata+Bhawan&z=16&output=embed")))
        assertTrue(isAllowedMapsEmbedUri(Uri.parse("https://www.google.com/maps/place/Banaras+Hindu+University")))
        assertTrue(isAllowedMapsEmbedUri(Uri.parse("https://google.com/maps?q=BHU")))
    }

    @Test
    fun `rejects non-maps hosts and non-https schemes`() {
        assertFalse(isAllowedMapsEmbedUri(null))
        assertFalse(isAllowedMapsEmbedUri(Uri.parse("http://maps.google.com/maps?q=BHU")))
        assertFalse(isAllowedMapsEmbedUri(Uri.parse("javascript:alert(1)")))
        assertFalse(isAllowedMapsEmbedUri(Uri.parse("file:///etc/passwd")))
        assertFalse(isAllowedMapsEmbedUri(Uri.parse("https://evil.example.com/maps")))
        assertFalse(isAllowedMapsEmbedUri(Uri.parse("https://www.google.com/search?q=phishing")))
        assertFalse(isAllowedMapsEmbedUri(Uri.parse("https://accounts.google.com/ServiceLogin")))
    }
}
