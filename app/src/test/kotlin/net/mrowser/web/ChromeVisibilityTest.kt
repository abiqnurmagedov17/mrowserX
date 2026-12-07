package net.mrowser.web

import net.mrowser.web.ChromeVisibility.Event
import net.mrowser.web.ChromeVisibility.State
import org.junit.Assert.assertEquals
import org.junit.Test

class ChromeVisibilityTest {

    @Test fun `reveal at top shows the bar`() {
        assertEquals(State.VISIBLE, ChromeVisibility.reduce(State.HIDDEN, Event.RevealRequested(atTop = true)))
        assertEquals(State.VISIBLE, ChromeVisibility.reduce(State.TAB, Event.RevealRequested(atTop = true)))
    }

    @Test fun `reveal away from top changes nothing`() {
        assertEquals(State.HIDDEN, ChromeVisibility.reduce(State.HIDDEN, Event.RevealRequested(atTop = false)))
        assertEquals(State.TAB, ChromeVisibility.reduce(State.TAB, Event.RevealRequested(atTop = false)))
    }

    @Test fun `the tab brings the bar back`() {
        assertEquals(State.VISIBLE, ChromeVisibility.reduce(State.TAB, Event.ShowRequested))
    }

    @Test fun `hiding the bar leaves the tab`() {
        assertEquals(State.TAB, ChromeVisibility.reduce(State.VISIBLE, Event.HideRequested))
    }

    @Test fun `hiding is a no-op unless the bar is up`() {
        assertEquals(State.TAB, ChromeVisibility.reduce(State.TAB, Event.HideRequested))
        assertEquals(State.HIDDEN, ChromeVisibility.reduce(State.HIDDEN, Event.HideRequested))
    }

    // The point of the v5 change: the page can no longer put the bar away, however the
    // user interacts with it. Only the user's own hide (or an overlay) can.
    @Test fun `page interaction never hides the bar`() {
        assertEquals(State.VISIBLE, ChromeVisibility.reduce(State.VISIBLE, Event.PageInteracted))
        assertEquals(State.TAB, ChromeVisibility.reduce(State.TAB, Event.PageInteracted))
        assertEquals(State.HIDDEN, ChromeVisibility.reduce(State.HIDDEN, Event.PageInteracted))
    }

    @Test fun `interaction with the bar itself changes nothing`() {
        assertEquals(State.VISIBLE, ChromeVisibility.reduce(State.VISIBLE, Event.Interacted))
        assertEquals(State.TAB, ChromeVisibility.reduce(State.TAB, Event.Interacted))
        assertEquals(State.HIDDEN, ChromeVisibility.reduce(State.HIDDEN, Event.Interacted))
    }

    @Test fun `a page shown applies the persisted choice`() {
        assertEquals(State.VISIBLE, ChromeVisibility.reduce(State.HIDDEN, Event.PageShown(userHidden = false)))
        assertEquals(State.TAB, ChromeVisibility.reduce(State.HIDDEN, Event.PageShown(userHidden = true)))
        assertEquals(State.VISIBLE, ChromeVisibility.reduce(State.TAB, Event.PageShown(userHidden = false)))
        assertEquals(State.TAB, ChromeVisibility.reduce(State.VISIBLE, Event.PageShown(userHidden = true)))
    }

    // An overlay (home, history, settings) is opening over the page: bar and tab left
    // visible under it stay in the window-global focus search and pull D-pad focus out
    // from behind it.
    @Test fun `dismissal hides bar and tab alike`() {
        assertEquals(State.HIDDEN, ChromeVisibility.reduce(State.VISIBLE, Event.Dismissed))
        assertEquals(State.HIDDEN, ChromeVisibility.reduce(State.TAB, Event.Dismissed))
        assertEquals(State.HIDDEN, ChromeVisibility.reduce(State.HIDDEN, Event.Dismissed))
    }
}
