package net.mrowser.download

enum class DownloadStatus { PENDING, RUNNING, PAUSED, SUCCESSFUL, FAILED }

/**
 * One row of the system DownloadManager, as the list shows it. [reason] is the manager's raw
 * `COLUMN_REASON`; [totalBytes] is -1 while the server has not said how big the file is.
 */
data class DownloadInfo(
    val id: Long,
    val name: String,
    val url: String,
    val mimeType: String?,
    val status: DownloadStatus,
    val reason: Int,
    val bytesSoFar: Long,
    val totalBytes: Long,
    val modifiedAt: Long,
    /** True for a download the app's own engine (download/engine) is fetching, not
     *  DownloadManager: those rows can pause and resume, and their ids are negative. */
    val engine: Boolean = false,
    /** An engine resume the server refused, restarted from zero; the row says so. */
    val restarted: Boolean = false,
    /** An SFTP download (its transfer is SSH-encrypted, like HTTPS). */
    val sftp: Boolean = false,
    /** An SFTP download waiting for its password to be typed again (passwords are
     *  session-only); the row says so, and Resume asks for it. */
    val needsPassword: Boolean = false,
) {
    val isActive: Boolean
        get() = status == DownloadStatus.PENDING || status == DownloadStatus.RUNNING || status == DownloadStatus.PAUSED

    /** Fetched over an encrypted channel (HTTPS, or SFTP): the row shows a lock. */
    val secure: Boolean
        get() = sftp || url.startsWith("https://", ignoreCase = true)
}
