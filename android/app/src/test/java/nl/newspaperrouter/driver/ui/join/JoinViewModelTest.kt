package nl.newspaperrouter.driver.ui.join

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.newspaperrouter.driver.data.join.FakeJoinRepository
import nl.newspaperrouter.driver.data.join.InviteCode
import nl.newspaperrouter.driver.data.join.JoinProblem
import nl.newspaperrouter.driver.data.join.JoinResult
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class JoinViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun useTestMainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun restoreMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `text that is not an invite link is refused without asking the server`() = runTest(dispatcher) {
        val repository = FakeJoinRepository(JoinResult.Joined)
        val viewModel = JoinViewModel(repository, dispatcher)

        viewModel.join("https://example.com/join")
        advanceUntilIdle()

        assertEquals(JoinUiState.Refused(JoinProblem.NOT_AN_INVITE), viewModel.uiState.value)
        assertEquals(emptyList<InviteCode>(), repository.inviteCodes)
    }

    @Test
    fun `joins with the code after the hash and shows joining while it waits`() = runTest(dispatcher) {
        val repository = FakeJoinRepository(JoinResult.Joined)
        val viewModel = JoinViewModel(repository, dispatcher)

        viewModel.join("http://localhost:4200/join#abc")

        assertEquals(JoinUiState.Joining, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(listOf(InviteCode("abc")), repository.inviteCodes)
    }

    @Test
    fun `shows why the server refused the link`() = runTest(dispatcher) {
        val viewModel = JoinViewModel(FakeJoinRepository(JoinResult.Refused(JoinProblem.LINK_USED)), dispatcher)

        viewModel.join("http://localhost:4200/join#abc")
        advanceUntilIdle()

        assertEquals(JoinUiState.Refused(JoinProblem.LINK_USED), viewModel.uiState.value)
    }

    @Test
    fun `is ready again once the phone joined`() = runTest(dispatcher) {
        val viewModel = JoinViewModel(FakeJoinRepository(JoinResult.Joined), dispatcher)

        viewModel.join("http://localhost:4200/join#abc")
        advanceUntilIdle()

        assertEquals(JoinUiState.Ready, viewModel.uiState.value)
    }
}
