package nl.newspaperrouter.driver.data.api

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import nl.newspaperrouter.driver.data.session.FakeDeviceSessionStore
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ApiHeadersTest {
    private val server = MockWebServer()

    @Before
    fun startServer() {
        server.start()
        server.enqueue(MockResponse.Builder().build())
    }

    @After
    fun stopServer() {
        server.close()
    }

    @Test
    fun `sends the device session as a bearer token once the phone joined`() {
        call(ApiHeaders("NewspaperRouter/0.1.0", FakeDeviceSessionStore("session-1")))

        assertEquals("Bearer session-1", server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `sends no authorization before the phone joined`() {
        call(ApiHeaders("NewspaperRouter/0.1.0", FakeDeviceSessionStore()))

        assertNull(server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `sends the driver app user agent with its version, android release and phone model`() {
        call(ApiHeaders(userAgentOf("0.1.0", "16", "Pixel 9"), FakeDeviceSessionStore()))

        assertEquals("NewspaperRouter/0.1.0 (Android 16; Pixel 9)", server.takeRequest().headers["User-Agent"])
    }

    @Test
    fun `sends the user agent of a phone model with letters outside ascii`() {
        call(ApiHeaders(userAgentOf("0.1.0", "16", "Téléphone 9"), FakeDeviceSessionStore()))

        assertEquals("NewspaperRouter/0.1.0 (Android 16; T?l?phone 9)", server.takeRequest().headers["User-Agent"])
    }

    private fun call(headers: ApiHeaders) {
        val client = OkHttpClient.Builder().addInterceptor(headers).build()
        client.newCall(Request.Builder().url(server.url("/api/me")).build()).execute().close()
    }
}
