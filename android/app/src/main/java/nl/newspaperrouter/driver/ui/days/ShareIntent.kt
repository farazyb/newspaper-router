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
