package nl.newspaperrouter.driver.data.health

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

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

    private fun client() = HealthApiClient(OkHttpClient(), server.url("/").toString().removeSuffix("/"))
}
