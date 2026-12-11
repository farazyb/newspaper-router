package nl.newspaperrouter.driver.data.join

class FakeJoinRepository(private val result: JoinResult) : JoinRepository {
    val inviteCodes = mutableListOf<InviteCode>()

    override suspend fun join(inviteCode: InviteCode): JoinResult {
        inviteCodes += inviteCode
        return result
    }
}
