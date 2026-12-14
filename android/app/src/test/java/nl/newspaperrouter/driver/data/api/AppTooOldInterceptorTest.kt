package nl.newspaperrouter.driver.data.api

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import nl.newspaperrouter.driver.data.version.AppVersionRepository
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppTooOldInterceptorTest {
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
    fun `marks the app too old when the server answers 426 app_too_old`() {
        val appVersionRepository = AppVersionRepository()

        callWithAnswer(appVersionRepository, """{"status":426,"code":"app_too_old","detail":"Too old."}""")

        assertTrue(appVersionRepository.appTooOld.value)
    }

    @Test
    fun `keeps the app usable on a 426 with another code`() {
        val appVersionRepository = AppVersionRepository()

        callWithAnswer(appVersionRepository, """{"status":426,"code":"upgrade_required","detail":"Upgrade."}""")

        assertFalse(appVersionRepository.appTooOld.value)
    }

    private fun callWithAnswer(appVersionRepository: AppVersionRepository, body: String) {
        server.enqueue(MockResponse.Builder().code(UPGRADE_REQUIRED).body(body).build())
        val client = OkHttpClient.Builder().addInterceptor(AppTooOldInterceptor(appVersionRepository)).build()
        client.newCall(Request.Builder().url(server.url("/api/me")).build()).execute().close()
    }
}

private const val UPGRADE_REQUIRED = 426
