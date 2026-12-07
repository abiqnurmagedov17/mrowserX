package net.mrowser.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** The v2 settings: the download thread count. */
class SettingsV2Test {

    @Test fun `v2 fields survive a round trip`() {
        val s = Settings(downloadThreads = 8)
        val restored = SettingsJson.fromJson(SettingsJson.toJson(s))
        assertEquals(8, restored.downloadThreads)
    }

    @Test fun `defaults are four threads`() {
        val s = SettingsJson.fromJson("{}")
        assertEquals(Settings.DEFAULT_DOWNLOAD_THREADS, s.downloadThreads)
        assertEquals(4, Settings.DEFAULT_DOWNLOAD_THREADS)
    }

    @Test fun `a stale dnsForWebView key from the removed VPN feature is ignored`() {
        // Settings files written while the DNS-for-WebView VPN existed carry the key; the
        // parser never reads it, so the file still loads with everything else intact.
        val s = SettingsJson.fromJson("""{"dnsForWebView":true,"downloadThreads":2}""")
        assertEquals(2, s.downloadThreads)
    }

    @Test fun `a thread count outside the choices snaps to the default`() {
        assertEquals(4, SettingsJson.fromJson("""{"downloadThreads":3}""").downloadThreads)
        assertEquals(4, SettingsJson.fromJson("""{"downloadThreads":64}""").downloadThreads)
        assertEquals(1, SettingsJson.fromJson("""{"downloadThreads":1}""").downloadThreads)
        assertEquals(2, SettingsJson.fromJson("""{"downloadThreads":2}""").downloadThreads)
    }

    @Test fun `snap keeps only the offered choices`() {
        for (choice in Settings.DOWNLOAD_THREAD_CHOICES) {
            assertEquals(choice, Settings.snapDownloadThreads(choice))
        }
        assertEquals(4, Settings.snapDownloadThreads(0))
        assertEquals(4, Settings.snapDownloadThreads(-2))
        assertEquals(listOf(1, 2, 4, 8), Settings.DOWNLOAD_THREAD_CHOICES)
    }
}
