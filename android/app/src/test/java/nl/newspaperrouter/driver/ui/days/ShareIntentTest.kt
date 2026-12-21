package nl.newspaperrouter.driver.ui.days

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShareIntentTest {
    private val file = Uri.parse("content://whatsapp/wijk-900.pdf")

    @Test
    fun `a shared pdf gives its file`() {
        val intent = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, file)

        assertEquals(file, intent.sharedPdf())
    }

    @Test
    fun `a share without a file is ignored`() {
        assertNull(Intent(Intent.ACTION_SEND).setType("application/pdf").sharedPdf())
    }

    @Test
    fun `the launcher intent is not a share`() {
        assertNull(Intent(Intent.ACTION_MAIN).putExtra(Intent.EXTRA_STREAM, file).sharedPdf())
    }
}
