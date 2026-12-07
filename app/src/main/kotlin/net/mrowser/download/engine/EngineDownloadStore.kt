package net.mrowser.download.engine

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** The lifecycle of an engine download, as the list shows it. */
enum class EngineStatus { PENDING, RUNNING, PAUSED, SUCCESSFUL, FAILED }

/** How a record is fetched: plain HTTP(S) by the segmented downloader, or SFTP by
 *  [SftpDownloader]. Records written before SFTP existed carry no protocol and read
 *  as [HTTP]. */
enum class DownloadProtocol { HTTP, SFTP }

/**
 * Everything the engine remembers about one download, persisted so a paused (or killed)
 * download is still in the list — and resumable from its last byte — after the app has
 * been closed and reopened. The segment list is the resume plan: [Segment.downloaded]
 * per segment, plus the validators the bytes were fetched under, so a resume can ask
 * If-Range and notice when the file on the server has changed.
 */
data class EngineDownload(
    val id: Long,
    val url: String,
    val fileName: String,
    val mimeType: String?,
    val headers: Map<String, String>,
    val totalBytes: Long = -1,
    /** Whether the probe found the server honouring ranges. False → single stream, and a
     *  resume necessarily restarts (there is no way to continue a plain stream). */
    val rangeSupported: Boolean = true,
    val etag: String? = null,
    val lastModified: String? = null,
    val segments: List<Segment> = emptyList(),
    val status: EngineStatus = EngineStatus.PENDING,
    /** The HTTP status (or a DownloadManager-style reason) for a FAILED download. */
    val reason: Int = 0,
    /** Set when a resume was refused and the download had to start again from zero. */
    val restarted: Boolean = false,
    /** Where the finished file lives (a MediaStore or file URI), once SUCCESSFUL. */
    val contentUri: String? = null,
    /** The transfer protocol; SFTP records come from an `sftp://` link. */
    val protocol: DownloadProtocol = DownloadProtocol.HTTP,
    /** An SFTP download waiting for its password: passwords are session-only, so one
     *  that was paused (or whose process died) needs the password typed again before
     *  it can resume. The row says so, and Resume asks. */
    val needsPassword: Boolean = false,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
) {
    val bytesSoFar: Long get() = SegmentPlan.downloaded(segments)
    val isActive: Boolean
        get() = status == EngineStatus.PENDING || status == EngineStatus.RUNNING ||
            status == EngineStatus.PAUSED

    /** Pure JSON form, so the store is only I/O. */
    fun toJson(): JSONObject {
        val segs = JSONArray()
        for (s in segments) {
            segs.put(JSONArray().put(s.start).put(s.endInclusive).put(s.downloaded))
        }
        val heads = JSONObject()
        for ((k, v) in headers) heads.put(k, v)
        return JSONObject()
            .put("id", id)
            .put("url", url)
            .put("fileName", fileName)
            .put("mimeType", mimeType ?: JSONObject.NULL)
            .put("headers", heads)
            .put("totalBytes", totalBytes)
            .put("rangeSupported", rangeSupported)
            .put("etag", etag ?: JSONObject.NULL)
            .put("lastModified", lastModified ?: JSONObject.NULL)
            .put("segments", segs)
            .put("status", status.name)
            .put("reason", reason)
            .put("restarted", restarted)
            .put("contentUri", contentUri ?: JSONObject.NULL)
            .put("protocol", protocol.name)
            .put("needsPassword", needsPassword)
            .put("createdAt", createdAt)
            .put("updatedAt", updatedAt)
    }

    companion object {
        /** Null when [json] is not a download record (a corrupt entry is skipped, never fatal). */
        fun fromJson(json: String): EngineDownload? = try {
            val o = JSONObject(json)
            val segs = ArrayList<Segment>()
            val arr = o.optJSONArray("segments")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val t = arr.optJSONArray(i) ?: continue
                    segs += Segment(t.optLong(0), t.optLong(1), t.optLong(2))
                }
            }
            val heads = LinkedHashMap<String, String>()
            o.optJSONObject("headers")?.let { h ->
                for (k in h.keys()) heads[k] = h.optString(k)
            }
            EngineDownload(
                id = o.getLong("id"),
                url = o.getString("url"),
                fileName = o.getString("fileName"),
                mimeType = o.optString("mimeType").ifBlank { null },
                headers = heads,
                totalBytes = o.optLong("totalBytes", -1),
                rangeSupported = o.optBoolean("rangeSupported", true),
                etag = o.optString("etag").ifBlank { null },
                lastModified = o.optString("lastModified").ifBlank { null },
                segments = segs,
                status = runCatching { EngineStatus.valueOf(o.optString("status")) }
                    .getOrDefault(EngineStatus.PAUSED),
                reason = o.optInt("reason", 0),
                restarted = o.optBoolean("restarted", false),
                contentUri = o.optString("contentUri").ifBlank { null },
                protocol = runCatching { DownloadProtocol.valueOf(o.optString("protocol")) }
                    .getOrDefault(DownloadProtocol.HTTP),
                needsPassword = o.optBoolean("needsPassword", false),
                createdAt = o.optLong("createdAt", 0),
                updatedAt = o.optLong("updatedAt", 0),
            )
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * The records, in **SharedPreferences** (as the user asked): one JSON record per download
 * plus the id list. Writes are `apply()` — a progress write must never stall a worker on
 * a disk flush; the record is rewritten whole, which is what makes a process death land
 * on the last whole state rather than a torn one.
 *
 * Engine ids are negative and only ever decrease, so they can never collide with a
 * DownloadManager id in the merged list (and newest-first ordering by id still works
 * within each family).
 */
class EngineDownloadStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized
    fun all(): List<EngineDownload> =
        ids().mapNotNull { id -> prefs.getString(key(id), null)?.let(EngineDownload::fromJson) }

    @Synchronized
    fun get(id: Long): EngineDownload? =
        prefs.getString(key(id), null)?.let(EngineDownload::fromJson)

    @Synchronized
    fun put(record: EngineDownload) {
        val current = ids()
        prefs.edit()
            .putString(key(record.id), record.toJson().toString())
            .putString(KEY_IDS, (current + record.id).distinct().joinToString(","))
            .apply()
    }

    @Synchronized
    fun remove(id: Long) {
        prefs.edit()
            .remove(key(id))
            .putString(KEY_IDS, (ids() - id).joinToString(","))
            .apply()
    }

    /** A fresh engine id: negative, below every id handed out so far. */
    @Synchronized
    fun nextId(): Long {
        val next = (ids().minOrNull() ?: 0L) - 1
        return if (next == Long.MIN_VALUE) -1 else next
    }

    private fun ids(): List<Long> =
        prefs.getString(KEY_IDS, null)
            ?.split(',')
            ?.mapNotNull { it.trim().toLongOrNull() }
            ?: emptyList()

    private fun key(id: Long) = "rec_$id"

    companion object {
        private const val PREFS = "engine_downloads"
        private const val KEY_IDS = "ids"
    }
}
