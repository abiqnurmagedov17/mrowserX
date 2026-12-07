package net.mrowser.download.engine

/**
 * Pure: an accurate download rate from the bytes actually written to the file.
 *
 * The old list speed was an exponential average (alpha 0.3) of poll-to-poll deltas: it
 * lagged behind reality, kept reporting a rate after the bytes stopped, and — worst on
 * a resume — folded the bytes a previous session had already fetched into the new
 * session's rate. This meter instead keeps the samples of the last [windowMs] and
 * divides the bytes that moved inside the window by the time they took:
 *
 *     speed = (newest bytes − oldest bytes in window) / (newest time − oldest time)
 *
 * Samples are **cumulative bytes written to the `.part` file** (the engine's segment
 * progress), never network bytes: a segment retried mid-flight re-receives bytes the
 * meter never sees twice, because only what lands on disk advances the count. The
 * clock is injected so the whole behaviour is unit-testable.
 *
 * [reset] starts a fresh baseline — the caller resets on start / resume / restart, so
 * bytes fetched by an earlier session never inflate the new rate.
 */
class SpeedMeter(
    private val nowMs: () -> Long,
    private val windowMs: Long = DEFAULT_WINDOW_MS,
) {
    private data class Sample(val atMs: Long, val bytes: Long)

    private val samples = ArrayDeque<Sample>()

    /** Feeds the cumulative bytes written so far. A count that goes backwards without a
     *  [reset] (a restart the caller did not announce) drops the old baseline rather
     *  than reporting a nonsense rate. */
    @Synchronized
    fun add(totalBytesWritten: Long) {
        val at = nowMs()
        val last = samples.lastOrNull()
        if (last != null && totalBytesWritten < last.bytes) samples.clear()
        if (last == null || last.atMs != at || last.bytes != totalBytesWritten) {
            samples.addLast(Sample(at, totalBytesWritten))
        }
        prune(at)
    }

    /** Bytes per second over the window; 0 while fewer than two samples span it, or
     *  once nothing in the window moved (a stall reads 0 after the window passes). */
    @Synchronized
    fun speedBytesPerSecond(): Long {
        val at = nowMs()
        prune(at)
        if (samples.size < 2) return 0
        val first = samples.first()
        val last = samples.last()
        val elapsed = last.atMs - first.atMs
        if (elapsed <= 0) return 0
        val moved = last.bytes - first.bytes
        if (moved <= 0) return 0
        return moved * 1_000 / elapsed
    }

    /** Seconds until [remainingBytes] are fetched at the current rate, rounded up;
     *  null while the rate is 0 (or the remaining count is unknown). */
    fun etaSeconds(remainingBytes: Long): Long? {
        if (remainingBytes < 0) return null
        val speed = speedBytesPerSecond()
        if (speed <= 0) return null
        if (remainingBytes == 0L) return 0
        return (remainingBytes + speed - 1) / speed
    }

    /** Drops every sample: the next [add] is the new baseline. */
    @Synchronized
    fun reset() {
        samples.clear()
    }

    private fun prune(atMs: Long) {
        val cutoff = atMs - windowMs
        while (samples.size > 0 && samples.first().atMs < cutoff) samples.removeFirst()
    }

    companion object {
        const val DEFAULT_WINDOW_MS = 3_000L
    }
}
