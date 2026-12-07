package net.mrowser.download.engine

/**
 * Pure: an `sftp://` link, parsed by hand (no `android.net.Uri`, so it is testable on
 * the JVM). The shape is the RFC 1738 one browsers and file managers share:
 *
 *     sftp://user[:password]@host[:port]/path/to/file
 *
 * A password in the link is honoured (it is the user's own link), but a download
 * started from the address bar never puts one there — the credential dialog asks, and
 * the password lives only in [SftpCredentials]' session memory.
 */
data class SftpTarget(
    val host: String,
    val port: Int,
    val username: String?,
    val password: String?,
    val path: String,
    val fileName: String,
) {
    /** The link as it is stored on a download record: never carrying a password. */
    fun toUrl(): String {
        val user = username?.let { "${SftpUrl.percentEncode(it)}@" } ?: ""
        val hostPart = if (host.contains(':')) "[$host]" else host
        val portPart = if (port == SftpUrl.DEFAULT_PORT) "" else ":$port"
        return "sftp://$user$hostPart$portPart$path"
    }
}

object SftpUrl {

    const val DEFAULT_PORT = 22

    fun isSftp(url: String): Boolean = url.startsWith("sftp://", ignoreCase = true)

    /** The parsed target, or null when [url] is not a usable sftp link to a file:
     *  no host, a bad port, or no file name (a directory, or the server's root). */
    fun parse(url: String): SftpTarget? {
        if (!isSftp(url)) return null
        val rest = url.substring("sftp://".length)
        val slash = rest.indexOf('/')
        if (slash < 0) return null
        val authority = rest.substring(0, slash)
        val rawPath = rest.substring(slash)
        if (authority.isEmpty() || rawPath.length < 2) return null

        val userinfo = authority.substringBeforeLast('@', "")
        val hostPort = if ('@' in authority) authority.substringAfterLast('@') else authority
        val username = userinfo.substringBefore(':').takeIf { userinfo.isNotEmpty() }
            ?.let { percentDecode(it) }?.ifBlank { null }
        val password = if (':' in userinfo) percentDecode(userinfo.substringAfter(':')).ifBlank { null } else null

        val host: String
        val port: Int
        if (hostPort.startsWith("[")) {
            val close = hostPort.indexOf(']')
            if (close < 0) return null
            host = hostPort.substring(1, close)
            val tail = hostPort.substring(close + 1)
            port = if (tail.isEmpty()) DEFAULT_PORT
            else tail.removePrefix(":").toIntOrNull() ?: return null
        } else {
            host = hostPort.substringBefore(':')
            port = if (':' in hostPort) hostPort.substringAfter(':').toIntOrNull() ?: return null
            else DEFAULT_PORT
        }
        if (host.isBlank() || port !in 1..65535) return null

        val path = percentDecode(rawPath)
        val fileName = path.substringAfterLast('/').ifBlank { return null }
        return SftpTarget(host, port, username, password, path, fileName)
    }

    /** Percent-encodes the characters a userinfo cannot carry raw. */
    internal fun percentEncode(value: String): String {
        val out = StringBuilder()
        for (c in value) {
            when (c) {
                '@', ':', '/', '%', ' ' -> out.append('%').append(c.code.toString(16).uppercase().padStart(2, '0'))
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    /** Decodes `%XX` escapes; a malformed escape is kept as it stands. */
    private fun percentDecode(value: String): String {
        if ('%' !in value) return value
        val bytes = ArrayList<Byte>(value.length)
        var i = 0
        while (i < value.length) {
            val c = value[i]
            val decoded = if (c == '%' && i + 2 <= value.lastIndex) {
                value.substring(i + 1, i + 3).toIntOrNull(16)
            } else {
                null
            }
            if (decoded != null) {
                bytes.add(decoded.toByte())
                i += 3
            } else {
                for (b in c.toString().toByteArray(Charsets.UTF_8)) bytes.add(b)
                i++
            }
        }
        return bytes.toByteArray().toString(Charsets.UTF_8)
    }
}

/**
 * Pure: the trust decision for a server's host key — trust on first use. The first
 * key a server presents is accepted and its fingerprint remembered; the same key
 * later is trusted silently; a *different* key is refused, because the server (or
 * the path to it) is not the one the user first connected to.
 */
object SftpHostKeyTrust {

    enum class Verdict { TRUST_NEW, TRUSTED, CHANGED }

    fun decide(storedFingerprint: String?, presentedFingerprint: String): Verdict = when {
        storedFingerprint == null -> Verdict.TRUST_NEW
        storedFingerprint == presentedFingerprint -> Verdict.TRUSTED
        else -> Verdict.CHANGED
    }
}
