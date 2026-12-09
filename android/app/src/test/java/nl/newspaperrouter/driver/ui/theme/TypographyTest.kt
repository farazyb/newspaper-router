package nl.newspaperrouter.driver.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class TypographyTest {
    @Test
    fun `every text style is Geist with tabular figures`() {
        val styles =
            with(DriverTheme.typography) {
                listOf(pageTitle, sheetTitle, statNumber, body, bodyStrong, secondary, label)
            }

        styles.forEach {
            assertEquals(Geist, it.fontFamily)
            assertEquals("tnum", it.fontFeatureSettings)
        }
    }
}
