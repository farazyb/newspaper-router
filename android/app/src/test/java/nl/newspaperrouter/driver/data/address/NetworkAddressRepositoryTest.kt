package nl.newspaperrouter.driver.data.address

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import nl.newspaperrouter.driver.data.days.Stop
import nl.newspaperrouter.driver.data.days.Title
import nl.newspaperrouter.driver.data.days.vouwwijk
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

/** The address check of issue #84, against what the server answers. */
class NetworkAddressRepositoryTest {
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
    fun `asks for the addresses closest to the text in the day of the stop`() = runTest {
        server.enqueue(
            MockResponse.Builder().body(
                """[{"bag_address_id":"0000200000000005","street":"Drukkerslaan","number":5,"letter":"",
                |"addition":"","postcode":"0123EF","city":"Voorbeeldstad","latitude":52.0,"longitude":5.0}]
                """.trimMargin(),
            ).build(),
        )

        val result = repository().search(drukkerslaanStop, "DRUKKERSLN 5")

        assertEquals(SearchResult.Found(drukkerslaan.take(1)), result)
        val url = server.takeRequest().url
        assertEquals("/api/days/1/addresses", url.encodedPath)
        assertEquals("DRUKKERSLN 5", url.queryParameter("q"))
    }

    @Test
    fun `saves a pick as the printed line and the bag address id`() = runTest {
        server.enqueue(
            MockResponse.Builder().body(
                """{"id":1,"driver_code":"D001","district_code":"9901 100","district_name":"Vouwwijk",
                |"delivery_date":"2026-12-24","mutations":[],"stops":[{"street":"DRUKKERSLN","number":"5",
                |"titles":[{"code":"HP","count":1,"days":"","name":""}],"notes":[],"new_subscriber":false,
                |"delivery_point":{"bag_address_id":"0000200000000005","street":"Drukkerslaan","number":5,
                |"letter":"","addition":"","postcode":"0123EF","city":"Voorbeeldstad",
                |"latitude":52.0,"longitude":5.0}}]}
                """.trimMargin(),
            ).build(),
        )

        val result = repository().save(drukkerslaanStop, drukkerslaan[1])

        val stop = Stop("DRUKKERSLN", "5", listOf(Title("HP", 1)), drukkerslaan.first().address)
        assertEquals(SaveResult.Saved(vouwwijk.copy(stops = listOf(stop))), result)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/days/1/addresses", request.url.encodedPath)
        assertEquals(
            """{"street":"DRUKKERSLN","number":"5","bag_address_id":"0000200000000015"}""",
            request.body?.utf8(),
        )
    }

    @Test
    fun `tells a stop gone and a register that is down apart from a failed call`() = runTest {
        val answers = listOf(
            refusal(404, "stop_not_found"),
            refusal(503, "address_lookup_unavailable"),
            refusal(500, "internal_error"),
        )
        answers.forEach(server::enqueue)
        val repository = repository()

        val searched = answers.map { repository.search(drukkerslaanStop, "DRUKKERSLN 5") }
        answers.forEach(server::enqueue)
        val saved = answers.map { repository.save(drukkerslaanStop, drukkerslaan[1]) }

        assertEquals(listOf(SearchResult.StopGone, SearchResult.AddressesUnavailable, SearchResult.Failed), searched)
        assertEquals(listOf(SaveResult.StopGone, SaveResult.AddressesUnavailable, SaveResult.Failed), saved)
    }

    @Test
    fun `tells a line that already has an address apart from a refused address`() = runTest {
        server.enqueue(refusal(409, "line_already_resolved"))
        server.enqueue(refusal(422, "address_not_found"))
        val repository = repository()

        val alreadyResolved = repository.save(drukkerslaanStop, drukkerslaan[1])
        val refused = repository.save(drukkerslaanStop, drukkerslaan[1])

        assertEquals(listOf(SaveResult.AlreadyResolved, SaveResult.Failed), listOf(alreadyResolved, refused))
    }

    @Test
    fun `calls to a server that cannot be reached fail`() = runTest {
        val repository = repository()
        server.close()

        assertEquals(SearchResult.Failed, repository.search(drukkerslaanStop, "DRUKKERSLN 5"))
        assertEquals(SaveResult.Failed, repository.save(drukkerslaanStop, drukkerslaan[1]))
    }

    @Test
    fun `an address call waits longer than the app's other calls, for the address register`() = runTest {
        server.enqueue(MockResponse.Builder().body("[]").headersDelay(500, TimeUnit.MILLISECONDS).build())
        val impatient = OkHttpClient.Builder().readTimeout(100, TimeUnit.MILLISECONDS).build()

        val result = repository(impatient).search(drukkerslaanStop, "DRUKKERSLN 5")

        assertEquals(SearchResult.Found(emptyList()), result)
    }

    private fun refusal(status: Int, code: String) =
        MockResponse.Builder().code(status).body("""{"status":$status,"code":"$code","detail":"Refused."}""").build()

    private fun repository(client: OkHttpClient = OkHttpClient()) =
        NetworkAddressRepository(AddressApiClient(client, server.url("/").toString().removeSuffix("/")))
}
