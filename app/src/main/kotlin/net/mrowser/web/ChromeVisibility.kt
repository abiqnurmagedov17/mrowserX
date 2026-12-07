package net.mrowser.web

/**
 * Pure visibility reducer for the address-bar overlay and its show-tab.
 *
 * The bar never hides itself: page interaction, scrolling and the passage of time all
 * leave it exactly as it is. It is on screen while browsing unless the user put it away
 * ([Event.HideRequested] — the bar's own hide button, or MENU while it is up), and then a
 * small tab stays at the top edge ([State.TAB]) so bringing it back is always one press
 * away. The user's last choice is persisted (Settings.chromeBarHidden) and re-applied by
 * [Event.PageShown] whenever browsing (re)starts. [State.HIDDEN] is only for when the
 * page is not the surface at all — an overlay is up, or fullscreen video — where neither
 * the bar nor the tab may float.
 */
object ChromeVisibility {

    enum class State { HIDDEN, TAB, VISIBLE }

    sealed interface Event {
        /** MENU or a BACK hold summons the bar for interaction. [atTop] is the page
         *  scrolled to its top, the only place a summon is honoured from fully hidden. */
        data class RevealRequested(val atTop: Boolean) : Event

        /** The show-tab was activated: bring the bar back, for good. */
        data object ShowRequested : Event

        /** The user put the bar away (its hide button, or MENU while it was up). */
        data object HideRequested : Event

        /** Browsing started or the page became the surface again: apply the persisted
         *  choice — [userHidden] true leaves just the tab, false leaves the bar up. */
        data class PageShown(val userHidden: Boolean) : Event

        /** A control on the bar itself was used. Never changes anything. */
        data object Interacted : Event

        /** The page was tapped / navigated. Once this hid the bar; it no longer does —
         *  the event stays so call sites can keep reporting it, and the reducer's answer
         *  is the state unchanged. */
        data object PageInteracted : Event

        /** An overlay (home, history, settings) is opening over the page, or fullscreen
         *  video is starting: bar and tab both go, at once. */
        data object Dismissed : Event
    }

    fun reduce(state: State, event: Event): State = when (event) {
        is Event.PageShown -> if (event.userHidden) State.TAB else State.VISIBLE
        is Event.Dismissed -> State.HIDDEN
        is Event.HideRequested -> if (state == State.VISIBLE) State.TAB else state
        is Event.ShowRequested -> State.VISIBLE
        is Event.RevealRequested -> if (event.atTop) State.VISIBLE else state
        is Event.Interacted -> state
        is Event.PageInteracted -> state
    }
}
