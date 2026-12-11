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

class DeviceSessionAuthenticatorTest {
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
    fun `a call the server refuses with 401 drops the device session`() {
        server.enqueue(MockResponse.Builder().code(401).build())
        val deviceSessionRepository = FakeDeviceSessionRepository(DeviceSession("session-1"))

        val code = call(DeviceSessionAuthenticator(deviceSessionRepository))

        assertEquals(401, code)
        assertNull(deviceSessionRepository.deviceSession.value)
    }

    private fun call(authenticator: DeviceSessionAuthenticator): Int {
        val client = OkHttpClient.Builder().authenticator(authenticator).build()
        return client.newCall(Request.Builder().url(server.url("/api/me")).build()).execute().use { it.code }
    }
}
