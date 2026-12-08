from datetime import datetime

from backend.access.ports.device_repository import DeviceRepository
from backend.access.ports.invite_repository import InviteRepository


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
    raise NotImplementedError
