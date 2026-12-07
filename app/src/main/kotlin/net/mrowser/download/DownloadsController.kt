package net.mrowser.download

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import net.mrowser.data.Settings
import net.mrowser.download.engine.DownloadProtocol
import net.mrowser.download.engine.EngineDownload
import net.mrowser.download.engine.EngineDownloadStore
import net.mrowser.download.engine.EngineDownloads
import net.mrowser.download.engine.EngineStatus
import net.mrowser.download.engine.SftpCredentials
import net.mrowser.download.engine.SftpUrl
import net.mrowser.download.engine.SpeedMeter

/**
 * Polls `DownloadManager` and turns each answer into a [DownloadsSnapshot] for the chip, the bar
 * ring and the Downloads page. One tick a second on the UI-thread handler, and only while
 * something is downloading or the Downloads page is open; [kick] runs a tick now (a download
 * started, a row hidden, the Activity resumed).
 *
 * The query runs on the UI thread, as the update dialog's poll already does: it is a single
 * cursor over this app's own rows. A query that fails keeps the last snapshot and never prunes —
 * an empty set given to [DownloadsOps.prune] would forget every download's page.
 *
 * `DownloadManager.remove()` deletes the file, so only [remove] reaches it, and only Cancel
 * download and Delete file call that; every "take it off the list" path goes through [hide].
 */
class DownloadsController(
    context: Context,
    private val store: DownloadsRepository,
    private val isPageOpen: () -> Boolean,
    private val onSnapshot: (DownloadsSnapshot) -> Unit,
    private val handler: Handler = Handler(Looper.getMainLooper()),
    private val now: () -> Long = System::currentTimeMillis,
    private val threadsProvider: () -> Int = { Settings.DEFAULT_DOWNLOAD_THREADS },
) {
    private val context = context.applicationContext
    private val speed = DownloadSpeed()

    /** Per-download [SpeedMeter]s for engine rows: the windowed rate over the bytes
     *  actually written, replacing the old EMA for those rows (DownloadManager rows
     *  keep [speed] — the manager reports no better samples to measure). A meter is
     *  dropped whenever its download is not running, so a resume starts a fresh
     *  baseline and never inherits the previous session's bytes as a spike. */
    private val meters = HashMap<Long, SpeedMeter>()

    /**
     * Set by the Activity: asks the user for an SFTP download's password (the one the
     * session no longer holds), then calls the answer with it — or null on cancel.
     * Without it, a resumed SFTP download parks itself as "needs password" instead.
     */
    var sftpPasswordPrompt: ((record: EngineDownload, answer: (CharArray?) -> Unit) -> Unit)? = null

    /** New file downloads run on the app's own engine (multi-threaded, pausable); the
     *  system manager still holds the update channel's APK and older downloads, and the
     *  poll merges both families into one list. */
    private val engineStore = EngineDownloadStore(context)

    /** The last successful DownloadManager answer, so a failed query keeps its rows. */
    private var lastManagerRows: List<DownloadInfo> = emptyList()

    init {
        // A job cannot be running in a fresh process, so a record still saying RUNNING
        // was left by a process that died mid-download: it is paused, and resumable from
        // its saved plan — which is the point of persisting it.
        for (record in engineStore.all()) {
            if (record.status == EngineStatus.RUNNING && !EngineDownloads.isRunning(record.id)) {
                engineStore.put(record.copy(status = EngineStatus.PAUSED, updatedAt = now()))
            }
        }
    }

    /** Active at the previous successful poll, for [DownloadList.justFinished] and `justFailed`. */
    private var previouslyActive: Set<Long> = emptySet()

    /** The rows last shown, for Clear finished. */
    private var lastVisible: List<DownloadInfo> = emptyList()
    private var last: DownloadsSnapshot? = null

    private val tick = Runnable { poll() }

    /** Runs a poll now, replacing one already waiting. */
    fun kick() {
        handler.removeCallbacks(tick)
        poll()
    }

    fun stop() {
        handler.removeCallbacks(tick)
    }

    /**
     * Starts [spec] on the app's own engine — multi-threaded, pausable, resumable —
     * and remembers the page it came from. DownloadManager no longer takes new file
     * downloads; its rows here are older downloads and the update channel's APK.
     */
    fun start(spec: DownloadSpec, pageUrl: String?): Long? {
        val record = EngineDownload(
            id = engineStore.nextId(),
            url = spec.url,
            fileName = spec.fileName,
            mimeType = spec.mimeType,
            headers = spec.headers,
            status = EngineStatus.PENDING,
            protocol = if (SftpUrl.isSftp(spec.url)) DownloadProtocol.SFTP else DownloadProtocol.HTTP,
            updatedAt = now(),
        )
        engineStore.put(record)
        save(DownloadsOps.recordPage(store.get(), record.id, pageUrl))
        startEngine(record)
        kick()
        return record.id
    }

    /**
     * Starts (or resumes) an engine record. An SFTP record whose password the session
     * no longer holds cannot start: [sftpPasswordPrompt] is asked first, and a
     * password given there goes to the session store before the job starts. With no
     * prompt wired, the job itself parks the record as needs-password.
     */
    private fun startEngine(record: EngineDownload) {
        meters.remove(record.id)
        if (record.protocol == DownloadProtocol.SFTP) {
            val target = SftpUrl.parse(record.url)
            val prompt = sftpPasswordPrompt
            if (target != null && SftpCredentials.passwordFor(target) == null && prompt != null) {
                prompt(record) { password ->
                    if (password != null) {
                        SftpCredentials.put(target, password)
                        EngineDownloads.start(
                            context, engineStore, record.copy(needsPassword = false),
                            threadsProvider(),
                        ) { kick() }
                    }
                    kick()
                }
                return
            }
        }
        EngineDownloads.start(context, engineStore, record, threadsProvider()) { kick() }
    }

    /** A new download of the same link with fresh headers; the failed row leaves the list. */
    fun retry(info: DownloadInfo, cookie: String?, userAgent: String?): Long? {
        if (info.engine) {
            // Same record, fresh credentials: the engine continues from the saved plan
            // when the server allows it, and restarts (flagged) when it does not.
            val record = engineStore.get(info.id) ?: return null
            val updated = record.copy(
                headers = DownloadRequest.headers(cookie, userAgent, pageUrl(info.id), info.url),
                updatedAt = now(),
            )
            engineStore.put(updated)
            startEngine(updated)
            kick()
            return info.id
        }
        val spec = DownloadSpec(
            url = info.url,
            // A failed row's name may be the title, without the extension the file needs.
            fileName = DownloadFileName.sanitize(DownloadFileName.withExtension(info.name, info.mimeType, info.url)),
            mimeType = info.mimeType,
            headers = DownloadRequest.headers(cookie, userAgent, pageUrl(info.id), info.url),
        )
        val id = Downloader.enqueue(context, spec) ?: return null
        save(DownloadsOps.retried(store.get(), info.id, id))
        kick()
        return id
    }

    /** Pauses an engine download: the workers stop; the partial file and plan stay. */
    fun pause(id: Long) {
        EngineDownloads.pause(id)
        kick()
    }

    /** Resumes a paused engine download from its saved plan. */
    fun resume(id: Long) {
        val record = engineStore.get(id) ?: return
        if (EngineDownloads.isRunning(id)) return
        startEngine(record)
        kick()
    }

    /** The row for [id] as it stands now, from whichever family owns it. */
    fun freshInfo(id: Long): DownloadInfo? =
        if (id < 0) engineStore.get(id)?.toInfo() else Downloader.query(context, id)?.firstOrNull()

    /** The finished file's URI, from whichever family owns [id]. */
    fun contentUri(id: Long): Uri? =
        if (id < 0) engineStore.get(id)?.let { EngineDownloads.contentUri(it) }
        else Downloader.contentUri(context, id)

    /** Whether the finished file behind [id] is still on the device. */
    fun fileExists(id: Long): Boolean =
        if (id < 0) engineStore.get(id)?.let { EngineDownloads.fileExists(context, it) } ?: false
        else Downloader.fileExists(context, id)

    fun pageUrl(id: Long): String? = store.get().pages[id]

    /** Off the list only: the file and the manager's entry stay. */
    fun hide(ids: Set<Long>) {
        if (ids.isNotEmpty()) save(DownloadsOps.hide(store.get(), ids))
        kick()
    }

    /** Cancel download / Delete file: removes the download and deletes the file too —
     *  `DownloadManager.remove` for manager rows, the engine's own delete for its rows. */
    fun remove(id: Long) {
        if (id < 0) EngineDownloads.delete(context, engineStore, id) else Downloader.remove(context, id)
        kick()
    }

    /** The saved file is gone (a file manager deleted it); the row says so from now on. */
    fun markMissing(id: Long) {
        missing += id
        kick()
    }

    /** Hides every finished or failed row that is showing; active ones stay. */
    fun clearFinished() {
        hide(DownloadActions.clearFinished(lastVisible).ids)
    }

    private fun save(state: DownloadsState) {
        if (state !== store.get()) store.update(state)
    }

    private fun poll() {
        // A manager query that fails keeps its last good rows rather than blanking half
        // the list; the engine's records are read from the store and cannot fail that way.
        Downloader.query(context)?.let { lastManagerRows = it }
        val engineRows = engineStore.all().map { it.toInfo() }
        val all = lastManagerRows + engineRows
        val state = DownloadsOps.prune(store.get(), all.mapTo(HashSet()) { it.id })
        save(state)

        val visible = DownloadList.visible(all, state.hidden)
        val at = now()
        val speeds = HashMap<Long, Long?>()
        val etas = HashMap<Long, Long?>()
        for (info in visible) {
            if (info.engine) {
                if (info.status == DownloadStatus.RUNNING) {
                    // The meter is fed the record's bytes-on-disk (segment progress),
                    // so a retried segment's re-received bytes never count twice.
                    val meter = meters.getOrPut(info.id) { SpeedMeter(now) }
                    meter.add(info.bytesSoFar)
                    speeds[info.id] = meter.speedBytesPerSecond().takeIf { it > 0 }
                    etas[info.id] = if (info.totalBytes > 0) {
                        meter.etaSeconds(info.totalBytes - info.bytesSoFar)
                    } else {
                        null
                    }
                } else {
                    meters.remove(info.id)
                }
            } else if (info.status == DownloadStatus.RUNNING) {
                speeds[info.id] = speed.sample(info.id, info.bytesSoFar, at)
            }
        }
        speed.forget(speeds.keys)

        val finished = DownloadList.justFinished(previouslyActive, visible)
        val failed = DownloadList.justFailed(previouslyActive, visible)
        previouslyActive = visible.filter { it.isActive }.mapTo(HashSet()) { it.id }
        lastVisible = visible

        val rows = visible.map { info ->
            DownloadRows.build(info, state.pages[info.id], speeds[info.id], info.id in missing, at, etas[info.id])
        }
        val snapshot = DownloadsSnapshot(rows, DownloadList.summary(visible), finished, failed)
        last = snapshot
        onSnapshot(snapshot)
        reschedule(snapshot.summary.active)
    }

    private fun reschedule(active: Int) {
        handler.removeCallbacks(tick)
        if (active > 0 || isPageOpen()) handler.postDelayed(tick, POLL_MS)
    }

    companion object {
        const val POLL_MS = 1_000L

        /** Files found deleted; for the process's lifetime, like the player's resume positions. */
        private val missing = HashSet<Long>()
    }
}

/** An engine record as a list row: same shape as a DownloadManager row, flagged so the
 *  row can offer Pause/Resume and the runner can reach the engine's file. */
private fun EngineDownload.toInfo(): DownloadInfo = DownloadInfo(
    id = id,
    name = fileName,
    url = url,
    mimeType = mimeType,
    status = when (status) {
        EngineStatus.PENDING -> DownloadStatus.PENDING
        EngineStatus.RUNNING -> DownloadStatus.RUNNING
        EngineStatus.PAUSED -> DownloadStatus.PAUSED
        EngineStatus.SUCCESSFUL -> DownloadStatus.SUCCESSFUL
        EngineStatus.FAILED -> DownloadStatus.FAILED
    },
    reason = reason,
    bytesSoFar = bytesSoFar,
    totalBytes = totalBytes,
    modifiedAt = updatedAt,
    engine = true,
    restarted = restarted,
    sftp = protocol == DownloadProtocol.SFTP,
    needsPassword = needsPassword,
)
