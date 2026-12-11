package nl.newspaperrouter.driver.data.driver

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class NetworkDriverRepositoryTest {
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
    fun `reads the driver code from who am i`() = runTest {
        server.enqueue(MockResponse.Builder().body("""{"role":"driver","driver_code":"D001"}""").build())

        val driverCode = repository().fetchDriverCode()

        assertEquals(DriverCode("D001"), driverCode)
        assertEquals("/api/me", server.takeRequest().url.encodedPath)
    }

    @Test
    fun `gives no driver code when the server cannot be reached`() = runTest {
        val repository = repository()
        server.close()

        assertNull(repository.fetchDriverCode())
    }

    private fun repository() =
        NetworkDriverRepository(DriverApiClient(OkHttpClient(), server.url("/").toString().removeSuffix("/")))
}
