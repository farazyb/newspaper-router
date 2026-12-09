package nl.newspaperrouter.driver.data.health

class FakeHealthRepository(
    vararg replies: Health?,
) : HealthRepository {
    private val replies = ArrayDeque(replies.toList())

    override suspend fun fetchHealth(): Health? = replies.removeFirst()
}
