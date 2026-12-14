package nl.newspaperrouter.driver.data.api

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import nl.newspaperrouter.driver.data.session.DeviceSession
import nl.newspaperrouter.driver.data.session.FakeDeviceSessionRepository
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ApiHeaderInterceptorTest {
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
        val deviceSessionRepository = FakeDeviceSessionRepository(DeviceSession("session-1"))

        call(ApiHeaderInterceptor(APP_VERSION, "NewspaperRouter/0.1.0", deviceSessionRepository))

        assertEquals("Bearer session-1", server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `sends no authorization before the phone joined`() {
        call(ApiHeaderInterceptor(APP_VERSION, "NewspaperRouter/0.1.0", FakeDeviceSessionRepository()))

        assertNull(server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `sends the driver app user agent with its version, android release and phone model`() {
        call(ApiHeaderInterceptor(APP_VERSION, buildUserAgent("0.1.0", "16", "Pixel 9"), FakeDeviceSessionRepository()))

        assertEquals("NewspaperRouter/0.1.0 (Android 16; Pixel 9)", server.takeRequest().headers["User-Agent"])
    }

    @Test
    fun `sends the user agent of a phone model with letters outside ascii`() {
        val userAgent = buildUserAgent("0.1.0", "16", "Téléphone 9")

        call(ApiHeaderInterceptor(APP_VERSION, userAgent, FakeDeviceSessionRepository()))

        assertEquals("NewspaperRouter/0.1.0 (Android 16; T?l?phone 9)", server.takeRequest().headers["User-Agent"])
    }

    @Test
    fun `sends the version code of the app`() {
        call(ApiHeaderInterceptor(7, "NewspaperRouter/0.1.0", FakeDeviceSessionRepository()))

        assertEquals("7", server.takeRequest().headers["X-App-Version"])
    }

    private fun call(interceptor: ApiHeaderInterceptor) {
        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        client.newCall(Request.Builder().url(server.url("/api/me")).build()).execute().close()
    }
}

private const val APP_VERSION = 1
