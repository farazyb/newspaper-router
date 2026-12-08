import secrets
from datetime import datetime

from backend.access.domain.device import Device
from backend.access.ports.device_repository import DeviceRepository
from backend.access.ports.invite_repository import InviteRepository
from backend.hashing import hash_secret


class InvalidLinkError(Exception):
    """The invite code is unknown or its driver is revoked."""


class LinkAlreadyUsedError(Exception):
    """The invite link was used before."""


class LinkExpiredError(Exception):
    """The invite link is older than its lifetime."""


def join(
    invite_code: str,
    user_agent: str,
    invite_repository: InviteRepository,
    device_repository: DeviceRepository,
    now: datetime,
) -> str:
    """Use up the invite, add a device for its driver and return the device session id."""
    code_hash = hash_secret(invite_code)
    invite = invite_repository.read_invite(code_hash)
    if invite is None or invite.is_driver_revoked:
        raise InvalidLinkError
    if invite.is_used:
        raise LinkAlreadyUsedError
    if now >= invite.expires:
        raise LinkExpiredError
    invite_repository.mark_used(code_hash)
    session_id = secrets.token_urlsafe(32)
    device_repository.add_device(
        Device(
            session_hash=hash_secret(session_id),
            driver_id=invite.driver_id,
            driver_code=invite.driver_code,
            created=now,
            last_seen=now,
            user_agent=user_agent,
        )
    )
    return session_id
