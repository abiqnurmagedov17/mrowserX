package net.mrowser.download.engine

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * One engine download job: probes the server, fetches the file as parallel Range
 * segments into a `.part` file, and publishes it when complete. Runs on its own thread;
 * segment workers (one per segment, at most the user's thread setting) run under it.
 *
 * Pause is cooperative: workers stop after the chunk in flight, the plan — with every
 * segment's byte count — is written to the store, and the job ends. Resume is a new job
 * over the saved plan: the first request of each segment carries If-Range, and a server
 * that answers 200 instead of 206 (validator changed, or ranges gone) restarts the
 * download from zero, flagged [EngineDownload.restarted] so the list can say so.
 *
 * This class is the transfer engine of the FDM-style stack (see CLAUDE.md): it plays
 * libcurl's role — the HTTP/HTTPS fetching, redirects (OkHttp follows them, across
 * protocols too), and the record's headers on every request, probe and segment
 * alike: the WebView session's Cookie, the User-Agent the page was using, and the
 * Referer, as curl would send them for a page's download. OpenSSL's role — the TLS
 * itself — is the platform's: the shared client in [EngineDownloads] is pinned to
 * modern TLS (1.2+) over Android's Conscrypt (BoringSSL, the OpenSSL fork Android
 * ships), with the platform's hostname verification and trust store, never trust-all.
 * zlib's role is [ContentCoding]: ranged requests ask for `identity` (a Range
 * offset must address the file's own bytes), and only the single-stream path may
 * decompress a gzipped body, counting the decompressed bytes it writes.
 *
 * A server without ranges gets a single stream; pausing it keeps the byte count, but a
 * resume then necessarily restarts — there is no other honest way to continue it.
 */
class SegmentedDownloader(
    private val client: OkHttpClient,
    private val store: EngineDownloadStore,
    private val partFile: File,
    private val threads: Int,
    private val publish: (EngineDownload, File) -> String?,
    private val onUpdate: (EngineDownload) -> Unit,
) : EngineJob {
    @Volatile private var stopRequested = false
    private val pausedFlag = AtomicBoolean(false)
    private var jobThread: Thread? = null

    private val lock = Any()
    private var segments: MutableList<Segment> = mutableListOf()
    private var lastPersistAt = 0L

    override fun start(record: EngineDownload) {
        jobThread = Thread({ run(record) }, "engine-download-${record.id}").apply {
            isDaemon = true
            start()
        }
    }

    /** Stops the workers at the next chunk boundary; the job persists itself as PAUSED. */
    override fun pause() {
        pausedFlag.set(true)
    }

    /** Stops without persisting a state — the caller is deleting the download. */
    override fun cancel() {
        stopRequested = true
        pausedFlag.set(true)
    }

    override fun join(timeoutMs: Long) {
        jobThread?.join(timeoutMs)
    }

    private fun run(record: EngineDownload) {
        var rec = record.copy(status = EngineStatus.RUNNING, updatedAt = now())
        save(rec)
        try {
            rec = fetch(rec, restartedOnce = false)
        } catch (e: Exception) {
            if (!stopRequested && !pausedFlag.get()) {
                save(rec.copy(status = EngineStatus.FAILED, reason = REASON_CONNECTION, updatedAt = now()))
            }
        }
    }

    /** One full attempt. A refused resume recurses once with a fresh plan. */
    private fun fetch(rec: EngineDownload, restartedOnce: Boolean): EngineDownload {
        var current = rec
        // Probe only while the size is unknown: a resume and a restart both already know
        // it, and re-probing could only talk the plan out of what it has learned.
        if (current.totalBytes <= 0) {
            current = probe(current) ?: return current // probe already saved a failure
        }
        val total = current.totalBytes
        synchronized(lock) {
            segments = when {
                // No ranges on this server: one stream from the start, always. A resume
                // of it restarts — flagged below, since bytes were already on disk.
                !current.rangeSupported ->
                    listOf(Segment(0, if (total > 0) total - 1 else Long.MAX_VALUE)).toMutableList()
                else -> SegmentPlan.resumePlan(current.segments, total, threads).toMutableList()
            }
        }
        val resumedBytes = synchronized(lock) { SegmentPlan.downloaded(segments) }
        if (current.bytesSoFar > 0 && resumedBytes == 0L && total > 0) {
            // The saved plan did not tile the file the server now reports: starting over.
            current = current.copy(restarted = true)
        }
        current = current.copy(segments = synchronized(lock) { segments.toList() })
        save(current)

        partFile.parentFile?.mkdirs()
        RandomAccessFile(partFile, "rw").use { raf ->
            if (total > 0 && raf.length() != total) raf.setLength(total)
        }

        val failure = AtomicReference<Int?>(null)
        val restart = AtomicBoolean(false)
        val notRanged = AtomicBoolean(false)
        val workers = synchronized(lock) { segments.indices.toList() }
            .filter { !synchronized(lock) { segments[it].complete } }
            .map { index ->
                Thread(
                    { runSegment(current, index, failure, restart, notRanged) },
                    "engine-seg-${current.id}-$index"
                ).apply { isDaemon = true; start() }
            }
        workers.forEach { it.join() }

        var finalSegments = synchronized(lock) { segments.toList() }
        // An open-ended single stream (the size was never announced) ends at EOF, not at
        // a byte count: the file on disk is the total, and the segment closes over it.
        if (total <= 0 && failure.get() == null && !restart.get() && !pausedFlag.get() &&
            !stopRequested && finalSegments.size == 1
        ) {
            val size = partFile.length()
            finalSegments = listOf(Segment(0, size - 1, size))
            current = current.copy(totalBytes = size)
        }
        current = current.copy(segments = finalSegments, updatedAt = now())
        return when {
            stopRequested -> current // the caller deletes the record; nothing to persist
            pausedFlag.get() -> {
                save(current.copy(status = EngineStatus.PAUSED))
                current
            }
            restart.get() && !restartedOnce -> {
                partFile.delete()
                // Ranges refused everywhere with nothing fetched (a probe that promised
                // Accept-Ranges the server does not honour): retry as a single stream.
                val noRanges = notRanged.get() && SegmentPlan.downloaded(finalSegments) == 0L
                val fresh = current.copy(
                    segments = emptyList(),
                    rangeSupported = current.rangeSupported && !noRanges,
                    restarted = true,
                    status = EngineStatus.RUNNING,
                )
                save(fresh)
                fetch(fresh, restartedOnce = true)
            }
            failure.get() != null -> {
                save(current.copy(status = EngineStatus.FAILED, reason = failure.get()!!))
                current
            }
            finalSegments.all { it.complete } -> finish(current)
            else -> {
                save(current.copy(status = EngineStatus.FAILED, reason = REASON_CONNECTION))
                current
            }
        }
    }

    /** Publishes the completed file and records where it landed. */
    private fun finish(rec: EngineDownload): EngineDownload {
        val uri = publish(rec, partFile)
        if (uri == null) {
            val failed = rec.copy(status = EngineStatus.FAILED, reason = REASON_SAVE, updatedAt = now())
            save(failed)
            return failed
        }
        if (partFile.exists()) partFile.delete() // a copy was published (MediaStore path)
        val done = rec.copy(
            status = EngineStatus.SUCCESSFUL,
            contentUri = uri,
            updatedAt = now(),
        )
        save(done)
        return done
    }

    /**
     * Learns the size and validators with a one-byte ranged request. Returns the record
     * updated, or null after saving a FAILED state. A 200 answer means a single stream:
     * the plan is one segment, and the body is closed unread.
     */
    private fun probe(rec: EngineDownload): EngineDownload? {
        val request = requestBuilder(rec, rangeFrom = 0, rangeTo = 0, ifRange = false).build()
        return try {
            client.newCall(request).execute().use { response ->
                val etag = response.header("ETag") ?: rec.etag
                val modified = response.header("Last-Modified") ?: rec.lastModified
                when {
                    response.code == 206 -> {
                        val total = RangeDecision.contentRangeTotal(response.header("Content-Range")) ?: -1
                        rec.copy(
                            totalBytes = total, rangeSupported = true,
                            etag = etag, lastModified = modified
                        )
                    }
                    response.code == 200 -> {
                        // A gzipped 200's Content-Length measures the compressed stream,
                        // not the file, and its bytes cannot be ranged: the size is
                        // unknown and the download is a decompressing single stream.
                        val gzipped = ContentCoding.shouldDecompress(response.header("Content-Encoding"))
                        val total = if (gzipped) -1 else response.body?.contentLength() ?: -1
                        // A 200 may still advertise ranges (Accept-Ranges: bytes) from a
                        // server that ignores a one-byte probe; the segment workers then
                        // find out for real, and a refusal there retries single-stream.
                        val ranged = !gzipped && RangeDecision.probeSaysRanges(
                            200, null, response.header("Accept-Ranges")
                        )
                        rec.copy(
                            totalBytes = total, rangeSupported = ranged,
                            etag = etag, lastModified = modified
                        )
                    }
                    else -> {
                        save(rec.copy(status = EngineStatus.FAILED, reason = response.code, updatedAt = now()))
                        null
                    }
                }
            }
        } catch (e: IOException) {
            save(rec.copy(status = EngineStatus.FAILED, reason = REASON_CONNECTION, updatedAt = now()))
            null
        }
    }

    /** Downloads segment [index] to completion, or until paused / failed / a restart is called for. */
    private fun runSegment(
        rec: EngineDownload,
        index: Int,
        failure: AtomicReference<Int?>,
        restart: AtomicBoolean,
        notRanged: AtomicBoolean,
    ) {
        val raf = try {
            RandomAccessFile(partFile, "rw")
        } catch (e: Exception) {
            failure.compareAndSet(null, REASON_SAVE)
            return
        }
        raf.use {
            // Consecutive attempts that moved nothing (a dropped connection, a body
            // that ended early): retried from the byte already written, with backoff,
            // up to SegmentRetry's budget — only then is the segment a failure.
            var dryAttempts = 0
            while (!pausedFlag.get() && !stopRequested && failure.get() == null && !restart.get()) {
                val seg = synchronized(lock) { segments[index] }
                if (seg.complete) return
                val from = seg.nextOffset
                val validator = rec.etag ?: rec.lastModified
                val request = requestBuilder(
                    rec,
                    rangeFrom = from,
                    rangeTo = seg.endInclusive,
                    ifRange = seg.downloaded > 0 && validator != null,
                    validator = validator,
                ).build()
                try {
                    client.newCall(request).execute().use { response ->
                        when (RangeDecision.judge(response.code, response.header("Content-Range"), from, seg.downloaded > 0 && validator != null)) {
                            RangeVerdict.VALIDATOR_CHANGED -> restart.set(true)
                            RangeVerdict.NOT_RANGED -> {
                                // A first segment starting at 0 can still take the whole
                                // body as a single stream; anything else must restart.
                                if (index == 0 && from == 0L && segmentsCount() == 1) {
                                    streamBody(
                                        rec, response, index, raf,
                                        decompress = ContentCoding.shouldDecompress(
                                            response.header("Content-Encoding")
                                        ),
                                    )
                                } else {
                                    notRanged.set(true)
                                    restart.set(true)
                                }
                            }
                            RangeVerdict.RANGED -> streamBody(rec, response, index, raf)
                        }
                    }
                } catch (e: Exception) {
                    // A broken connection mid-segment is what the retry budget is for;
                    // the bytes streamBody already wrote stay written, and the next
                    // attempt asks from the segment's new offset.
                    if (pausedFlag.get() || stopRequested) return
                }
                val segNow = synchronized(lock) { segments[index] }
                if (segNow.complete || restart.get()) return
                if (segNow.downloaded > seg.downloaded) {
                    dryAttempts = 0
                    continue
                }
                dryAttempts++
                if (dryAttempts > SegmentRetry.MAX_RETRIES) {
                    failure.compareAndSet(null, REASON_CONNECTION)
                    return
                }
                try {
                    Thread.sleep(SegmentRetry.backoffMs(dryAttempts))
                } catch (e: InterruptedException) {
                    return
                }
            }
        }
    }

    /**
     * Streams a response body into the segment at its current offset. True when bytes
     * moved. [decompress] is only ever true for the single-stream takeover: the body is
     * gzipped, so it is inflated on the way in and the segment counts the file's real
     * bytes (see [ContentCoding]). A ranged body is never decompressed — its offsets
     * must stay the file's own.
     */
    private fun streamBody(
        rec: EngineDownload,
        response: okhttp3.Response,
        index: Int,
        raf: RandomAccessFile,
        decompress: Boolean = false,
    ): Boolean {
        val body = response.body ?: return false
        val seg = synchronized(lock) { segments[index] }
        var pos = seg.nextOffset
        raf.seek(pos)
        val buffer = ByteArray(BUFFER_BYTES)
        var moved = false
        val raw = body.byteStream()
        val source = if (decompress) java.util.zip.GZIPInputStream(raw) else raw
        source.use { input ->
            while (!pausedFlag.get() && !stopRequested) {
                val remaining = synchronized(lock) { segments[index].remaining }
                if (remaining <= 0) break
                val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                if (read < 0) break
                if (read == 0) continue
                raf.write(buffer, 0, read)
                pos += read
                moved = true
                synchronized(lock) {
                    val s = segments[index]
                    segments[index] = s.copy(downloaded = s.downloaded + read)
                }
                persistThrottled(rec)
            }
        }
        return moved
    }

    private fun requestBuilder(
        rec: EngineDownload,
        rangeFrom: Long,
        rangeTo: Long,
        ifRange: Boolean,
        validator: String? = null,
    ): Request.Builder {
        val builder = Request.Builder().url(rec.url)
        for ((name, value) in rec.headers) builder.header(name, value)
        // A Range offset addresses the file's own bytes, so the body must arrive
        // unencoded; an explicit identity also keeps OkHttp's transparent gzip out.
        builder.header("Accept-Encoding", "identity")
        if (rangeTo == Long.MAX_VALUE) builder.header("Range", "bytes=$rangeFrom-")
        else builder.header("Range", "bytes=$rangeFrom-$rangeTo")
        if (ifRange && validator != null) builder.header("If-Range", validator)
        return builder
    }

    private fun segmentsCount(): Int = synchronized(lock) { segments.size }

    /** Progress writes are throttled: the store is rewritten whole, so once a second or
     *  every half megabyte is plenty for a list that polls once a second anyway. */
    private fun persistThrottled(rec: EngineDownload) {
        val at = System.currentTimeMillis()
        val due = synchronized(lock) {
            if (at - lastPersistAt < PERSIST_MS && SegmentPlan.downloaded(segments) % PERSIST_BYTES != 0L) {
                false
            } else {
                lastPersistAt = at
                true
            }
        }
        if (due) save(rec.copy(segments = synchronized(lock) { segments.toList() }, updatedAt = at))
    }

    private fun save(rec: EngineDownload) {
        store.put(rec)
        onUpdate(rec)
    }

    private fun now(): Long = System.currentTimeMillis()

    companion object {
        /** DownloadManager's ERROR_CANNOT_RESUME-adjacent codes, reused so the list's
         *  failure text (DownloadText.failure) reads the same for engine downloads. */
        const val REASON_CONNECTION = 1004
        const val REASON_SAVE = 1001
        private const val BUFFER_BYTES = 64 * 1024
        private const val PERSIST_MS = 1_000L
        private const val PERSIST_BYTES = 512L * 1024
    }
}
