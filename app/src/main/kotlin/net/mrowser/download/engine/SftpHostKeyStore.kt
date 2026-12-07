package net.mrowser.download.engine

import android.content.Context
import android.content.SharedPreferences
import java.security.PublicKey
import net.schmizz.sshj.common.SecurityUtils
import net.schmizz.sshj.transport.verification.HostKeyVerifier

/**
 * The Android half of [SftpHostKeyTrust]: the fingerprints of servers this install
 * has connected to, in SharedPreferences (a fingerprint is not a secret — it is the
 * server's public identity). The first key seen for a host is stored and accepted;
 * a later key that differs is refused, and [SftpDownloader] fails the download with
 * the host-key reason so the row can say the key changed.
 */
class SftpHostKeyStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Set when the last verification refused a changed key; read by the downloader
     *  after a failed connect to tell that failure from a connection error. */
    @Volatile var lastVerdict: SftpHostKeyTrust.Verdict? = null
        private set

    fun verifier(): HostKeyVerifier = object : HostKeyVerifier {
        override fun verify(hostname: String, port: Int, key: PublicKey): Boolean {
            val presented = SecurityUtils.getFingerprint(key)
            val stored = prefs.getString(keyFor(hostname, port), null)
            val verdict = SftpHostKeyTrust.decide(stored, presented)
            lastVerdict = verdict
            if (verdict == SftpHostKeyTrust.Verdict.TRUST_NEW) {
                prefs.edit().putString(keyFor(hostname, port), presented).apply()
            }
            return verdict != SftpHostKeyTrust.Verdict.CHANGED
        }

        override fun findExistingAlgorithms(hostname: String, port: Int): List<String> =
            emptyList()
    }

    private fun keyFor(hostname: String, port: Int) = "$hostname:$port"

    companion object {
        private const val PREFS = "sftp_host_keys"
    }
}
