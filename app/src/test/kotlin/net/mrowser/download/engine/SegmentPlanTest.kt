package net.mrowser.download.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmentPlanTest {

    @Test fun `plan tiles the file exactly`() {
        for (total in listOf(1L, 100L, 1_000_003L, 50_000_000L)) {
            for (threads in listOf(1, 2, 4, 8)) {
                val plan = SegmentPlan.plan(total, threads)
                assertTrue("total=$total threads=$threads", SegmentPlan.tiles(plan, total))
                assertEquals(total, plan.sumOf { it.size })
            }
        }
    }

    @Test fun `plan respects the thread count and the segment floor`() {
        assertEquals(4, SegmentPlan.plan(10_000_000, 4).size)
        assertEquals(8, SegmentPlan.plan(10_000_000, 8).size)
        // Under the floor, and with one thread, a single segment whatever is asked.
        assertEquals(1, SegmentPlan.plan(100_000, 8).size)
        assertEquals(1, SegmentPlan.plan(10_000_000, 1).size)
        // 300 KB fits only one 256 KB segment.
        assertEquals(1, SegmentPlan.plan(300_000, 8).size)
        assertEquals(2, SegmentPlan.plan(600_000, 8).size)
    }

    @Test fun `unknown and empty totals plan a single segment`() {
        val unknown = SegmentPlan.plan(-1, 4)
        assertEquals(1, unknown.size)
        assertEquals(Long.MAX_VALUE, unknown[0].endInclusive)
        assertEquals(listOf(Segment(0, -1)), SegmentPlan.plan(0, 4))
    }

    @Test fun `segment offsets follow progress`() {
        val s = Segment(100, 199, downloaded = 30)
        assertEquals(100, s.size)
        assertEquals(70, s.remaining)
        assertEquals(130, s.nextOffset)
        assertFalse(s.complete)
        assertTrue(Segment(100, 199, downloaded = 100).complete)
    }

    @Test fun `resume keeps a tiling plan and its progress`() {
        val saved = SegmentPlan.plan(1_000_000, 4).mapIndexed { i, s ->
            if (i == 0) s.copy(downloaded = s.size) else if (i == 1) s.copy(downloaded = 10) else s
        }
        val resumed = SegmentPlan.resumePlan(saved, 1_000_000, 4)
        assertEquals(saved, resumed)
        assertEquals(saved[0].size + 10, SegmentPlan.downloaded(resumed))
    }

    @Test fun `resume re-plans when the saved segments do not tile the total`() {
        val saved = SegmentPlan.plan(1_000_000, 4)
        val resumed = SegmentPlan.resumePlan(saved, 2_000_000, 4)
        assertTrue(SegmentPlan.tiles(resumed, 2_000_000))
        assertEquals(0, SegmentPlan.downloaded(resumed))
    }

    @Test fun `resume clamps progress beyond a segment size`() {
        val saved = listOf(Segment(0, 99, downloaded = 500))
        assertEquals(100, SegmentPlan.resumePlan(saved, 100, 1)[0].downloaded)
    }

    @Test fun `judge accepts only a matching 206`() {
        assertEquals(
            RangeVerdict.RANGED,
            RangeDecision.judge(206, "bytes 500-999/2000", 500, ifRangeSent = false)
        )
        assertEquals(
            RangeVerdict.NOT_RANGED,
            RangeDecision.judge(206, "bytes 0-999/2000", 500, ifRangeSent = false)
        )
        assertEquals(
            RangeVerdict.NOT_RANGED,
            RangeDecision.judge(206, null, 0, ifRangeSent = false)
        )
    }

    @Test fun `judge reads a 200 under If-Range as a changed file`() {
        assertEquals(
            RangeVerdict.VALIDATOR_CHANGED,
            RangeDecision.judge(200, null, 500, ifRangeSent = true)
        )
        assertEquals(
            RangeVerdict.NOT_RANGED,
            RangeDecision.judge(200, null, 500, ifRangeSent = false)
        )
        assertEquals(
            RangeVerdict.NOT_RANGED,
            RangeDecision.judge(404, null, 0, ifRangeSent = false)
        )
    }

    @Test fun `probe ranges come from a 206 or an Accept-Ranges advertisement`() {
        assertTrue(RangeDecision.probeSaysRanges(206, "bytes 0-0/1234", null))
        assertFalse(RangeDecision.probeSaysRanges(206, "bytes 5-5/1234", null))
        assertTrue(RangeDecision.probeSaysRanges(200, null, "bytes"))
        assertFalse(RangeDecision.probeSaysRanges(200, null, "none"))
        assertFalse(RangeDecision.probeSaysRanges(200, null, null))
    }

    @Test fun `content range headers parse`() {
        assertEquals(0L, RangeDecision.contentRangeStart("bytes 0-99/1234"))
        assertEquals(500L, RangeDecision.contentRangeStart("bytes 500-999/1234"))
        assertEquals(1234L, RangeDecision.contentRangeTotal("bytes 0-99/1234"))
        assertNull(RangeDecision.contentRangeTotal("bytes 0-99/*"))
        assertNull(RangeDecision.contentRangeStart("items 0-99/1234"))
        assertNull(RangeDecision.contentRangeStart(null))
    }
}
