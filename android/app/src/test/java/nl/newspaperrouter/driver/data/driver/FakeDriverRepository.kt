package nl.newspaperrouter.driver.data.driver

class FakeDriverRepository(private val driverCode: DriverCode?) : DriverRepository {
    override suspend fun fetchDriverCode(): DriverCode? = driverCode
}
