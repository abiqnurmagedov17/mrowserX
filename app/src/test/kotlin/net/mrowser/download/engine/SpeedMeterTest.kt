package net.mrowser.download.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeedMeterTest {

    /** A meter on a hand-driven clock. */
    private class Clock(var at: Long = 0) {
        val meter = SpeedMeter({ at }, windowMs = 3_000)

        fun feed(atMs: Long, bytes: Long) {
            at = atMs
            meter.add(bytes)
        }
    }

    @Test fun `no speed until two samples span the window`() {
        val c = Clock()
        assertEquals(0, c.meter.speedBytesPerSecond())
        c.feed(0, 0)
        assertEquals(0, c.meter.speedBytesPerSecond())
        c.feed(1_000, 500)
        assertEquals(500, c.meter.speedBytesPerSecond())
    }

    @Test fun `a constant rate reads exactly`() {
        val c = Clock()
        // 2,000 bytes a second, sampled every half second for four seconds.
        for (i in 0..8) c.feed(i * 500L, i * 1_000L)
        assertEquals(2_000, c.meter.speedBytesPerSecond())
    }

    @Test fun `only the window counts, not the whole history`() {
        val c = Clock()
        // Fast for the first second, then 1,000 B/s: once the fast second has slid
        // out of the 3 s window, the rate is the slow one, exactly.
        c.feed(0, 0)
        c.feed(1_000, 100_000)
        c.feed(2_000, 101_000)
        c.feed(3_000, 102_000)
        c.feed(4_000, 103_000)
        assertEquals(1_000, c.meter.speedBytesPerSecond())
    }

    @Test fun `a stall decays to zero once the window passes`() {
        val c = Clock()
        c.feed(0, 0)
        c.feed(1_000, 10_000)
        assertEquals(10_000, c.meter.speedBytesPerSecond())
        // The bytes stop; polls keep arriving with the same count. While the burst
        // is still inside the window the rate is its average over the window…
        c.feed(2_000, 10_000)
        c.feed(3_000, 10_000)
        assertEquals(3_333, c.meter.speedBytesPerSecond())
        // …and once it has slid out, nothing in the window moved: zero.
        c.feed(4_000, 10_000)
        assertEquals(0, c.meter.speedBytesPerSecond())
    }

    @Test fun `silence after movement reads zero once the window has passed`() {
        val c = Clock()
        c.feed(0, 0)
        c.feed(1_000, 10_000)
        c.at = 10_000 // no further samples at all
        assertEquals(0, c.meter.speedBytesPerSecond())
    }

    @Test fun `a reset on resume keeps the old bytes out of the rate`() {
        val c = Clock()
        c.feed(0, 0)
        c.feed(1_000, 50_000) // the first session fetched fast
        c.meter.reset()
        // The resumed session starts from the 500,000 already on disk and adds
        // 1,000 B/s of its own: the rate is 1,000, not a spike from the old bytes.
        c.feed(2_000, 500_000)
        c.feed(3_000, 501_000)
        c.feed(4_000, 502_000)
        assertEquals(1_000, c.meter.speedBytesPerSecond())
    }

    @Test fun `bytes going backwards without a reset drop the baseline`() {
        val c = Clock()
        c.feed(0, 0)
        c.feed(1_000, 10_000)
        c.feed(2_000, 100) // a restart the caller did not announce
        assertEquals(0, c.meter.speedBytesPerSecond())
        c.feed(3_000, 1_100)
        assertEquals(1_000, c.meter.speedBytesPerSecond())
    }

    @Test fun `eta is the remaining bytes at the current rate`() {
        val c = Clock()
        c.feed(0, 0)
        c.feed(1_000, 2_000)
        assertEquals(5L, c.meter.etaSeconds(10_000))
        assertEquals(1L, c.meter.etaSeconds(1)) // rounded up, never zero while bytes remain
        assertEquals(0L, c.meter.etaSeconds(0))
    }

    @Test fun `eta is null while the rate is unknown`() {
        val c = Clock()
        assertNull(c.meter.etaSeconds(10_000))
        c.feed(0, 0)
        assertNull(c.meter.etaSeconds(10_000))
        assertNull(c.meter.etaSeconds(-1))
    }
}
