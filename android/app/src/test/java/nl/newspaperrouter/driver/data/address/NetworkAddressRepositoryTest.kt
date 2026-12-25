package nl.newspaperrouter.driver.data.address

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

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
                """[{"bag_address_id":"0034200000111452","street":"Audre Lordestraat","number":1,"letter":"A",
                |"addition":"","postcode":"1349NC","city":"Almere","latitude":52.33741382,"longitude":5.34083228}]
                """.trimMargin(),
            ).build(),
        )

        val result = repository().search(audreLordestraatStop, "AUDRE LORDESTR 1")

        assertEquals(SearchResult.Found(audreLordestraat.take(1)), result)
        val url = server.takeRequest().url
        assertEquals("/api/days/1/addresses", url.encodedPath)
        assertEquals("AUDRE LORDESTR 1", url.queryParameter("q"))
    }

    @Test
    fun `saves a pick as the printed line and the bag address id`() = runTest {
        server.enqueue(MockResponse.Builder().body("""{"id":1}""").build())

        val result = repository().save(audreLordestraatStop, audreLordestraat[1])

        assertEquals(SaveResult.SAVED, result)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/days/1/addresses", request.url.encodedPath)
        assertEquals(
            """{"street":"AUDRE LORDESTR","number":"1","bag_address_id":"0034200000114753"}""",
            request.body?.utf8(),
        )
    }

    private fun repository() =
        NetworkAddressRepository(AddressApiClient(OkHttpClient(), server.url("/").toString().removeSuffix("/")))
}
