package net.mrowser.download.engine

/**
 * Pure planning for the segmented download engine: how a file's bytes split into Range
 * segments, how a saved plan resumes, and when a server's answer means ranges cannot be
 * used at all. No I/O here — [SegmentedDownloader] carries the bytes.
 */

/** One byte range of the file, [start]..[endInclusive], with how much of it is on disk. */
data class Segment(val start: Long, val endInclusive: Long, val downloaded: Long = 0) {
    val size: Long get() = if (endInclusive < start) 0 else endInclusive - start + 1
    val remaining: Long get() = (size - downloaded).coerceAtLeast(0)
    val complete: Boolean get() = remaining == 0L

    /** The absolute offset the next byte of this segment lands at. */
    val nextOffset: Long get() = start + downloaded
}

object SegmentPlan {

    /** Files smaller than this are fetched in one stream whatever the thread setting says:
     *  the extra connections would cost more than they save. */
    const val MIN_SEGMENT_BYTES = 256L * 1024

    /**
     * Splits [totalBytes] into at most [threads] contiguous segments, sizes differing by at
     *  most one byte. A total of 0 (or fewer threads than 2, or a file under the segment
     *  floor) plans a single segment covering what is known; an unknown total (negative)
     *  plans one open-ended segment ending at [Long.MAX_VALUE].
     */
    fun plan(totalBytes: Long, threads: Int): List<Segment> {
        if (totalBytes < 0) return listOf(Segment(0, Long.MAX_VALUE))
        if (totalBytes == 0L) return listOf(Segment(0, -1))
        val wanted = threads.coerceAtLeast(1)
        val bySize = (totalBytes / MIN_SEGMENT_BYTES).toInt().coerceAtLeast(1)
        val count = minOf(wanted, bySize, Int.MAX_VALUE)
        if (count <= 1) return listOf(Segment(0, totalBytes - 1))
        val base = totalBytes / count
        val extra = (totalBytes % count).toInt()
        val out = ArrayList<Segment>(count)
        var start = 0L
        for (i in 0 until count) {
            val size = base + if (i < extra) 1 else 0
            out += Segment(start, start + size - 1)
            start += size
        }
        return out
    }

    /**
     * The plan a resume continues with: the saved segments, their progress kept, re-split
     * only where the saved plan is unusable for [totalBytes] (a different length than the
     * probe just reported, or segments that do not tile the file). A re-split keeps no
     * progress — the caller treats that as a restart.
     */
    fun resumePlan(saved: List<Segment>, totalBytes: Long, threads: Int): List<Segment> {
        if (saved.isEmpty() || totalBytes <= 0) return plan(totalBytes, threads)
        if (!tiles(saved, totalBytes)) return plan(totalBytes, threads)
        return saved.map { it.copy(downloaded = it.downloaded.coerceIn(0, it.size)) }
    }

    /** True when [segments] cover 0..[totalBytes]-1 exactly, in order, with no gaps. */
    fun tiles(segments: List<Segment>, totalBytes: Long): Boolean {
        if (segments.isEmpty()) return false
        var next = 0L
        for (s in segments) {
            if (s.start != next || s.endInclusive < s.start) return false
            next = s.endInclusive + 1
        }
        return next == totalBytes
    }

    /** Total bytes on disk across a plan. */
    fun downloaded(segments: List<Segment>): Long = segments.sumOf { it.downloaded }
}

/** What a server's response to a ranged request says about continuing with ranges. */
enum class RangeVerdict {
    /** 206 with a Content-Range matching the request: ranges work as asked. */
    RANGED,

    /** The server ignored the Range (200) or answered a different range: it cannot resume. */
    NOT_RANGED,

    /** The validator (ETag / Last-Modified) changed under an If-Range request: the file on
     *  the server is not the file the saved bytes came from. */
    VALIDATOR_CHANGED,
}

object RangeDecision {

    /**
     * Judges a response to a `Range: bytes=<from>-…` request (with `If-Range` when
     * [ifRangeSent]). [contentRange] is the response's Content-Range header, whose start
     * must equal [requestedFrom] for the bytes to line up with the saved ones.
     */
    fun judge(
        statusCode: Int,
        contentRange: String?,
        requestedFrom: Long,
        ifRangeSent: Boolean,
    ): RangeVerdict = when {
        statusCode == 206 -> {
            val start = contentRangeStart(contentRange)
            if (start == requestedFrom) RangeVerdict.RANGED else RangeVerdict.NOT_RANGED
        }
        // A 200 to an If-Range request whose validator no longer matches is defined
        // behaviour (RFC 9110): the server sends the whole current file instead.
        statusCode == 200 && ifRangeSent -> RangeVerdict.VALIDATOR_CHANGED
        else -> RangeVerdict.NOT_RANGED
    }

    /** Whether a probe response advertises range support at all. */
    fun probeSaysRanges(statusCode: Int, contentRange: String?, acceptRanges: String?): Boolean =
        (statusCode == 206 && contentRangeStart(contentRange) == 0L) ||
            (statusCode == 200 && acceptRanges?.contains("bytes", ignoreCase = true) == true)

    /** The start offset of a `bytes 0-99/1234` Content-Range, or null when unparseable. */
    fun contentRangeStart(contentRange: String?): Long? {
        val value = contentRange?.trim() ?: return null
        if (!value.startsWith("bytes ", ignoreCase = true)) return null
        return value.substring(6).substringBefore('-').trim().toLongOrNull()
    }

    /** The total length of a `bytes 0-99/1234` Content-Range; null for `*` or unparseable. */
    fun contentRangeTotal(contentRange: String?): Long? {
        val value = contentRange?.trim() ?: return null
        return value.substringAfter('/', "").trim().toLongOrNull()
    }
}
