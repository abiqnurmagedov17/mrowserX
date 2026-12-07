package net.mrowser.download.engine

/**
 * Pure: the per-segment retry policy — the part of a transfer engine (libcurl's role)
 * that rides out a connection dropping mid-segment. A segment whose connection breaks
 * is re-requested from the byte it had already written (never from its start), at most
 * [MAX_RETRIES] times, with a doubling pause between attempts; only then does the
 * download fail.
 */
object SegmentRetry {

    const val MAX_RETRIES = 3

    /** The pause before retry [retry] (1-based): 500 ms, 1 s, 2 s, capped at 4 s. */
    fun backoffMs(retry: Int): Long {
        val step = (retry - 1).coerceIn(0, 3)
        return BASE_MS * (1 shl step)
    }

    private const val BASE_MS = 500L
}
