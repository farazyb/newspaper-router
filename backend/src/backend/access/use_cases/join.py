import secrets
from datetime import datetime

from backend.access.domain.device import Device
from backend.access.ports.invite_repository import InviteRepository
from backend.hashing import hash_secret


class InvalidLinkError(Exception):
    """The invite code is unknown or its driver is revoked."""


class LinkAlreadyUsedError(Exception):
    """The invite link was used before."""


class LinkExpiredError(Exception):
    """The invite link is older than its lifetime."""


def join(
    invite_code: str, user_agent: str, invite_repository: InviteRepository, now: datetime
) -> str:
    """Use up the invite, add a device for its driver and return the device session id."""
    code_hash = hash_secret(invite_code)
    invite = invite_repository.read_invite(code_hash)
    if invite is None or invite.is_driver_revoked:
        raise InvalidLinkError
    if invite.is_used:
        raise LinkAlreadyUsedError
    if now > invite.expires:
        raise LinkExpiredError
    session_id = secrets.token_urlsafe(32)
    device = Device(
        session_hash=hash_secret(session_id),
        driver_id=invite.driver_id,
        created=now,
        last_seen=now,
        user_agent=user_agent,
    )
    if not invite_repository.use_invite(code_hash, device):
        raise LinkAlreadyUsedError
    return session_id
