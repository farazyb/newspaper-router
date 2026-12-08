from datetime import datetime

from backend.drivers.domain.invite import issue_invite
from backend.drivers.ports.driver_repository import DriverRepository
from backend.drivers.use_cases.create_driver import InvitedDriver


class UnknownDriverError(Exception):
    """No driver has this driver code."""


def make_new_link(
    driver_code: str, driver_repository: DriverRepository, now: datetime
) -> InvitedDriver:
    """Cancel the driver's unused invite and give them a new one; their devices stay."""
    invite_code, invite = issue_invite(now)
    driver = driver_repository.replace_invite(driver_code, invite)
    if driver is None:
        raise UnknownDriverError
    return InvitedDriver(driver=driver, invite_code=invite_code)
