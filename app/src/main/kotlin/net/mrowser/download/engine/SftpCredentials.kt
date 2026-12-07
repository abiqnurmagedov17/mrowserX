package net.mrowser.download.engine

import java.util.concurrent.ConcurrentHashMap

/**
 * SFTP passwords, held **in memory only, for the session**: never written to disk,
 * never put on a download record, gone when the process dies. That is deliberate —
 * a paused SFTP download whose process has gone asks for its password again (the
 * record's `needsPassword` flag) rather than keeping a reusable secret in storage.
 * Keyed by server and account, so two downloads from one server share the prompt.
 */
object SftpCredentials {

    private val passwords = ConcurrentHashMap<String, CharArray>()

    fun put(target: SftpTarget, password: CharArray) {
        passwords[key(target)] = password.copyOf()
    }

    fun passwordFor(target: SftpTarget): CharArray? = passwords[key(target)]?.copyOf()

    fun forget(target: SftpTarget) {
        passwords.remove(key(target))?.fill(' ')
    }

    private fun key(target: SftpTarget): String =
        "${target.username}@${target.host}:${target.port}"
}
