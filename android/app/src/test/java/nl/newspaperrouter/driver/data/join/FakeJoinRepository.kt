package nl.newspaperrouter.driver.data.join

class FakeJoinRepository(private val result: JoinResult) : JoinRepository {
    val inviteCodes = mutableListOf<String>()

    override suspend fun join(inviteCode: String): JoinResult {
        inviteCodes += inviteCode
        return result
    }
}
