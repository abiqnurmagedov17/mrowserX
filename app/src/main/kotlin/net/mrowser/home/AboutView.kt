package net.mrowser.home

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import net.mrowser.R

/**
 * About overlay: what the app is and does, its version, an Updates section (the version
 * again in update terms, a check button and its outcome), and links to the source — this
 * fork's repository and the upstream project it forks. The links open externally
 * (ACTION_VIEW, wired in MainActivity), not in the browser itself. The check runs on the
 * app's one update channel (MainActivity's UpdateController); an available update is
 * handed to the same update dialog the home banner opens.
 */
class AboutView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val version: TextView
    private val updateStatus: TextView
    private val updateRow: View
    private val forkRow: View
    private val upstreamRow: View

    private var onOpenLink: (String) -> Unit = {}
    private var onCheckUpdates: () -> Unit = {}

    init {
        LayoutInflater.from(context).inflate(R.layout.about_view, this, true)
        version = findViewById(R.id.aboutVersion)
        updateStatus = findViewById(R.id.aboutUpdateStatus)
        updateRow = findViewById(R.id.aboutUpdateRow)
        forkRow = findViewById(R.id.aboutForkRow)
        upstreamRow = findViewById(R.id.aboutUpstreamRow)
        updateRow.setOnClickListener { onCheckUpdates() }
        forkRow.setOnClickListener { onOpenLink(FORK_URL) }
        upstreamRow.setOnClickListener { onOpenLink(UPSTREAM_URL) }
    }

    fun bind(onOpenLink: (String) -> Unit, onCheckUpdates: () -> Unit) {
        this.onOpenLink = onOpenLink
        this.onCheckUpdates = onCheckUpdates
    }

    fun show() {
        visibility = View.VISIBLE
        version.text = context.getString(R.string.about_version, versionName())
        // A status from an earlier visit (above all a "Checking…" whose answer went to a
        // dialog) must not greet the user as if it were fresh.
        updateStatus.visibility = View.GONE
        // Post: a synchronous requestFocus right after VISIBLE can fail before the layout
        // pass, leaving nothing focused (matches HomeView/HistoryView).
        post { restoreFocus() }
    }

    fun hide() {
        visibility = View.GONE
    }

    /** The check the user pressed for is running. */
    fun showChecking() = showStatus(context.getString(R.string.about_checking_updates))

    /** The check found nothing newer than the installed version. */
    fun showUpToDate() = showStatus(context.getString(R.string.about_up_to_date))

    /** The check could not be completed (no network, an unreadable answer). */
    fun showCheckFailed() = showStatus(context.getString(R.string.about_update_check_failed))

    /** An update exists; the update dialog is taking it from here, and this line stays
     *  behind it as the record of what the check found. */
    fun showUpdateAvailable(version: String) =
        showStatus(context.getString(R.string.about_update_available, version))

    private fun showStatus(text: String) {
        updateStatus.text = text
        updateStatus.visibility = View.VISIBLE
    }

    /** Re-seat D-pad focus on the first link row. Returns false if it couldn't take focus. */
    fun restoreFocus(): Boolean = forkRow.requestFocus()

    /** This install's version name ("1.5.0"); blank if it can't be read. */
    private fun versionName(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty()

    companion object {
        const val FORK_URL = "https://github.com/abiqnurmagedov17/mrowserX"
        const val UPSTREAM_URL = "https://github.com/m-salehi-v/mrowser"
    }
}
