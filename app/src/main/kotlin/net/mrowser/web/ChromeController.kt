package net.mrowser.web

import android.view.View
import android.view.ViewGroup
import android.widget.EditText

/**
 * Drives the address-bar overlay: visibility state, slide/fade animation, the show-tab
 * and focus handoff. Visibility decisions delegate to ChromeVisibility.
 *
 * The bar never auto-hides. While browsing it rests on screen (or, when the user put it
 * away, the small [tab] rests at the top edge instead) and page interaction leaves both
 * alone. It takes D-pad focus only when summoned (MENU, a BACK hold, the tab) — while it
 * merely rests on screen the page keeps focus and the cursor keeps working, and BACK
 * while it holds focus hands focus back to the page without putting the bar away.
 */
class ChromeController(
    private val bar: View,
    private val tab: View,
    private val urlInput: EditText,
    private val webView: View
) {
    private var state = ChromeVisibility.State.HIDDEN

    /** The bar itself is on screen. The tab is not the bar: this is false in TAB state. */
    val isVisible: Boolean get() = state == ChromeVisibility.State.VISIBLE

    /** The bar is up *and* holds D-pad focus, so keys belong to it rather than the
     *  cursor. A bar resting on screen while the page holds focus is not engaged. */
    val isEngaged: Boolean get() = isVisible && bar.hasFocus()

    /**
     * The user's own hide/show choices (the hide button, the tab, MENU), reported so the
     * Activity can persist them in Settings. Summoning the bar and overlay dismissals are
     * not choices and are not reported.
     */
    var onUserChoice: ((hidden: Boolean) -> Unit)? = null

    fun requestReveal(atTop: Boolean) = transition(ChromeVisibility.Event.RevealRequested(atTop), engage = true)
    fun onInteracted() = transition(ChromeVisibility.Event.Interacted, engage = false)
    fun onPageInteracted() = transition(ChromeVisibility.Event.PageInteracted, engage = false)

    /** The tab was activated: the bar comes back and stays back (a persisted choice). */
    fun showByUser() {
        if (transition(ChromeVisibility.Event.ShowRequested, engage = true)) onUserChoice?.invoke(false)
    }

    /** The user put the bar away (its hide button, or MENU while it was up): only the
     *  tab remains, and the choice is persisted. */
    fun hideByUser() {
        if (transition(ChromeVisibility.Event.HideRequested, engage = false)) onUserChoice?.invoke(true)
    }

    /**
     * Browsing started, or the page became the surface again (an overlay closed back to
     * it, fullscreen ended): apply the persisted choice. No animation and no focus
     * change — the page keeps whatever focus it has, and a bar that appears this way is
     * resting, not engaged.
     */
    fun applyForPage(userHidden: Boolean) {
        val next = ChromeVisibility.reduce(state, ChromeVisibility.Event.PageShown(userHidden))
        state = next
        bar.animate().cancel()
        tab.animate().cancel()
        bar.translationY = 0f
        bar.alpha = 1f
        tab.alpha = 1f
        bar.visibility = if (next == ChromeVisibility.State.VISIBLE) View.VISIBLE else View.GONE
        tab.visibility = if (next == ChromeVisibility.State.TAB) View.VISIBLE else View.GONE
    }

    /**
     * An overlay is opening over the page, or fullscreen is starting. Bar and tab go at
     * once rather than sliding: the overlay covers them anyway, and while either is still
     * VISIBLE (even mid-animation) the window-global D-pad focus search can land on it,
     * behind the overlay. Focus is left alone — the overlay is taking it.
     */
    fun dismiss() {
        state = ChromeVisibility.reduce(state, ChromeVisibility.Event.Dismissed)
        bar.animate().cancel()
        tab.animate().cancel()
        bar.visibility = View.GONE
        tab.visibility = View.GONE
    }

    /** BACK while the bar holds focus: focus returns to the page; the bar stays up. */
    fun releaseFocus() {
        if (isVisible) webView.requestFocus()
    }

    /** A cursor tap landed on the bar while it was only resting: engage it. */
    fun engage() {
        if (isVisible && !isEngaged) urlInput.requestFocus()
    }

    /** Whether a point in the bar's parent's coordinates (the cursor's) is over the bar. */
    fun containsPoint(x: Float, y: Float): Boolean =
        isVisible && x >= bar.left && x < bar.right && y >= bar.top && y < bar.bottom

    private fun transition(event: ChromeVisibility.Event, engage: Boolean): Boolean {
        val next = ChromeVisibility.reduce(state, event)
        if (next == state) return false
        state = next
        when (next) {
            ChromeVisibility.State.VISIBLE -> animateIn(engage)
            ChromeVisibility.State.TAB -> animateOutToTab()
            ChromeVisibility.State.HIDDEN -> dismiss()
        }
        return true
    }

    private fun animateIn(engage: Boolean) {
        tab.animate().cancel()
        tab.visibility = View.GONE
        bar.visibility = View.VISIBLE
        bar.translationY = -offscreenOffset()
        bar.alpha = 0f
        bar.animate().translationY(0f).alpha(1f).setDuration(180).start()
        if (engage) urlInput.requestFocus()
    }

    private fun animateOutToTab() {
        val hadFocus = bar.hasFocus()
        bar.animate().translationY(-offscreenOffset()).alpha(0f).setDuration(160)
            .withEndAction { bar.visibility = View.GONE }.start()
        tab.alpha = 0f
        tab.visibility = View.VISIBLE
        tab.animate().alpha(1f).setDuration(160).start()
        if (hadFocus) webView.requestFocus()
    }

    /** The capsule floats below the top edge, so clearing the screen takes its height plus
     *  that margin. A bar still GONE has never been measured: fall back to its fixed height. */
    private fun offscreenOffset(): Float {
        val lp = bar.layoutParams
        val height = if (bar.height > 0) bar.height else lp.height.coerceAtLeast(0)
        val top = (lp as? ViewGroup.MarginLayoutParams)?.topMargin ?: 0
        return (height + top).toFloat()
    }
}
