package nl.newspaperrouter.driver.data.join

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InviteLinkTest {
    @Test
    fun `takes the invite code after the hash`() {
        assertEquals(InviteCode("abc_DEF-123"), parseInviteCode("http://localhost:4200/join#abc_DEF-123"))
    }

    @Test
    fun `ignores spaces and line breaks around the pasted link`() {
        assertEquals(InviteCode("abc"), parseInviteCode("  https://example.com/join#abc\n"))
    }

    @Test
    fun `text without a code after a hash is not an invite link`() {
        assertNull(parseInviteCode(""))
        assertNull(parseInviteCode("https://example.com/join"))
        assertNull(parseInviteCode("https://example.com/join#"))
    }
}
