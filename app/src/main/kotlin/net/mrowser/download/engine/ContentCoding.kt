package net.mrowser.download.engine

/**
 * Pure: the engine's content-coding decisions — the zlib role of the download stack.
 *
 * A `Range` offset addresses the file's own bytes, so a ranged (segmented) transfer
 * must never be content-encoded: segment requests send `Accept-Encoding: identity`,
 * and OkHttp's transparent gzip stays out of the way because a request that carries a
 * Range (or an explicit Accept-Encoding) is never transparently decompressed.
 *
 * The single-stream path is the opposite case. It takes a whole 200 body, so a server
 * that answers it with `Content-Encoding: gzip` (the platform's zlib, via
 * [java.util.zip.GZIPInputStream]) is decompressed on the fly: the bytes counted,
 * written and shown as progress are the file's real bytes, and the probe treats a
 * gzipped response's Content-Length as unknown — it measures the compressed stream,
 * not the file.
 */
object ContentCoding {

    /** True when the response's `Content-Encoding` lists gzip (alone or among others). */
    fun shouldDecompress(contentEncoding: String?): Boolean =
        contentEncoding
            ?.split(',')
            ?.any { it.trim().equals("gzip", ignoreCase = true) } == true
}
