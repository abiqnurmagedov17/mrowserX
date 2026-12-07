package net.mrowser.download.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.TlsVersion

/**
 * The running engine jobs, and the file half of an engine download: where the `.part`
 * lives, how a finished file is published into public Downloads, and whether it is
 * still there. [DownloadsController] merges the records this produces with
 * DownloadManager's rows; engine ids are the negative ones (see [EngineDownloadStore]).
 */
object EngineDownloads {

    private const val TAG = "EngineDownloads"

    /**
     * The HTTP engine's shared client — **OpenSSL**'s role in the FDM-style stack.
     * HTTPS runs over Android's Conscrypt (BoringSSL, the OpenSSL fork the platform
     * ships) through OkHttp, pinned to modern TLS: TLS 1.2 and 1.3 only, no legacy
     * versions. The hostname verifier and trust manager are OkHttp's defaults, which
     * are the platform's — certificates are verified against the system store and the
     * host name must match; nothing here trusts-all or pins less.
     */
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectionSpecs(
            listOf(
                ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
                    .tlsVersions(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2)
                    .build(),
                ConnectionSpec.CLEARTEXT,
            )
        )
        .build()

    private val jobs = ConcurrentHashMap<Long, EngineJob>()
    private val main = Handler(Looper.getMainLooper())

    /** Starts [record] (a fresh download or a resume — the record says which, and
     *  its protocol picks the job: HTTP(S) segmented, or SFTP). */
    fun start(
        context: Context,
        store: EngineDownloadStore,
        record: EngineDownload,
        threads: Int,
        onUpdate: (EngineDownload) -> Unit,
    ) {
        if (jobs.containsKey(record.id)) return
        val app = context.applicationContext
        val publish: (EngineDownload, File) -> String? = { rec, part -> publish(app, rec, part) }
        val update: (EngineDownload) -> Unit = { rec -> main.post { onUpdate(rec) } }
        val job: EngineJob = when (record.protocol) {
            DownloadProtocol.SFTP -> SftpDownloader(
                store = store,
                hostKeys = SftpHostKeyStore(app),
                partFile = partFile(app, record.id),
                publish = publish,
                onUpdate = update,
            )
            DownloadProtocol.HTTP -> SegmentedDownloader(
                client = client,
                store = store,
                partFile = partFile(app, record.id),
                threads = threads,
                publish = publish,
                onUpdate = update,
            )
        }
        jobs[record.id] = job
        job.start(record)
        // The registry entry lives only while the job does; the record outlives it.
        Thread({
            job.join(Long.MAX_VALUE)
            jobs.remove(record.id, job)
        }, "engine-watch-${record.id}").apply { isDaemon = true; start() }
    }

    fun isRunning(id: Long): Boolean = jobs.containsKey(id)

    /** Asks the running job to pause; a job that is not running is already persisted. */
    fun pause(id: Long) {
        jobs[id]?.pause()
    }

    /**
     * Cancel / Delete for an engine download: stop the job, then remove the record, the
     * partial file and — for a finished download — the published file itself.
     */
    fun delete(context: Context, store: EngineDownloadStore, id: Long) {
        val app = context.applicationContext
        val job = jobs.remove(id)
        if (job != null) {
            job.cancel()
            job.join(2_000)
        }
        store.get(id)?.let { record ->
            record.contentUri?.let { deletePublished(app, it) }
        }
        partFile(app, id).delete()
        store.remove(id)
    }

    /** The working file: app-specific storage, so it survives the process (and a pause)
     *  without any storage permission, and is published only when complete. */
    fun partFile(context: Context, id: Long): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "downloads")
        return File(dir, "engine_${-id}.part")
    }

    /** A finished download's URI (MediaStore on API 29+, a file URI below it). */
    fun contentUri(record: EngineDownload): Uri? =
        record.contentUri?.let { runCatching { Uri.parse(it) }.getOrNull() }

    fun fileExists(context: Context, record: EngineDownload): Boolean {
        val uri = contentUri(record) ?: return false
        return try {
            when (uri.scheme) {
                "content" ->
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
                "file" -> uri.path?.let { File(it).exists() } ?: false
                else -> false
            }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Moves a completed `.part` into public Downloads and returns its URI. On API 29+
     * that is a MediaStore insert (the file is copied, the caller deletes the part);
     * below it a rename into the public directory, uniquified the way DownloadManager
     * uniquifies, since the storage permission was already granted to start the job.
     */
    private fun publish(context: Context, record: EngineDownload, part: File): String? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            publishMediaStore(context, record, part)
        } else {
            publishLegacy(context, record, part)
        }
    } catch (e: Exception) {
        Log.w(TAG, "publish failed for ${record.fileName}", e)
        null
    }

    @android.annotation.TargetApi(Build.VERSION_CODES.Q)
    private fun publishMediaStore(context: Context, record: EngineDownload, part: File): String? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, record.fileName)
            put(MediaStore.Downloads.MIME_TYPE, record.mimeType ?: "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        try {
            resolver.openOutputStream(uri)?.use { out ->
                part.inputStream().use { it.copyTo(out) }
            } ?: return null
            val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
        return uri.toString()
    }

    @Suppress("DEPRECATION")
    private fun publishLegacy(context: Context, record: EngineDownload, part: File): String? {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists()) dir.mkdirs()
        val target = uniqueFile(dir, record.fileName)
        if (!part.renameTo(target)) {
            part.inputStream().use { input ->
                target.outputStream().use { input.copyTo(it) }
            }
            part.delete()
        }
        return Uri.fromFile(target).toString()
    }

    /** `name`, then `name-1`, `name-2`, … before the extension, as DownloadManager does. */
    private fun uniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var n = 1
        while (candidate.exists()) {
            candidate = File(dir, "$stem-$n$ext")
            n++
        }
        return candidate
    }

    private fun deletePublished(context: Context, uriString: String) {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
        try {
            when (uri.scheme) {
                "content" -> context.contentResolver.delete(uri, null, null)
                "file" -> uri.path?.let { File(it).delete() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "deleting a published file failed", e)
        }
    }
}
