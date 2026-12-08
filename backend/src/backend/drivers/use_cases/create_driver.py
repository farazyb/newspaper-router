from datetime import datetime

from pydantic import BaseModel

from backend.drivers.domain.driver import Driver
from backend.drivers.domain.invite import issue_invite
from backend.drivers.ports.driver_repository import DriverRepository


class InvitedDriver(BaseModel):
    driver: Driver
    invite_code: str


def create_driver(name: str, driver_repository: DriverRepository, now: datetime) -> InvitedDriver:
    """Add a driver with a new invite; only the invite code's hash is stored."""
    invite_code, invite = issue_invite(now)
    driver = driver_repository.create_driver(name, invite)
    return InvitedDriver(driver=driver, invite_code=invite_code)
