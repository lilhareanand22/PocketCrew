package com.example.pocketcrew.home

import com.example.pocketcrew.ondevice.NanoStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusMessagesTest {
    @Test
    fun `cloud messages`() {
        assertEquals("Checking…", CloudStatus.CHECKING.message())
        assertEquals("Ready", CloudStatus.READY.message())
        assertEquals(
            "Offline. Connect to the internet to use cloud features.",
            CloudStatus.OFFLINE.message(),
        )
        assertEquals(
            "Not set up. Add google-services.json and rebuild. On-device features still work.",
            CloudStatus.NOT_SET_UP.message(),
        )
    }

    @Test
    fun `nano messages`() {
        val expected =
            mapOf(
                NanoStatus.CHECKING to "Checking…",
                NanoStatus.READY to "Ready",
                NanoStatus.DOWNLOADABLE to
                    "Supported, but not downloaded. Gemma is used until you download it.",
                NanoStatus.DOWNLOADING to "Downloading. Gemma is used until it is ready.",
                NanoStatus.NOT_SUPPORTED to
                    "Not supported on this phone. Gemma will be used instead.",
                NanoStatus.UNKNOWN to "Status could not be read. Gemma will be used instead.",
            )
        assertEquals(expected, NanoStatus.entries.associateWith { it.message() })
    }

    @Test
    fun `gemma messages`() {
        assertEquals("Downloaded", GemmaStatus.DOWNLOADED.message())
        assertEquals(
            "Not downloaded. The download is 2.5 GB.",
            GemmaStatus.NOT_DOWNLOADED.message(),
        )
    }
}
