package nl.newspaperrouter.driver.data.days

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class NetworkDaysRepositoryTest {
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
    fun `reads the days with their stops in the order the server sends them`() = runTest {
        server.enqueue(
            MockResponse.Builder().body(
                """[{"driver_code":"D001","district_code":"1315 900","district_name":"Almere Poort",
                |"delivery_date":"2026-05-23","stops":[
                |{"street":"TESTSTRAAT","number":"317","titles":["HFD","HP"]},
                |{"street":"TESTSTRAAT","number":"307","titles":["NRC"]}]}]
                """.trimMargin(),
            ).build(),
        )

        val days = repository().fetchDays()

        assertEquals(
            listOf(
                Day(
                    "1315 900",
                    "Almere Poort",
                    LocalDate.of(2026, 5, 23),
                    listOf(
                        Stop("TESTSTRAAT", "317", listOf("HFD", "HP")),
                        Stop("TESTSTRAAT", "307", listOf("NRC")),
                    ),
                ),
            ),
            days,
        )
        assertEquals("/api/days", server.takeRequest().url.encodedPath)
    }

    @Test
    fun `gives no days when the server answers with an error`() = runTest {
        server.enqueue(MockResponse.Builder().code(500).build())

        assertNull(repository().fetchDays())
    }

    @Test
    fun `uploads the pdf as the body of the post`() = runTest {
        server.enqueue(MockResponse.Builder().body("""{"district_code":"1315 900"}""").build())

        val result = repository().upload(byteArrayOf(1, 2, 3))

        assertEquals(UploadResult.UPLOADED, result)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/days", request.url.encodedPath)
        assertEquals("application/pdf", request.headers["Content-Type"])
        assertEquals(listOf<Byte>(1, 2, 3), request.body?.toByteArray()?.toList())
    }

    @Test
    fun `reports a file that is not a route list`() = runTest {
        server.enqueue(MockResponse.Builder().code(422).body(NOT_A_ROUTE_LIST).build())

        assertEquals(UploadResult.NOT_A_ROUTE_LIST, repository().upload(byteArrayOf(1)))
    }

    @Test
    fun `reports another refusal as a failed upload`() = runTest {
        server.enqueue(MockResponse.Builder().code(422).body("""{"code":"validation_error"}""").build())

        assertEquals(UploadResult.FAILED, repository().upload(byteArrayOf(1)))
    }

    @Test
    fun `reports a server error as a failed upload`() = runTest {
        server.enqueue(MockResponse.Builder().code(500).build())

        assertEquals(UploadResult.FAILED, repository().upload(byteArrayOf(1)))
    }

    @Test
    fun `reports no connection as a failed upload`() = runTest {
        val repository = repository()
        server.close()

        assertEquals(UploadResult.FAILED, repository.upload(byteArrayOf(1)))
    }

    private fun repository() =
        NetworkDaysRepository(DaysApiClient(OkHttpClient(), server.url("/").toString().removeSuffix("/")))

    private companion object {
        const val NOT_A_ROUTE_LIST = """{"status":422,"code":"not_a_route_list","detail":"x"}"""
    }
}
