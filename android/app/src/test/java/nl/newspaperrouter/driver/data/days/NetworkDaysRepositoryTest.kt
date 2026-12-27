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
import java.util.concurrent.TimeUnit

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
    fun `reads the days with their stops, newspaper lines and mutations in server order`() = runTest {
        server.enqueue(
            MockResponse.Builder().body(
                """[{"id":7,"driver_code":"D001","district_code":"1315 900","district_name":"Almere Poort",
                |"delivery_date":"2026-05-23","stops":[
                |{"street":"MARKERKANT 12","number":"6 20","titles":[
                |{"code":"HFD","count":null,"days":"","name":""},
                |{"code":"HP","count":3,"days":"DO-ZA","name":"De Boer"}],
                |"notes":["achter het hek"],"new_subscriber":true,"delivery_point":
                |{"bag_address_id":"0034200000043263","street":"Markerkant 12","number":6,"letter":"",
                |"addition":"20","postcode":"1314AK","city":"Almere","latitude":52.38640144,
                |"longitude":5.21572058}},
                |{"street":"TESTSTRAAT","number":"307",
                |"titles":[{"code":"NRC","count":null,"days":"","name":""}],
                |"notes":[],"new_subscriber":false,"delivery_point":null}],
                |"mutations":["XX · 23-05-2026 · TEL · 1 · ZA · Testlaan 8, ALMERE · Smit"]}]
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
                        Stop(
                            "MARKERKANT 12",
                            "6 20",
                            listOf(Title("HFD"), Title("HP", 3, "DO-ZA", "De Boer")),
                            DeliveryPoint("Markerkant 12", 6, "", "20", "1314AK", "Almere"),
                            listOf("achter het hek"),
                            newSubscriber = true,
                        ),
                        Stop("TESTSTRAAT", "307", listOf(Title("NRC"))),
                    ),
                    id = 7,
                    mutations = listOf("XX · 23-05-2026 · TEL · 1 · ZA · Testlaan 8, ALMERE · Smit"),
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
    fun `uploads the pdf as the body of the post and reads back the saved day`() = runTest {
        server.enqueue(MockResponse.Builder().body(SAVED_DAY).build())

        val result = repository().upload(byteArrayOf(1, 2, 3))

        assertEquals(UploadResult.Uploaded(savedDay), result)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/days", request.url.encodedPath)
        assertEquals("application/pdf", request.headers["Content-Type"])
        assertEquals(listOf<Byte>(1, 2, 3), request.body?.toByteArray()?.toList())
    }

    @Test
    fun `reports a file that is not a route list`() = runTest {
        server.enqueue(MockResponse.Builder().code(422).body(NOT_A_ROUTE_LIST).build())

        assertEquals(UploadResult.NotARouteList, repository().upload(byteArrayOf(1)))
    }

    @Test
    fun `reports a district the server does not find`() = runTest {
        server.enqueue(MockResponse.Builder().code(422).body(errorAnswer("district_not_found")).build())

        assertEquals(UploadResult.DistrictNotFound, repository().upload(byteArrayOf(1)))
    }

    @Test
    fun `reports that the server could not look up the addresses`() = runTest {
        server.enqueue(MockResponse.Builder().code(503).body(errorAnswer("address_lookup_unavailable")).build())

        assertEquals(UploadResult.AddressesUnavailable, repository().upload(byteArrayOf(1)))
    }

    @Test
    fun `waits longer than the default ten seconds for the server to link the stops`() = runTest {
        server.enqueue(
            MockResponse.Builder().body(SAVED_DAY).headersDelay(SLOW_ANSWER_SECONDS, TimeUnit.SECONDS).build(),
        )

        assertEquals(UploadResult.Uploaded(savedDay), repository().upload(byteArrayOf(1)))
    }

    @Test
    fun `reports another refusal as a failed upload`() = runTest {
        server.enqueue(MockResponse.Builder().code(422).body("""{"code":"validation_error"}""").build())

        assertEquals(UploadResult.Failed, repository().upload(byteArrayOf(1)))
    }

    @Test
    fun `reports a server error as a failed upload`() = runTest {
        server.enqueue(MockResponse.Builder().code(500).build())

        assertEquals(UploadResult.Failed, repository().upload(byteArrayOf(1)))
    }

    @Test
    fun `reports no connection as a failed upload`() = runTest {
        val repository = repository()
        server.close()

        assertEquals(UploadResult.Failed, repository.upload(byteArrayOf(1)))
    }

    private fun repository() =
        NetworkDaysRepository(DaysApiClient(OkHttpClient(), server.url("/").toString().removeSuffix("/")))

    private companion object {
        const val NOT_A_ROUTE_LIST = """{"status":422,"code":"not_a_route_list","detail":"x"}"""
        const val SLOW_ANSWER_SECONDS = 11L
        const val SAVED_DAY =
            """{"id":3,"driver_code":"D001","district_code":"9901 100","district_name":"Vouwwijk",
            "delivery_date":"2026-12-22","mutations":[],"stops":[{"street":"VOUWPAD","number":"1",
            "titles":[{"code":"TEL","count":null,"days":"ZA","name":"Jansma"}],"notes":[],"new_subscriber":false,
            "delivery_point":{"bag_address_id":"0000200000000001","street":"Vouwpad","number":1,"letter":"",
            "addition":"","postcode":"0123AB","city":"Voorbeeldstad","latitude":52.0,"longitude":5.0}}]}"""

        val savedDay = vouwwijkEarlier

        fun errorAnswer(code: String) = """{"code":"$code","detail":"x"}"""
    }
}
