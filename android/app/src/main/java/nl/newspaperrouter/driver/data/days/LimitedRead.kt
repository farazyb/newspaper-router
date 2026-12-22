package nl.newspaperrouter.driver.data.days

import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Largest route list PDF the app reads and uploads; the server refuses bodies above the same size. */
const val MAX_PDF_BYTES = 5 * 1024 * 1024

private const val CHUNK_BYTES = 8192

/** Reads the stream whole, or returns `null` as soon as it holds more than [limit] bytes. */
fun InputStream.readUpTo(limit: Int): ByteArray? {
    val bytes = ByteArrayOutputStream()
    val chunk = ByteArray(CHUNK_BYTES)
    while (true) {
        val count = read(chunk)
        if (count < 0) return bytes.toByteArray()
        if (bytes.size() + count > limit) return null
        bytes.write(chunk, 0, count)
    }
}
