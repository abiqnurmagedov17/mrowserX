package net.mrowser.player

import android.util.Log
import java.net.HttpURLConnection
import java.net.URL

/** Downloads a side-loaded subtitle file's text, carrying the playback headers (UA/Referer/Cookie). */
object SubtitleFetcher {
    private const val TAG = "SubtitleFetcher"
    private const val TIMEOUT_MS = 15_000

    /** Returns the body text, or null on any failure (logged, non-fatal — that track is dropped). */
    fun fetch(url: String, headers: Map<String, String>): String? {
        val conn = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetch failed: $url", e)
            return null
        }
        return try {
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            Log.w(TAG, "fetch failed: $url", e)
            null
        } finally {
            // As in ReleaseFetcher: hand the connection back explicitly rather than
            // leaving its socket to the keep-alive pool's mercy on an error path.
            conn.disconnect()
        }
    }
}
