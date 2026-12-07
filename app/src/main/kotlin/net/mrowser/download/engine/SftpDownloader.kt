package net.mrowser.download.engine

import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.atomic.AtomicBoolean
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.sftp.OpenMode
import net.schmizz.sshj.userauth.UserAuthException

/**
 * One SFTP download job — **libssh2**'s role in the FDM-style stack, played by sshj
 * (a JVM SSH implementation; there is no native libssh2 in an Android app). Single
 * stream — SFTP has no parallel-range idiom worth having — but a real resume: the
 * protocol reads at an offset, so a paused download continues from the byte already
 * in its `.part` file, and the plan is the same one-segment [Segment] the HTTP
 * engine persists, in the same record, so pause/resume/list behaviour is shared.
 *
 * The password comes from [SftpCredentials] (session memory only). A job started
 * without one — a resume after the process died — saves itself PAUSED with
 * `needsPassword` set and ends; the row then asks, through Resume, for the password
 * again. The host key is verified by [SftpHostKeyStore]'s trust-on-first-use: a
 * changed key fails the download rather than connecting anywhere new.
 */
class SftpDownloader(
    private val store: EngineDownloadStore,
    private val hostKeys: SftpHostKeyStore,
    private val partFile: File,
    private val publish: (EngineDownload, File) -> String?,
    private val onUpdate: (EngineDownload) -> Unit,
) : EngineJob {

    @Volatile private var stopRequested = false
    private val pausedFlag = AtomicBoolean(false)
    private var jobThread: Thread? = null
    private var lastPersistAt = 0L

    override fun start(record: EngineDownload) {
        jobThread = Thread({ run(record) }, "engine-sftp-${record.id}").apply {
            isDaemon = true
            start()
        }
    }

    override fun pause() {
        pausedFlag.set(true)
    }

    override fun cancel() {
        stopRequested = true
        pausedFlag.set(true)
    }

    override fun join(timeoutMs: Long) {
        jobThread?.join(timeoutMs)
    }

    private fun run(record: EngineDownload) {
        var rec = record.copy(needsPassword = false, updatedAt = now())
        val target = SftpUrl.parse(rec.url)
        if (target == null || target.username.isNullOrBlank()) {
            save(rec.copy(status = EngineStatus.FAILED, reason = SegmentedDownloader.REASON_CONNECTION))
            return
        }
        // A password in the link itself seeds the session store; the dialog's does not
        // need to, it was put there before the job started.
        target.password?.let { SftpCredentials.put(target, it.toCharArray()) }
        val password = SftpCredentials.passwordFor(target)
        if (password == null) {
            // Nothing to sign in with: wait, visibly, for Resume to ask for it.
            save(rec.copy(status = EngineStatus.PAUSED, needsPassword = true))
            return
        }
        save(rec.copy(status = EngineStatus.RUNNING))
        try {
            fetch(rec, target, password)
        } catch (e: UserAuthException) {
            if (!stopRequested) {
                SftpCredentials.forget(target)
                save(rec.copy(status = EngineStatus.FAILED, reason = REASON_AUTH, updatedAt = now()))
            }
        } catch (e: Exception) {
            if (!stopRequested && !pausedFlag.get()) {
                val reason = if (hostKeys.lastVerdict == SftpHostKeyTrust.Verdict.CHANGED) {
                    REASON_HOST_KEY_CHANGED
                } else {
                    SegmentedDownloader.REASON_CONNECTION
                }
                save(rec.copy(status = EngineStatus.FAILED, reason = reason, updatedAt = now()))
            }
        } finally {
            password.fill(' ')
        }
    }

    private fun fetch(rec: EngineDownload, target: SftpTarget, password: CharArray) {
        val client = SSHClient()
        try {
            client.addHostKeyVerifier(hostKeys.verifier())
            client.connectTimeout = CONNECT_TIMEOUT_MS
            client.timeout = READ_TIMEOUT_MS
            client.connect(target.host, target.port)
            // run() has already refused a target without a username.
            client.authPassword(checkNotNull(target.username), String(password))
            val sftp = client.newSFTPClient()
            try {
                val total = sftp.stat(target.path).size
                var current = rec.copy(totalBytes = total, rangeSupported = true)
                var downloaded = if (partFile.exists()) partFile.length() else 0L
                if (downloaded > total) {
                    // The file on the server shrank under the saved bytes: start over.
                    partFile.delete()
                    downloaded = 0
                    current = current.copy(restarted = rec.bytesSoFar > 0)
                }
                current = current.copy(segments = listOf(Segment(0, total - 1, downloaded)))
                save(current)

                partFile.parentFile?.mkdirs()
                val remote = sftp.open(target.path, setOf(OpenMode.READ))
                try {
                    RandomAccessFile(partFile, "rw").use { raf ->
                        raf.seek(downloaded)
                        val buffer = ByteArray(BUFFER_BYTES)
                        while (!pausedFlag.get() && !stopRequested && downloaded < total) {
                            val read = remote.read(
                                downloaded, buffer, 0,
                                minOf(buffer.size.toLong(), total - downloaded).toInt(),
                            )
                            if (read < 0) break // EOF early: the check below fails it
                            if (read == 0) continue
                            raf.write(buffer, 0, read)
                            downloaded += read
                            current = current.copy(
                                segments = listOf(Segment(0, total - 1, downloaded))
                            )
                            persistThrottled(current)
                        }
                    }
                } finally {
                    runCatching { remote.close() }
                }

                when {
                    stopRequested -> Unit // the caller deletes the record
                    pausedFlag.get() -> save(current.copy(status = EngineStatus.PAUSED, updatedAt = now()))
                    downloaded >= total -> finish(current)
                    else -> save(
                        current.copy(
                            status = EngineStatus.FAILED,
                            reason = SegmentedDownloader.REASON_CONNECTION,
                            updatedAt = now(),
                        )
                    )
                }
            } finally {
                runCatching { sftp.close() }
            }
        } finally {
            runCatching { client.disconnect() }
            runCatching { client.close() }
        }
    }

    /** Publishes the completed file and records where it landed (as the HTTP engine). */
    private fun finish(rec: EngineDownload) {
        val uri = publish(rec, partFile)
        if (uri == null) {
            save(rec.copy(status = EngineStatus.FAILED, reason = SegmentedDownloader.REASON_SAVE, updatedAt = now()))
            return
        }
        if (partFile.exists()) partFile.delete() // a copy was published (MediaStore path)
        save(rec.copy(status = EngineStatus.SUCCESSFUL, contentUri = uri, updatedAt = now()))
    }

    /** Progress writes are throttled like the HTTP engine's: the record is rewritten
     *  whole, and the list polls once a second anyway. */
    private fun persistThrottled(rec: EngineDownload) {
        val at = System.currentTimeMillis()
        if (at - lastPersistAt < PERSIST_MS && rec.bytesSoFar % PERSIST_BYTES != 0L) return
        lastPersistAt = at
        save(rec.copy(updatedAt = at))
    }

    private fun save(rec: EngineDownload) {
        store.put(rec)
        onUpdate(rec)
    }

    private fun now(): Long = System.currentTimeMillis()

    companion object {
        /** DownloadText.failure words for the SFTP-only failures. */
        const val REASON_HOST_KEY_CHANGED = 3001
        const val REASON_AUTH = 3002

        private const val BUFFER_BYTES = 64 * 1024
        private const val PERSIST_MS = 1_000L
        private const val PERSIST_BYTES = 512L * 1024
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
    }
}
