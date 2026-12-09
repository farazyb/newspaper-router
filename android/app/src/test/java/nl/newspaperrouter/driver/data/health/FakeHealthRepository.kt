package nl.newspaperrouter.driver.data.health

class FakeHealthRepository(
    private val health: Health,
) : HealthRepository {
    override suspend fun fetchHealth(): Health = health
}
