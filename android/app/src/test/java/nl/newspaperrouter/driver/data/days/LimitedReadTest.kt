package nl.newspaperrouter.driver.data.days

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LimitedReadTest {
    @Test
    fun `a stream at the limit is read whole`() {
        val bytes = ByteArray(10) { it.toByte() }

        assertArrayEquals(bytes, bytes.inputStream().readUpTo(10))
    }

    @Test
    fun `a stream above the limit gives nothing`() {
        assertNull(ByteArray(11).inputStream().readUpTo(10))
    }
}
