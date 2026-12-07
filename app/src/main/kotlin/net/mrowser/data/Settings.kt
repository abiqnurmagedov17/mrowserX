package net.mrowser.data

import net.mrowser.web.SearchEngine

/** App-wide settings. Defaults are the shipped values. Immutable — update via copy(). */
data class Settings(
    val autoOpenPlayer: Boolean = true,
    val cursorSpeed: CursorSpeed = CursorSpeed.NORMAL,
    /**
     * Refuse a window the page opens whose destination is on the block list. On a browser with
     * no tabs a new window replaces the page, which is how streaming sites turn a click on
     * their video into an ad. Off opens whatever was clicked with no list check.
     */
    val blockPopups: Boolean = true,
    /** Answer requests to listed ad hosts with an empty stand-in, and refuse in-page
     *  navigations to them. Sub-resources only; see AdBlockPolicy for what is never blocked. */
    val blockAds: Boolean = true,
    /** Registrable domains (`site.example`) on which the user has allowed ads. */
    val adsAllowedOn: Set<String> = emptySet(),
    /** Switch the display's refresh rate to the video's frame rate (or a multiple) while
     *  playing. Off by default: most TVs blank for a moment on every switch. */
    val matchFrameRate: Boolean = false,
    /** Switch the display's resolution to the video's while playing. Off by default, as above. */
    val matchResolution: Boolean = false,
    /** The engine the URL bar sends free text (anything that is not a web address) to. */
    val searchEngine: SearchEngine = SearchEngine.DEFAULT,
    /** The app's display language: an [AppLanguage] code, or [AppLanguage.SYSTEM] to
     *  follow the device. Applied per activity in `attachBaseContext`. */
    val language: String = AppLanguage.SYSTEM,
    /**
     * The user's own choice about the floating address bar while browsing: true means
     * they hid it (only the small show-tab remains), false means it stays up. It never
     * hides itself — see net.mrowser.web.ChromeVisibility.
     */
    val chromeBarHidden: Boolean = false,
    /**
     * How many parallel Range connections the download engine opens per file
     * (net.mrowser.download.engine). One of [DOWNLOAD_THREAD_CHOICES]; anything else a
     * hand-edited settings file holds is snapped back to the default when read.
     */
    val downloadThreads: Int = DEFAULT_DOWNLOAD_THREADS,
    /** Ask sites for their desktop layout (a desktop User-Agent) unless a site says otherwise. */
    val desktopByDefault: Boolean = false,
    /** Sites whose choice differs from [desktopByDefault], by registrable domain; true = desktop. */
    val desktopOverride: Map<String, Boolean> = emptyMap(),
    /** Page zoom in percent (a [net.mrowser.web.PageZoom] step) for the sites not at 100, by registrable domain. */
    val zoomBySite: Map<String, Int> = emptyMap(),
    /** Internal bookkeeping, not a user preference: default favorites written once. */
    val seeded: Boolean = false,
    /** Internal bookkeeping, not a user preference: hold-BACK hint shown once. */
    val navHintShown: Boolean = false
) {
    companion object {
        const val DEFAULT_DOWNLOAD_THREADS = 4

        /** The choices the Download threads picker offers. */
        val DOWNLOAD_THREAD_CHOICES = listOf(1, 2, 4, 8)

        /** A stored thread count snapped to a choice; anything unlisted reads as the default. */
        fun snapDownloadThreads(value: Int): Int =
            if (value in DOWNLOAD_THREAD_CHOICES) value else DEFAULT_DOWNLOAD_THREADS
    }
}
