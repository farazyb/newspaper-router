package nl.newspaperrouter.driver.data.health

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.Assert.assertNull
import org.junit.Test

class NetworkHealthRepositoryTest {
    @Test
    fun `gives no health when the server cannot be reached`() =
        runTest {
            val server = MockWebServer()
            server.start()
            val baseUrl = server.url("/").toString().removeSuffix("/")
            server.close()
            val repository = NetworkHealthRepository(HealthApiClient(OkHttpClient(), baseUrl))

            assertNull(repository.fetchHealth())
        }
}
