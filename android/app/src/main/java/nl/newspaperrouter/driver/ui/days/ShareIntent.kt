package nl.newspaperrouter.driver.ui.days

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat

/** Returns the PDF a share sent to this app, or `null` when this intent is not a share with a PDF file. */
fun Intent.sharedPdf(): Uri? = if (action == Intent.ACTION_SEND) {
    IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java)
} else {
    null
}

/**
 * Returns the PDF to upload when the activity starts, or `null` when this launch must not upload again: the
 * activity is being [restored] (rotation, dark mode) or was reopened from the recent apps list, and its share
 * intent was already handled.
 */
fun Intent.sharedPdfOnLaunch(restored: Boolean): Uri? =
    if (restored || flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) null else sharedPdf()
