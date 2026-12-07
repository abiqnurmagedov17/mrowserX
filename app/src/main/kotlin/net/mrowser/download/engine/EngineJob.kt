package net.mrowser.download.engine

/**
 * One running engine download, whichever protocol fetches it: [SegmentedDownloader]
 * for HTTP(S), [SftpDownloader] for SFTP. [EngineDownloads] holds the registry.
 * Pause is cooperative — the job persists itself as PAUSED and ends; resume is a new
 * job over the saved record.
 */
interface EngineJob {
    fun start(record: EngineDownload)
    fun pause()
    fun cancel()
    fun join(timeoutMs: Long)
}
