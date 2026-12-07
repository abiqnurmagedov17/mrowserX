package net.mrowser.update

import java.util.concurrent.Executor

/**
 * The update channel's decision path: throttle, fetch, cache, report.
 *
 * No Android imports — the network call, both thread hops and the clock are constructor
 * parameters, the same shape as [net.mrowser.stream.StreamSniffer], so every branch here is
 * unit-tested.
 */
class UpdateController(
    private val store: UpdateStateRepository,
    private val installedVersion: String,
    private val fetch: (installedVersion: String, etag: String?) -> FetchResult,
    private val io: Executor,
    private val main: (Runnable) -> Unit,
    private val now: () -> Long
) {

    /** Cache only — no network, no blocking. Safe to call while laying out the first frame. */
    fun cachedBanner(): Release? =
        UpdateCheckPolicy.bannerFor(installedVersion, store.get().release)

    /**
     * Fires at most once per [UpdateCheckPolicy.CHECK_INTERVAL_MS]. When the check is throttled
     * [onResult] is not called at all — the caller has already drawn [cachedBanner], and calling
     * back with the same answer would only make the line flicker.
     *
     * A failed check deliberately does not bump the timestamp, so a transient outage costs one
     * retry on the next launch rather than a day of silence.
     */
    fun checkIfDue(onResult: (Release?) -> Unit) {
        val state = store.get()
        if (!UpdateCheckPolicy.shouldCheck(now(), state.lastCheckedAt)) return
        io.execute {
            val updated = fetchAndStore(state)
            val banner = UpdateCheckPolicy.bannerFor(installedVersion, (updated ?: state).release)
            main(Runnable { onResult(banner) })
        }
    }

    /** What a check the user asked for found. Unlike the ambient banner, "nothing newer"
     *  and "couldn't check" are answers too — the user is waiting to be told. */
    sealed interface CheckResult {
        data class Available(val release: Release) : CheckResult
        data object UpToDate : CheckResult
        data object Failed : CheckResult
    }

    /**
     * A check the user asked for (the About screen's button): the same fetch, cache and
     * comparison as [checkIfDue], but never throttled — a daily throttle would answer a
     * deliberate press with silence. The result is the fuller [CheckResult], and an
     * [CheckResult.Available] hands the release to the same update dialog the home
     * banner opens; there is no second update path.
     */
    fun checkNow(onResult: (CheckResult) -> Unit) {
        val state = store.get()
        io.execute {
            val updated = fetchAndStore(state)
            val result = when {
                updated == null -> CheckResult.Failed
                else -> UpdateCheckPolicy.bannerFor(installedVersion, updated.release)
                    ?.let { CheckResult.Available(it) } ?: CheckResult.UpToDate
            }
            main(Runnable { onResult(result) })
        }
    }

    /** One fetch + cache write, shared by both checks. Null only when the fetch failed,
     *  in which case nothing is stored and the timestamp is left alone (see [checkIfDue]). */
    private fun fetchAndStore(state: UpdateState): UpdateState? {
        val updated = when (val result = fetch(installedVersion, state.etag)) {
            FetchResult.Failed -> null
            FetchResult.NotModified -> state.copy(lastCheckedAt = now())
            is FetchResult.Body -> state.copy(
                lastCheckedAt = now(),
                etag = result.etag ?: state.etag,
                // A body we cannot read leaves the cache as it was: the last release we did
                // understand is better than none.
                release = ReleaseJson.parse(result.text) ?: state.release
            )
        }
        if (updated != null) store.update(updated)
        return updated
    }
}
