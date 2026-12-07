package net.mrowser.download.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineDownloadJsonTest {

    private fun record() = EngineDownload(
        id = -7,
        url = "https://example.com/file.mp4",
        fileName = "file.mp4",
        mimeType = "video/mp4",
        headers = mapOf("Cookie" to "a=b", "Referer" to "https://example.com/"),
        totalBytes = 1_000_000,
        rangeSupported = false,
        etag = "\"abc123\"",
        lastModified = "Wed, 01 Jan 2025 00:00:00 GMT",
        segments = listOf(Segment(0, 499_999, 500_000), Segment(500_000, 999_999, 12)),
        status = EngineStatus.PAUSED,
        reason = 0,
        restarted = true,
        contentUri = null,
        updatedAt = 42_000,
    )

    @Test fun `a record survives a JSON round trip whole`() {
        val original = record()
        val restored = EngineDownload.fromJson(original.toJson().toString())
        assertEquals(original, restored)
        assertEquals(500_012, restored!!.bytesSoFar)
    }

    @Test fun `defaults fill a sparse record`() {
        val restored = EngineDownload.fromJson("""{"id":-1,"url":"https://x/y","fileName":"y"}""")!!
        assertEquals(-1, restored.totalBytes)
        assertTrue(restored.rangeSupported)
        // A record that lost its status was most likely mid-flight: paused, resumable.
        assertEquals(EngineStatus.PAUSED, restored.status)
        assertTrue(restored.segments.isEmpty())
        assertNull(restored.etag)
        assertNull(restored.contentUri)
        // Records written before SFTP existed carry no protocol: they are HTTP.
        assertEquals(DownloadProtocol.HTTP, restored.protocol)
        assertEquals(false, restored.needsPassword)
    }

    @Test fun `an sftp record survives a round trip`() {
        val original = record().copy(
            url = "sftp://abiq@nas.local:2222/backups/movie.mp4",
            protocol = DownloadProtocol.SFTP,
            needsPassword = true,
        )
        val restored = EngineDownload.fromJson(original.toJson().toString())
        assertEquals(original, restored)
        assertEquals(DownloadProtocol.SFTP, restored!!.protocol)
        assertTrue(restored.needsPassword)
    }

    @Test fun `an unknown protocol reads as http`() {
        val restored = EngineDownload.fromJson(
            """{"id":-1,"url":"https://x/y","fileName":"y","protocol":"GOPHER"}"""
        )!!
        assertEquals(DownloadProtocol.HTTP, restored.protocol)
    }

    @Test fun `garbage is not a record`() {
        assertNull(EngineDownload.fromJson("not json"))
        assertNull(EngineDownload.fromJson("""{"url":"https://x/y"}"""))
    }
}
