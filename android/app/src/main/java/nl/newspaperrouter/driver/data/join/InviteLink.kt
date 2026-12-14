package nl.newspaperrouter.driver.data.join

/** Returns the invite code after `#` in [pastedText], or `null` when the text is not an invite link. */
fun parseInviteCode(pastedText: String): InviteCode? =
    pastedText.trim().substringAfter('#', "").ifEmpty { null }?.let(::InviteCode)
