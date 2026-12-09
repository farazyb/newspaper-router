package nl.newspaperrouter.driver.ui.status

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import nl.newspaperrouter.driver.data.health.FakeHealthRepository
import nl.newspaperrouter.driver.data.health.Health
import nl.newspaperrouter.driver.data.health.HealthRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StatusScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `shows the server running and the agent not responding`() {
        showScreen(FakeHealthRepository(Health(backend = "ok", agent = "down")))

        composeRule.onNodeWithText("Running").assertIsDisplayed()
        composeRule.onNodeWithText("Not responding").assertIsDisplayed()
    }

    @Test
    fun `shows the agent running when it is ok`() {
        showScreen(FakeHealthRepository(Health(backend = "ok", agent = "ok")))

        composeRule.onAllNodesWithText("Running").assertCountEquals(2)
    }

    @Test
    fun `shows checking while the health has not arrived`() {
        showScreen(
            object : HealthRepository {
                override suspend fun fetchHealth(): Health = awaitCancellation()
            },
        )

        composeRule.onNodeWithText("Checking…").assertIsDisplayed()
    }

    @Test
    fun `shows the server not reachable with a retry button`() {
        showScreen(FakeHealthRepository(null))

        composeRule.onNodeWithText("Not reachable").assertIsDisplayed()
        composeRule.onNodeWithText("Unknown").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertIsDisplayed()
    }

    @Test
    fun `retry shows the health once the server is back`() {
        showScreen(FakeHealthRepository(null, Health(backend = "ok", agent = "ok")))

        composeRule.onNodeWithText("Retry").performClick()

        composeRule.onAllNodesWithText("Running").assertCountEquals(2)
    }

    @Test
    fun `checks again when the app comes back to the foreground`() {
        val lifecycleOwner =
            object : LifecycleOwner {
                override val lifecycle = LifecycleRegistry(this)
            }
        lifecycleOwner.lifecycle.currentState = Lifecycle.State.RESUMED
        val repository = FakeHealthRepository(Health(backend = "ok", agent = "ok"), null)
        val viewModel = StatusViewModel(repository, Dispatchers.Unconfined)
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) { StatusScreen(viewModel) }
        }

        composeRule.runOnIdle {
            lifecycleOwner.lifecycle.currentState = Lifecycle.State.CREATED
            lifecycleOwner.lifecycle.currentState = Lifecycle.State.RESUMED
        }

        composeRule.onNodeWithText("Not reachable").assertIsDisplayed()
    }

    private fun showScreen(repository: HealthRepository) {
        val viewModel = StatusViewModel(repository, Dispatchers.Unconfined)
        composeRule.setContent { StatusScreen(viewModel) }
    }
}
