package net.mrowser.download.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SftpUrlTest {

    @Test fun `a full link parses`() {
        val t = SftpUrl.parse("sftp://abiq:secret@files.example.com:2222/backups/movie.mp4")!!
        assertEquals("files.example.com", t.host)
        assertEquals(2222, t.port)
        assertEquals("abiq", t.username)
        assertEquals("secret", t.password)
        assertEquals("/backups/movie.mp4", t.path)
        assertEquals("movie.mp4", t.fileName)
    }

    @Test fun `defaults are port 22 and no credentials`() {
        val t = SftpUrl.parse("sftp://nas.local/share/file.zip")!!
        assertEquals(22, t.port)
        assertNull(t.username)
        assertNull(t.password)
    }

    @Test fun `percent escapes decode in user, password and path`() {
        val t = SftpUrl.parse("sftp://user%40corp:p%40ss@host/my%20file.bin")!!
        assertEquals("user@corp", t.username)
        assertEquals("p@ss", t.password)
        assertEquals("/my file.bin", t.path)
        assertEquals("my file.bin", t.fileName)
    }

    @Test fun `a bracketed ipv6 host parses`() {
        val t = SftpUrl.parse("sftp://root@[2001:db8::10]:2200/etc/hosts")!!
        assertEquals("2001:db8::10", t.host)
        assertEquals(2200, t.port)
        assertEquals("hosts", t.fileName)
    }

    @Test fun `unusable links are refused`() {
        assertNull(SftpUrl.parse("https://example.com/file.zip"))
        assertNull(SftpUrl.parse("sftp://"))
        assertNull(SftpUrl.parse("sftp://host")) // no path at all
        assertNull(SftpUrl.parse("sftp://host/")) // the root is not a file
        assertNull(SftpUrl.parse("sftp://host/dir/")) // a directory is not a file
        assertNull(SftpUrl.parse("sftp://host:notaport/file"))
        assertNull(SftpUrl.parse("sftp://host:0/file"))
        assertNull(SftpUrl.parse("sftp://:22/file"))
    }

    @Test fun `isSftp is scheme-only and case-insensitive`() {
        assertTrue(SftpUrl.isSftp("sftp://host/file"))
        assertTrue(SftpUrl.isSftp("SFTP://host/file"))
        assertFalse(SftpUrl.isSftp("https://host/file"))
        assertFalse(SftpUrl.isSftp("sftp:file"))
    }

    @Test fun `the stored link never carries the password`() {
        val t = SftpUrl.parse("sftp://abiq:secret@files.example.com:2222/a/b.bin")!!
        val stored = t.copy(password = null).toUrl()
        assertEquals("sftp://abiq@files.example.com:2222/a/b.bin", stored)
        // …and the stored link parses back to the same target.
        val back = SftpUrl.parse(stored)!!
        assertEquals(t.host, back.host)
        assertEquals(t.port, back.port)
        assertEquals(t.username, back.username)
        assertEquals(t.path, back.path)
        assertNull(back.password)
    }

    @Test fun `the default port is left out of the stored link`() {
        val t = SftpUrl.parse("sftp://u@h:22/f.bin")!!
        assertEquals("sftp://u@h/f.bin", t.toUrl())
    }
}

class SftpHostKeyTrustTest {

    @Test fun `the first key is trusted and remembered`() {
        assertEquals(
            SftpHostKeyTrust.Verdict.TRUST_NEW,
            SftpHostKeyTrust.decide(null, "SHA256:aaa"),
        )
    }

    @Test fun `the same key is trusted`() {
        assertEquals(
            SftpHostKeyTrust.Verdict.TRUSTED,
            SftpHostKeyTrust.decide("SHA256:aaa", "SHA256:aaa"),
        )
    }

    @Test fun `a different key is refused`() {
        assertEquals(
            SftpHostKeyTrust.Verdict.CHANGED,
            SftpHostKeyTrust.decide("SHA256:aaa", "SHA256:bbb"),
        )
    }
}
