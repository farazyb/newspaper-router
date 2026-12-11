package nl.newspaperrouter.driver.data.driver

class FakeDriverRepository(private val driverCode: String?) : DriverRepository {
    override suspend fun fetchDriverCode(): String? = driverCode
}
