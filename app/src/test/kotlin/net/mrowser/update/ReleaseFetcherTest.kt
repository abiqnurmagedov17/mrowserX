package net.mrowser.update

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseFetcherTest {

    /** Updates come from the mrowserX fork's own releases, never from upstream. */
    @Test fun `latest release url points at the fork repository`() {
        assertEquals(
            "https://api.github.com/repos/abiqnurmagedov17/mrowserX/releases/latest",
            ReleaseFetcher.LATEST_RELEASE_URL
        )
    }
}
