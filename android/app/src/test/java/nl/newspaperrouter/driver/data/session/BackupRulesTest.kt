package nl.newspaperrouter.driver.data.session

import android.content.res.XmlResourceParser
import nl.newspaperrouter.driver.R
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class BackupRulesTest {
    @Test
    fun `the device session is left out of cloud backup and device transfer`() {
        val excluded = excludedFiles(RuntimeEnvironment.getApplication().resources.getXml(R.xml.data_extraction_rules))

        val deviceSessionFile = "datastore/$DEVICE_SESSION_FILE.preferences_pb"
        assertTrue(excluded.contains("cloud-backup" to deviceSessionFile))
        assertTrue(excluded.contains("device-transfer" to deviceSessionFile))
    }

    private fun excludedFiles(parser: XmlResourceParser): List<Pair<String, String>> {
        val excluded = mutableListOf<Pair<String, String>>()
        var section = ""
        while (parser.next() != XmlResourceParser.END_DOCUMENT) {
            if (parser.eventType != XmlResourceParser.START_TAG) continue
            when (parser.name) {
                "cloud-backup", "device-transfer" -> section = parser.name

                "exclude" -> if (parser.getAttributeValue(null, "domain") == "file") {
                    excluded += section to parser.getAttributeValue(null, "path")
                }
            }
        }
        return excluded
    }
}
