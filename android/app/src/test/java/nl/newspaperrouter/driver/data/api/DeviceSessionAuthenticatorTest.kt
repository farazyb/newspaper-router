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

        val code = call(DeviceSessionAuthenticator(deviceSessionRepository), bearer = "session-1")

        assertEquals(401, code)
        assertNull(deviceSessionRepository.deviceSession.value)
    }

    @Test
    fun `a 401 for an older device session keeps the newer one`() {
        server.enqueue(MockResponse.Builder().code(401).build())
        val deviceSessionRepository = FakeDeviceSessionRepository(DeviceSession("session-2"))

        call(DeviceSessionAuthenticator(deviceSessionRepository), bearer = "session-1")

        assertEquals(DeviceSession("session-2"), deviceSessionRepository.deviceSession.value)
    }

    private fun call(authenticator: DeviceSessionAuthenticator, bearer: String): Int {
        val client = OkHttpClient.Builder().authenticator(authenticator).build()
        val request = Request.Builder().url(server.url("/api/me")).header("Authorization", "Bearer $bearer").build()
        return client.newCall(request).execute().use { it.code }
    }
}
