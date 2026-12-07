package net.mrowser.web

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.view.KeyEvent
import android.webkit.WebView
import android.widget.FrameLayout
import net.mrowser.R

/**
 * Hosts the WebView + chrome bar, routes D-pad input to the cursor / chrome,
 * and paints the cursor. See the control table in the Milestone A spec.
 */
class CursorLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    lateinit var webView: WebView
    lateinit var cursor: CursorController
    lateinit var chrome: ChromeController

    /** Set by the Activity; returns true if it consumed BACK (e.g. exited fullscreen). */
    var onBack: () -> Boolean = { false }

    /** Set by the Activity; fired when BACK is pressed at the first page (no history left). */
    var onExitPage: () -> Unit = {}

    /**
     * Set by the Activity; fired when BACK is held. Summons the chrome bar.
     * Returns true if it consumed the hold — false means "I did nothing with it"
     * (e.g. during HTML5 fullscreen), and the release falls through to handleBack().
     */
    var onLongBack: () -> Boolean = { false }

    var playChip: android.view.View? = null
    var onChipClick: () -> Unit = {}

    /** The download progress chip; OK over it opens the Downloads page. */
    var downloadChip: android.view.View? = null
    var onDownloadChipClick: () -> Unit = {}

    /** The chrome bar's show-tab; OK over it brings the bar back (see ChromeController). */
    var chromeTab: android.view.View? = null
    var onChromeTabClick: () -> Unit = {}

    /** The user clicked on the page itself (not a chip), after the click is dispatched. */
    var onPageTap: () -> Unit = {}

    /** BACK is about to take the WebView one page back (the user's own navigation). */
    var onHistoryBack: () -> Unit = {}

    private val density = resources.displayMetrics.density

    /** The cursor is a PC pointer now, not the old red dot: an arrow, and a pointer hand
     *  while OK is held down (the press that becomes the click). Loaded once; drawn in
     *  [dispatchDraw] with the hotspot (the arrow's tip / the fingertip) on the point. */
    private val arrowDrawable: Drawable? = context.getDrawable(R.drawable.ic_cursor_arrow)
    private val handDrawable: Drawable? = context.getDrawable(R.drawable.ic_cursor_hand)

    /** True between OK's press and its release; selects the hand cursor. */
    private var pressing = false
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    /**
     * A page is loading: the cursor wears a spinning ring (CURSOR mode only). Setting it
     * redraws once; while true and drawn, the ring keeps itself animating, and it asks for
     * nothing when false or detached.
     */
    var busy = false
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    private val busyArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = BUSY_STROKE_DP * density
        strokeCap = Paint.Cap.ROUND
        color = context.getColor(R.color.accent)
    }
    private val busyBounds = RectF()

    private val longPressHandler = Handler(Looper.getMainLooper())
    private var okDown = false
    private var longPressed = false
    private val longPress = Runnable { longPressed = true; cursor.toggleMode() }

    private var backDown = false
    private var backLongPressed = false
    // Only a hold that onLongBack actually consumed counts as a long-press; a refused
    // one leaves the flag false so the release still runs the normal BACK chain.
    private val backLongPress = Runnable { backLongPressed = onLongBack() }

    init {
        setWillNotDraw(false)
        isFocusable = true
        isFocusableInTouchMode = true
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK) return handleBackKey(event)
        if (event.keyCode == KeyEvent.KEYCODE_MENU) {
            if (event.action == KeyEvent.ACTION_UP) {
                // MENU is the user's own toggle: up goes away (the tab stays), away comes back.
                if (chrome.isVisible) chrome.hideByUser() else chrome.requestReveal(atTop = true)
            }
            return true
        }
        // While the bar holds focus it takes the keys: let focus search move through its
        // buttons and the URL field instead of driving the cursor. A bar merely resting
        // on screen (the page holds focus) takes nothing — the cursor keeps the D-pad.
        if (chrome.isEngaged) return super.dispatchKeyEvent(event)

        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> return handleOk(event)
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT ->
                if (cursor.mode == CursorController.Mode.CURSOR) return handleDpad(event)
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleDpad(event: KeyEvent): Boolean {
        val (dx, dy) = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> 0 to -1
            KeyEvent.KEYCODE_DPAD_DOWN -> 0 to 1
            KeyEvent.KEYCODE_DPAD_LEFT -> -1 to 0
            else -> 1 to 0
        }
        when (event.action) {
            KeyEvent.ACTION_DOWN -> cursor.startMove(dx, dy)
            KeyEvent.ACTION_UP -> cursor.stopMove()
        }
        return true
    }

    private fun handleOk(event: KeyEvent): Boolean {
        when (event.action) {
            KeyEvent.ACTION_DOWN -> if (!okDown) {
                okDown = true
                pressing = true
                longPressed = false
                longPressHandler.postDelayed(longPress, LONG_PRESS_MS)
            }
            KeyEvent.ACTION_UP -> {
                okDown = false
                pressing = false
                longPressHandler.removeCallbacks(longPress)
                if (!longPressed) {
                    when {
                        chipContains(chromeTab, cursor.x, cursor.y) -> onChromeTabClick()
                        chipContains(playChip, cursor.x, cursor.y) -> onChipClick()
                        chipContains(downloadChip, cursor.x, cursor.y) -> onDownloadChipClick()
                        // A tap on the resting bar engages it instead of tapping the page
                        // showing through underneath it.
                        chrome.containsPoint(cursor.x, cursor.y) -> chrome.engage()
                        else -> {
                            cursor.tap()
                            onPageTap()
                        }
                    }
                }
            }
        }
        return true
    }

    private fun chipContains(chip: android.view.View?, x: Float, y: Float): Boolean {
        if (chip == null) return false
        if (chip.visibility != android.view.View.VISIBLE) return false
        return x >= chip.left && x <= chip.right && y >= chip.top && y <= chip.bottom
    }

    /**
     * BACK tap keeps every meaning it has today (see handleBack); BACK held summons
     * the chrome bar. Most TV remotes have no MENU key, which was the only other way
     * to open it. The routing itself is the pure BackGesture — this is just the
     * applier: it owns the timer, the flags, and the BACK chain.
     */
    private fun handleBackKey(event: KeyEvent): Boolean {
        when (BackGesture.decide(event.action, backDown, backLongPressed, chrome.isEngaged)) {
            BackGesture.Decision.ArmLongPress -> {
                backDown = true
                backLongPressed = false
                longPressHandler.postDelayed(backLongPress, LONG_PRESS_MS)
            }
            BackGesture.Decision.BeginWithoutArming -> {
                backDown = true
                backLongPressed = false
            }
            BackGesture.Decision.RunTapChain -> {
                backDown = false
                longPressHandler.removeCallbacks(backLongPress)
                return handleBack()
            }
            BackGesture.Decision.Swallow -> {
                backDown = false
                longPressHandler.removeCallbacks(backLongPress)
            }
            BackGesture.Decision.Ignore -> Unit
        }
        return true
    }

    private fun handleBack(): Boolean {
        if (onBack()) return true
        // BACK from an engaged bar returns focus to the page; the bar itself stays up —
        // putting it away is the hide button's / MENU's job, never BACK's.
        if (chrome.isEngaged) { chrome.releaseFocus(); return true }
        if (webView.canGoBack()) {
            onHistoryBack()
            webView.goBack()
            return true
        }
        // Root of history. We consume BACK's ACTION_DOWN above without startTracking,
        // so the Activity's back-tracking never fires onBackPressed — handle it here.
        onExitPage()
        return true
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (cursor.mode == CursorController.Mode.CURSOR) {
            drawCursor(canvas)
            if (busy && isAttachedToWindow) {
                val ring = BUSY_RADIUS_DP * density
                busyBounds.set(cursor.x - ring, cursor.y - ring, cursor.x + ring, cursor.y + ring)
                val angle = (SystemClock.uptimeMillis() % BUSY_PERIOD_MS) * 360f / BUSY_PERIOD_MS
                canvas.drawArc(busyBounds, angle, BUSY_SWEEP_DEG, false, busyArcPaint)
                postInvalidateOnAnimation()
            }
        }
    }

    /** The pointer at the cursor's point: the hand while OK is down, the arrow otherwise.
     *  Each drawable's bounds are offset so its hotspot — the arrow's tip (5, 1.8 of 24) or
     *  the fingertip (9, 2.8 of 24) — lands exactly on the point the click goes to. */
    private fun drawCursor(canvas: Canvas) {
        val size = (CURSOR_SIZE_DP * density).toInt()
        val drawable = (if (pressing) handDrawable else arrowDrawable) ?: return
        val hotspotX = size * (if (pressing) HAND_HOTSPOT_X else ARROW_HOTSPOT_X)
        val hotspotY = size * (if (pressing) HAND_HOTSPOT_Y else ARROW_HOTSPOT_Y)
        val left = (cursor.x - hotspotX).toInt()
        val top = (cursor.y - hotspotY).toInt()
        drawable.setBounds(left, top, left + size, top + size)
        drawable.draw(canvas)
    }

    companion object {
        const val LONG_PRESS_MS = 500L
        private const val CURSOR_SIZE_DP = 30f
        private const val ARROW_HOTSPOT_X = 5f / 24f
        private const val ARROW_HOTSPOT_Y = 1.8f / 24f
        private const val HAND_HOTSPOT_X = 9f / 24f
        private const val HAND_HOTSPOT_Y = 2.8f / 24f
        private const val BUSY_RADIUS_DP = 18f
        private const val BUSY_STROKE_DP = 3f
        private const val BUSY_PERIOD_MS = 900L
        private const val BUSY_SWEEP_DEG = 90f
    }
}
