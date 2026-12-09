package nl.newspaperrouter.driver.data.health

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.io.IOException

class HealthApiClientTest {
    private val server = MockWebServer()

    @Before
    fun startServer() {
        server.start()
    }

    @After
    fun stopServer() {
        server.close()
    }

    @Test
    fun `reads backend and agent ok from the health endpoint`() {
        server.enqueue(MockResponse.Builder().body("""{"backend":"ok","agent":"ok"}""").build())

        val health = client().fetchHealth()

        assertEquals(Health(backend = "ok", agent = "ok"), health)
        assertEquals("/api/health", server.takeRequest().url.encodedPath)
    }

    @Test
    fun `reads agent down`() {
        server.enqueue(MockResponse.Builder().body("""{"backend":"ok","agent":"down"}""").build())

        assertEquals(Health(backend = "ok", agent = "down"), client().fetchHealth())
    }

    @Test
    fun `fails with an io error when the health call is not successful`() {
        server.enqueue(MockResponse.Builder().code(500).body("Internal Server Error").build())

        assertThrows(IOException::class.java) { client().fetchHealth() }
    }

    @Test
    fun `fails with an io error when the reply is not health json`() {
        server.enqueue(MockResponse.Builder().body("<html>Log in to this Wi-Fi</html>").build())

        assertThrows(IOException::class.java) { client().fetchHealth() }
    }

    private fun client() = HealthApiClient(OkHttpClient(), server.url("/").toString().removeSuffix("/"))
}
