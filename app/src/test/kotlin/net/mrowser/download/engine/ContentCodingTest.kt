package net.mrowser.download.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentCodingTest {

    @Test fun `gzip is decompressed on the single-stream path`() {
        assertTrue(ContentCoding.shouldDecompress("gzip"))
        assertTrue(ContentCoding.shouldDecompress("GZIP"))
        assertTrue(ContentCoding.shouldDecompress(" gzip "))
        assertTrue(ContentCoding.shouldDecompress("br, gzip"))
    }

    @Test fun `anything else is left as it arrives`() {
        assertFalse(ContentCoding.shouldDecompress(null))
        assertFalse(ContentCoding.shouldDecompress(""))
        assertFalse(ContentCoding.shouldDecompress("identity"))
        assertFalse(ContentCoding.shouldDecompress("deflate"))
        assertFalse(ContentCoding.shouldDecompress("xgzip"))
    }
}

class SegmentRetryTest {

    @Test fun `three retries with a doubling pause`() {
        assertEquals(500, SegmentRetry.backoffMs(1))
        assertEquals(1_000, SegmentRetry.backoffMs(2))
        assertEquals(2_000, SegmentRetry.backoffMs(3))
        assertEquals(3, SegmentRetry.MAX_RETRIES)
    }

    @Test fun `the pause is capped`() {
        assertEquals(4_000, SegmentRetry.backoffMs(4))
        assertEquals(4_000, SegmentRetry.backoffMs(30))
        assertEquals(500, SegmentRetry.backoffMs(0))
    }
}
