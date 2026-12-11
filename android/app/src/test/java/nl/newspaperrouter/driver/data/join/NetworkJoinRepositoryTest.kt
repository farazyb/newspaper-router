package nl.newspaperrouter.driver.data.join

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import nl.newspaperrouter.driver.data.session.FakeDeviceSessionStore
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class NetworkJoinRepositoryTest {
    private val server = MockWebServer()
    private val store = FakeDeviceSessionStore()

    @Before
    fun startServer() {
        server.start()
    }

    @After
    fun stopServer() {
        server.close()
    }

    @Test
    fun `joins with the invite code and stores the device session`() = runTest {
        server.enqueue(MockResponse.Builder().body("""{"device_session":"session-1"}""").build())

        val result = repository().join("abc")

        assertEquals(JoinResult.Joined, result)
        assertEquals("session-1", store.deviceSession.value)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/app/join", request.url.encodedPath)
        assertEquals("""{"code":"abc"}""", request.body?.utf8())
    }

    @Test
    fun `a used link is refused as used`() = runTest {
        server.enqueue(refusal(409, "link_used"))

        assertEquals(JoinResult.Refused(JoinProblem.LINK_USED), repository().join("abc"))
        assertNull(store.deviceSession.value)
    }

    @Test
    fun `an expired link is refused as expired`() = runTest {
        server.enqueue(refusal(410, "link_expired"))

        assertEquals(JoinResult.Refused(JoinProblem.LINK_EXPIRED), repository().join("abc"))
    }

    @Test
    fun `an unknown link is refused as not valid`() = runTest {
        server.enqueue(refusal(404, "link_invalid"))

        assertEquals(JoinResult.Refused(JoinProblem.LINK_INVALID), repository().join("abc"))
    }

    @Test
    fun `another server error is a failed join`() = runTest {
        server.enqueue(refusal(500, "internal_error"))

        assertEquals(JoinResult.Refused(JoinProblem.FAILED), repository().join("abc"))
    }

    @Test
    fun `a server that cannot be reached is no connection`() = runTest {
        val baseUrl = server.url("/").toString().removeSuffix("/")
        server.close()

        val result = NetworkJoinRepository(JoinApiClient(OkHttpClient(), baseUrl), store).join("abc")

        assertEquals(JoinResult.Refused(JoinProblem.NO_CONNECTION), result)
    }

    private fun refusal(status: Int, code: String) = MockResponse
        .Builder()
        .code(status)
        .body("""{"status":$status,"code":"$code","detail":"Refused."}""")
        .build()

    private fun repository() =
        NetworkJoinRepository(JoinApiClient(OkHttpClient(), server.url("/").toString().removeSuffix("/")), store)
}
